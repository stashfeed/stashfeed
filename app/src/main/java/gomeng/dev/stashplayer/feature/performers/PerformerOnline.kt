package gomeng.dev.stashplayer.feature.performers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.core.network.OnlineSource
import gomeng.dev.stashplayer.core.network.OnlineVideo
import gomeng.dev.stashplayer.core.network.OnlineVideoClient
import gomeng.dev.stashplayer.core.network.RedditStashAgentClient
import gomeng.dev.stashplayer.core.network.StashDownloaderClient
import gomeng.dev.stashplayer.core.network.StashDownloaderPlugin
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerAdminClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.onlineUrlPattern
import gomeng.dev.stashplayer.core.network.onlineVideoKey
import gomeng.dev.stashplayer.core.network.profileSources
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.feature.downloads.StashDownloads
import gomeng.dev.stashplayer.graphql.OnlineScenesByStashIdQuery
import gomeng.dev.stashplayer.graphql.OnlineScenesByUrlQuery
import gomeng.dev.stashplayer.graphql.PerformerOnlineSourcesQuery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** The stash-boxes she is linked to (with a key in Stash), then her Pornhub and xHamster profiles. */
internal suspend fun StashGraphQlClient.performerOnlineSources(performerId: String): List<OnlineSource> {
    val data = run(PerformerOnlineSourcesQuery(performerId))
    val performer = data.findPerformer ?: return emptyList()
    val boxes = data.configuration.general.stashBoxes.filter { it.api_key.isNotBlank() }.mapNotNull { box ->
        val ids = performer.stash_ids.filter { it.endpoint == box.endpoint }.map { it.stash_id }
        if (ids.isEmpty()) null else OnlineSource.StashBox(box.name.ifBlank { box.endpoint }, box.endpoint, box.api_key, ids)
    }
    return boxes + profileSources(performer.urls.orEmpty())
}

/** Which of [videos] are in the library: video key to scene ID, matched by stash-box ID and by address. */
internal suspend fun StashGraphQlClient.findOnlineVideosInLibrary(videos: List<OnlineVideo>): Map<String, String> = coroutineScope {
    val byUrl = videos.mapNotNull { video -> video.downloadUrl?.let { onlineVideoKey(it) to video.key } }.toMap()
    val byStashId = videos.mapNotNull { video -> video.stashId?.let { it to video.key } }.toMap()
    val urlMatches = async {
        if (byUrl.isEmpty()) return@async emptyMap()
        run(OnlineScenesByUrlQuery(onlineUrlPattern(byUrl.keys))).findScenes.scenes
            .flatMap { scene -> scene.urls.mapNotNull { url -> byUrl[onlineVideoKey(url)]?.let { it to scene.id } } }.toMap()
    }
    val idMatches = byStashId.entries.groupBy({ it.key.endpoint }, { it.key.id to it.value }).map { (endpoint, entries) ->
        val keys = entries.toMap()
        async {
            run(OnlineScenesByStashIdQuery(endpoint, keys.keys.toList())).findScenes.scenes.flatMap { scene ->
                scene.stash_ids.filter { it.endpoint == endpoint }.mapNotNull { id -> keys[id.stash_id]?.let { it to scene.id } }
            }.toMap()
        }
    }
    idMatches.fold(urlMatches.await()) { all, matches -> all + matches.await() }
}

/** The Online tab: where the performer can be found, and the videos of the chosen place. Loads when first opened. */
internal class PerformerOnlineState(
    private val scope: CoroutineScope,
    private val profile: () -> StashServerProfile?,
    private val performerId: () -> String,
) {
    /** Null until known. */
    var sources by mutableStateOf<List<OnlineSource>?>(null)
        private set
    var sourcesError by mutableStateOf<String?>(null)
        private set
    var selected by mutableStateOf<OnlineSource?>(null)
        private set
    var onlyMissing by mutableStateOf(false)
    var downloaderInstalled by mutableStateOf(false)
        private set
    var totalCount by mutableStateOf<Int?>(null)
        private set

    /** Video key to scene ID, for the videos of [selected] that are in the library. */
    val inLibrary = mutableStateMapOf<String, String>()

    /** False when Stash could not say which videos it has, so a missing mark means nothing. */
    var libraryChecked by mutableStateOf(true)
        private set
    private var quality = StashDownloaderPlugin.QUALITIES.first()
    private var job: Job? = null
    private val online = OnlineVideoClient()

    val videos = PagedLoader<OnlineVideo>(
        scope = scope,
        pageSize = 1,
        keyOf = { it.key },
        fetch = { page, _ -> loadPage(requireNotNull(selected), page) },
    )

    private suspend fun loadPage(source: OnlineSource, page: Int): LoadedPage<OnlineVideo> {
        val result = try {
            online.page(source, page)
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            error(redactStashCredentialText(failure.message ?: failure::class.simpleName.orEmpty()))
        }
        val matches = profile()?.takeIf { result.videos.isNotEmpty() }?.let { activeProfile ->
            runCatching { StashGraphQlClient(activeProfile).findOnlineVideosInLibrary(result.videos) }
        }
        if (source == selected) {
            totalCount = result.totalCount
            matches?.onSuccess { inLibrary.putAll(it) }?.onFailure { libraryChecked = false }
        }
        // The sites don't say how many videos there are, only whether another page follows.
        return LoadedPage(result.videos, totalCount = if (result.hasMore) Int.MAX_VALUE else 0)
    }

    fun reset() {
        job?.cancel()
        job = null
        sources = null
        sourcesError = null
        selected = null
        onlyMissing = false
    }

    fun ensureLoaded() {
        if (sources != null || sourcesError != null || job?.isActive == true) return
        val activeProfile = profile() ?: return
        val id = performerId()
        job = scope.launch {
            val client = StashGraphQlClient(activeProfile)
            val downloader = StashDownloaderClient(client)
            launch {
                val hasPlugin = runCatching { downloader.isInstalled() }.getOrDefault(false)
                downloaderInstalled = hasPlugin ||
                    runCatching { RedditStashAgentClient(StashServerAdminClient(client)).downloadsVideos() }.getOrDefault(false)
                if (hasPlugin) {
                    runCatching { downloader.settings() }.getOrNull()?.quality?.takeIf { it in StashDownloaderPlugin.QUALITIES }?.let { quality = it }
                }
            }
            runCatching { client.performerOnlineSources(id) }
                .onSuccess { found ->
                    sources = found
                    found.firstOrNull()?.let(::select)
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    sourcesError = redactStashCredentialText(it.message.orEmpty())
                }
        }
    }

    fun retrySources() {
        sourcesError = null
        ensureLoaded()
    }

    fun select(source: OnlineSource) {
        if (source == selected) return
        selected = source
        inLibrary.clear()
        libraryChecked = true
        totalCount = null
        videos.reset()
    }

    fun loadMore() {
        if (selected != null) videos.loadNext()
    }

    /** Starts the download on the server; the new scene gets this performer and the stash-box ID. */
    fun download(video: OnlineVideo) {
        val activeProfile = profile() ?: return
        val url = video.downloadUrl ?: return
        StashDownloads.start(
            profile = activeProfile,
            url = url,
            title = video.title,
            quality = quality,
            thumbnailUrl = video.thumbnailUrl,
            performerId = performerId(),
            stashId = video.stashId,
        )
    }
}
