package gomeng.dev.stashplayer.feature.feed

import gomeng.dev.stashplayer.core.network.homeFeedWindowCriterion
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gomeng.dev.stashplayer.core.model.FeedGallery
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.FeedPhoto
import gomeng.dev.stashplayer.core.model.FeedScene
import gomeng.dev.stashplayer.core.model.HomeFeed
import gomeng.dev.stashplayer.core.model.HomeFeedFilter
import gomeng.dev.stashplayer.core.model.HomeFeedItem
import gomeng.dev.stashplayer.core.model.HomeFeedSettings
import gomeng.dev.stashplayer.core.model.buildHomeFeed
import gomeng.dev.stashplayer.core.model.pruneSeenFeedPosts
import gomeng.dev.stashplayer.core.network.UI_KEY_SEEN_FEED_POSTS
import gomeng.dev.stashplayer.core.network.seenFeedPosts
import gomeng.dev.stashplayer.core.network.HomeFeedWindowField
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Instant
import java.time.temporal.ChronoUnit

sealed interface HomeFeedState {
    data object Loading : HomeFeedState
    data class Ready(val feed: HomeFeed) : HomeFeedState
    data class Failed(val message: String) : HomeFeedState
}

/** Raw window results; rebuilt into a [HomeFeed] locally when only display settings change. */
private data class HomeFeedSource(
    val scenes: List<FeedScene>,
    val galleries: List<FeedGallery>,
    val photos: List<FeedPhoto>,
    val windowStartDate: String,
)

data class FeedGalleryImages(
    val images: List<GalleryImageModel> = emptyList(),
    val nextPage: Int = 1,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
)

/** Batch seen-post writes instead of hitting the server for every post scrolled past. */
private const val SEEN_SAVE_DEBOUNCE_MS = 4_000L

internal class HomeFeedViewModel : ViewModel() {
    /** Photos per gallery post, loaded when the post first scrolls into view. */
    private val galleryStore = FeedGalleryImageStore(viewModelScope) { profile }
    val galleryImages get() = galleryStore.images
    var actionError by mutableStateOf<String?>(null)

    /** Post keys that were seen before the last load / refresh; only these move below the divider. */
    var seenSnapshot by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Below the new posts: added before the window, loaded while scrolling (see [loadMoreOlder]). */
    var olderItems by mutableStateOf<List<HomeFeedItem>>(emptyList())
        private set
    var olderLoading by mutableStateOf(false)
        private set
    var olderError by mutableStateOf<String?>(null)
        private set
    var olderHasMore by mutableStateOf(true)
        private set
    private var olderPager: OlderFeedPager? = null
    private var olderJob: Job? = null

    /** Key of the post you were on, so coming back to Home lands there again. */
    var anchorKey: String? = null

    /** Every seen post (key → its added date), mirrored to the server's UI config. */
    private val seenPosts = linkedMapOf<String, String>()
    private var seenLoadedFor: StashServerProfile? = null
    private var seenDirty = false
    private var seenSaveJob: Job? = null
    private val seenSaveMutex = Mutex()

    var state by mutableStateOf<HomeFeedState>(HomeFeedState.Loading)
        private set
    var filter by mutableStateOf(HomeFeedFilter())
    var isFilterOpen by mutableStateOf(false)
    var isSettingsOpen by mutableStateOf(false)
    var openStoryIndex by mutableStateOf<Int?>(null)

    private var source: HomeFeedSource? = null
    private var sourceKey: Any? = null
    private var settings = HomeFeedSettings()
    private var job: Job? = null

    /**
     * Loads the window when the server, window length or filter changed; other settings (genders, hidden
     * kinds, folders) only rebuild the feed from what is already loaded.
     */
    private var profile: StashServerProfile? = null

    fun bind(profile: StashServerProfile, newSettings: HomeFeedSettings, force: Boolean = false) {
        if (profile != this.profile) {
            galleryImages.clear()
            seenPosts.clear()
            seenLoadedFor = null
        }
        this.profile = profile
        settings = newSettings
        val key = listOf(profile, newSettings.lookbackDays, filter)
        if (!force && key == sourceKey) {
            source?.let { state = HomeFeedState.Ready(it.toFeed()) }
            rebuildOlder()
            return
        }
        sourceKey = key
        load(profile, newSettings.lookbackDays, filter)
    }

