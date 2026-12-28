package gomeng.dev.stashplayer.feature.feed

import gomeng.dev.stashplayer.core.model.FeedGallery
import gomeng.dev.stashplayer.core.model.FeedPhoto
import gomeng.dev.stashplayer.core.model.FeedScene
import gomeng.dev.stashplayer.core.model.toEpochMillisOrNull
import gomeng.dev.stashplayer.core.network.FeedPage

/** Older posts per request when scrolling past the new ones. */
internal const val HOME_FEED_OLDER_PAGE_SIZE = 24

/** One kind of post (scenes, galleries or photos), newest first, loaded page by page. */
internal class FeedStream<T>(
    private val pageSize: Int,
    private val createdAt: (T) -> String,
    private val fetch: suspend (page: Int) -> FeedPage<T>,
) {
    val loaded = mutableListOf<T>()
    var exhausted = false
        private set
    private var nextPage = 1

    suspend fun loadNext() {
        if (exhausted) return
        val result = fetch(nextPage)
        loaded += result.items
        nextPage += 1
        if (result.items.size < pageSize || loaded.size >= result.totalCount) exhausted = true
    }

    /** When the oldest loaded post was added; everything not loaded yet is older. */
    fun oldestLoadedMillis(): Long? = loaded.lastOrNull()?.let { createdAt(it).toEpochMillisOrNull() ?: Long.MIN_VALUE }

    fun millis(item: T): Long = createdAt(item).toEpochMillisOrNull() ?: Long.MIN_VALUE
}

/** Older posts that are safe to show, in no particular order (the feed sorts them). */
internal data class OlderPosts(val scenes: List<FeedScene>, val galleries: List<FeedGallery>, val photos: List<FeedPhoto>) {
    val size: Int get() = scenes.size + galleries.size + photos.size
}

/**
 * Merges older scenes, galleries and single photos into one timeline. A post is only shown once nothing unloaded
 * can come before it: it must be at least as new as the oldest loaded post of every stream that still has more.
 */
internal class OlderFeedPager(
    private val scenes: FeedStream<FeedScene>,
    private val galleries: FeedStream<FeedGallery>,
    private val photos: FeedStream<FeedPhoto>,
) {
    private val streams = listOf(scenes, galleries, photos)
    val hasMore: Boolean get() = streams.any { !it.exhausted }

    fun shown(): OlderPosts {
        val threshold = threshold()
        return OlderPosts(scenes.newerThan(threshold), galleries.newerThan(threshold), photos.newerThan(threshold))
    }

    private fun <T> FeedStream<T>.newerThan(threshold: Long): List<T> = loaded.filter { millis(it) >= threshold }

    private fun threshold(): Long {
        val open = streams.filter { !it.exhausted }
        if (open.isEmpty()) return Long.MIN_VALUE
        // A stream that has more but nothing loaded yet could hold the newest post of all.
        return open.maxOf { it.oldestLoadedMillis() ?: Long.MAX_VALUE }
    }

    /** Applies a change (rating, O count) to a loaded scene so later rebuilds keep it. */
    fun updateScene(sceneId: String, transform: (FeedScene) -> FeedScene) {
        scenes.loaded.replaceAll { if (it.scene.id == sceneId) transform(it) else it }
    }

    /** Loads until at least one more post can be shown, or every kind is exhausted. */
    suspend fun loadMore() {
        val before = shown().size
        while (hasMore) {
            // Load the stream that holds the others back: nothing loaded yet, or the newest "oldest loaded".
            val blocking = streams.filter { !it.exhausted }.maxBy { it.oldestLoadedMillis() ?: Long.MAX_VALUE }
            blocking.loadNext()
            if (shown().size > before) return
        }
    }
}