    private fun load(profile: StashServerProfile, lookbackDays: Int, activeFilter: HomeFeedFilter) {
        job?.cancel()
        if (source == null) state = HomeFeedState.Loading
        job = viewModelScope.launch {
            val since = Instant.now().minus(lookbackDays.toLong(), ChronoUnit.DAYS)
            val sinceTimestamp = since.toString()
            val sinceDate = sinceTimestamp.take(10)
            val criteria = activeFilter.toGraphQlCriteria()
            val result = runCatching {
                coroutineScope {
                    val client = StashGraphQlClient(profile)
                    if (seenLoadedFor != profile) {
                        // A failing UI-config read just means nothing counts as seen yet.
                        runCatching { client.findUiConfig().seenFeedPosts() }.onSuccess { stored ->
                            stored.forEach { (key, date) -> seenPosts.putIfAbsent(key, date) }
                            seenLoadedFor = profile
                        }
                    }
                    // A scene counts as new when it was added OR released inside the window, like the plugin.
                    val scenes = listOf(
                        async { client.findHomeFeedScenes(HomeFeedWindowField.CreatedAt, sinceTimestamp, criteria) },
                        async { client.findHomeFeedScenes(HomeFeedWindowField.Date, sinceDate, criteria) },
                    )
                    val galleries = listOf(
                        async { client.findHomeFeedGalleries(HomeFeedWindowField.CreatedAt, sinceTimestamp, criteria) },
                        async { client.findHomeFeedGalleries(HomeFeedWindowField.Date, sinceDate, criteria) },
                    )
                    // Extra to scenes and galleries: the feed still loads when only this fails.
                    val photos = async { runCatching { client.findHomeFeedPhotos(sinceTimestamp, criteria) }.getOrDefault(emptyList()) }
                    HomeFeedSource(
                        scenes = scenes.awaitAll().flatten(),
                        galleries = galleries.awaitAll().flatten(),
                        photos = photos.await(),
                        windowStartDate = sinceDate,
                    )
                }
            }
            result.onSuccess { loaded ->
                source = loaded
                seenSnapshot = seenPosts.keys.toSet()
                startOlder(profile, sinceTimestamp, criteria)
                state = HomeFeedState.Ready(loaded.toFeed())
            }.onFailure { throwable ->
                // A load replaced by a newer one is not an error.
                if (throwable is kotlinx.coroutines.CancellationException) return@onFailure
                if (source == null) {
                    state = HomeFeedState.Failed(redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()))
                }
            }
        }
    }

    private fun HomeFeedSource.toFeed(): HomeFeed =
        buildHomeFeed(scenes, galleries, settings, windowStartDate, photos).also { it.items.providePhotos() }

    /** Photo posts bring their photos along; the carousel and full screen read them like a gallery's. */
    private fun List<HomeFeedItem>.providePhotos() = forEach { item ->
        if (item is HomeFeedItem.GalleryPost && item.photos != null) galleryStore.provide(item.gallery.gallery.id, item.photos)
    }

    /** Starts the older timeline over: everything added before the window, newest first. */
    private fun startOlder(profile: StashServerProfile, before: String, criteria: Map<String, Any?>) {
        olderJob?.cancel()
        val client = StashGraphQlClient(profile)
        val sceneFilter = criteria + homeFeedWindowCriterion(HomeFeedWindowField.CreatedAt, before, newer = false)
        olderPager = OlderFeedPager(
            scenes = FeedStream(HOME_FEED_OLDER_PAGE_SIZE, FeedScene::createdAt) { page ->
                client.findFeedScenesPage(HOME_FEED_OLDER_PAGE_SIZE, page, sceneFilter)
            },
            galleries = FeedStream(HOME_FEED_OLDER_PAGE_SIZE, FeedGallery::createdAt) { page ->
                client.findFeedGalleriesPage(HOME_FEED_OLDER_PAGE_SIZE, page, sceneFilter)
            },
            photos = FeedStream(HOME_FEED_OLDER_PAGE_SIZE, FeedPhoto::createdAt) { page ->
                client.findFeedPhotosPage(HOME_FEED_OLDER_PAGE_SIZE, page, sceneFilter)
            },
        )
        olderItems = emptyList()
        olderError = null
        olderLoading = false
        olderHasMore = true
    }

    /** Loads the next older posts; called when the list nears its end. */
    fun loadMoreOlder() {
        val pager = olderPager ?: return
        if (olderLoading || !olderHasMore || olderError != null) return
        olderLoading = true
        olderJob = viewModelScope.launch {
            val result = runCatching { pager.loadMore() }
            if (pager !== olderPager) return@launch
            result.onFailure { throwable ->
                if (throwable is kotlinx.coroutines.CancellationException) throw throwable
                olderError = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty())
            }
            rebuildOlder()
            olderHasMore = pager.hasMore
            olderLoading = false
        }
    }

    fun retryOlder() {
        olderError = null
        loadMoreOlder()
    }

    /** Older posts go through the same settings (hidden kinds, ignored folders); none of them is a repost. */
    private fun rebuildOlder() {
        val pager = olderPager ?: return
        val (scenes, galleries, photos) = pager.shown()
        val inWindow = source?.let { loaded -> loaded.scenes.map { it.scene.id }.toSet() + loaded.galleries.map { it.gallery.id } }.orEmpty()
        olderItems = buildHomeFeed(
            scenes = scenes.filterNot { it.scene.id in inWindow },
            galleries = galleries.filterNot { it.gallery.id in inWindow },
            settings = settings,
            windowStartDate = "",
            photos = photos,
        ).items
        olderItems.providePhotos()
    }

    /** Every scene in feed order (new, then older), so the player can continue through the feed. */
    fun playableScenes(): List<SceneCardModel> = ((state as? HomeFeedState.Ready)?.feed?.items.orEmpty() + olderItems).flatMap { item ->
        when (item) {
            is HomeFeedItem.Post -> listOf(item.scene.scene)
            is HomeFeedItem.GalleryPost -> emptyList()
        }
    }

    /** Records a post as seen; written to the server a few seconds later, batched with others. */
    fun markSeen(key: String, createdAt: String) {
        if (seenPosts.containsKey(key)) return
        seenPosts[key] = createdAt.take(10)
        seenDirty = true
        // Throttle, don't debounce: while scrolling, every new post used to push the write back, so it often
        // never happened before the app was closed. The pending write picks up everything marked until it runs.
        if (seenSaveJob?.isActive == true) return
        seenSaveJob = viewModelScope.launch {
            delay(SEEN_SAVE_DEBOUNCE_MS)
            flushSeen()
        }
    }

    /** Writes pending seen posts now (leaving Home, or the app going to the background). */
    fun flushSeenNow() {
        if (!seenDirty) return
        seenSaveJob?.cancel()
        seenSaveJob = viewModelScope.launch { flushSeen() }
    }

    private suspend fun flushSeen() = seenSaveMutex.withLock {
        val activeProfile = profile ?: return@withLock
        if (!seenDirty) return@withLock
        val pruned = pruneSeenFeedPosts(seenPosts, LocalDate.now())
        seenPosts.keys.retainAll(pruned.keys)
        seenDirty = false
        // Finish the write even if a newer flush cancels this job; a half-sent write would just be lost.
        val result = withContext(NonCancellable) {
            runCatching { StashGraphQlClient(activeProfile).setUiSetting(UI_KEY_SEEN_FEED_POSTS, pruned) }
        }
        if (result.isFailure) seenDirty = true
    }

    fun ensureGalleryImages(galleryId: String) = galleryStore.ensure(galleryId)

    fun loadMoreGalleryImages(galleryId: String) = galleryStore.loadMore(galleryId)

    fun rateScene(sceneId: String, rating100: Int?) {
        updateScene(sceneId) { it.copy(rating100 = rating100) }
        runSceneAction { client -> client.updateSceneRating(sceneId, rating100) }
    }

    fun addO(sceneId: String) {
        updateScene(sceneId) { it.copy(oCounter = (it.oCounter ?: 0) + 1) }
        runSceneAction { client -> client.addO(sceneId).also { count -> updateScene(sceneId) { it.copy(oCounter = count) } } }
    }

    fun removeO(sceneId: String) {
        val current = (source?.scenes?.firstOrNull { it.scene.id == sceneId }?.scene
            ?: olderItems.filterIsInstance<HomeFeedItem.Post>().firstOrNull { it.scene.scene.id == sceneId }?.scene?.scene)?.oCounter ?: 0
        if (current <= 0) return
        updateScene(sceneId) { it.copy(oCounter = current - 1) }
        runSceneAction { client -> client.deleteO(sceneId).also { count -> updateScene(sceneId) { it.copy(oCounter = count) } } }
    }

    /** Applies a change to every copy of the scene in the loaded window and rebuilds the feed. */
    private fun updateScene(sceneId: String, transform: (SceneCardModel) -> SceneCardModel) {
        val loaded = source ?: return
        source = loaded.copy(
            scenes = loaded.scenes.map { feedScene ->
                if (feedScene.scene.id == sceneId) feedScene.copy(scene = transform(feedScene.scene)) else feedScene
            },
        )
        source?.let { state = HomeFeedState.Ready(it.toFeed()) }
        olderPager?.updateScene(sceneId) { it.copy(scene = transform(it.scene)) }
        olderItems = olderItems.map { item ->
            if (item is HomeFeedItem.Post && item.scene.scene.id == sceneId) item.copy(scene = item.scene.copy(scene = transform(item.scene.scene))) else item
        }
    }

    private fun runSceneAction(action: suspend (StashGraphQlClient) -> Unit) {
        val activeProfile = profile ?: return
        viewModelScope.launch {
            runCatching { action(StashGraphQlClient(activeProfile)) }.onFailure { throwable ->
                actionError = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty())
            }
        }
    }
}
