package gomeng.dev.stashplayer.feature.search

import android.content.Context
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.graphql.GlobalSearchQuery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The kinds the search covers, in the order the results show. */
enum class SearchKind { Videos, Galleries, Images, Performers, Studios, Tags }

/** A gallery, performer, studio or tag in the results. */
data class SearchHit(val id: String, val title: String, val subtitle: String?, val imageUrl: String?)

data class GlobalSearchResult(
    val scenes: List<SceneCardModel> = emptyList(),
    val galleries: List<SearchHit> = emptyList(),
    val images: List<GalleryImageModel> = emptyList(),
    val performers: List<SearchHit> = emptyList(),
    val studios: List<SearchHit> = emptyList(),
    val tags: List<SearchHit> = emptyList(),
    /** Total matches per kind on the server (more than shown). */
    val counts: Map<SearchKind, Int> = emptyMap(),
) {
    val isEmpty: Boolean get() = counts.values.all { it == 0 }
}

/** Searches videos, galleries, images, performers, studios and tags in one request. */
suspend fun StashGraphQlClient.globalSearch(query: String, perKind: Int): GlobalSearchResult {
    val data = run(GlobalSearchQuery(q = query, perKind = perKind))
    return data.toResult(::authenticatedUrl)
}

internal fun GlobalSearchQuery.Data.toResult(resolveUrl: (String) -> String): GlobalSearchResult {
    fun String?.url(): String? = this?.trim()?.takeIf { it.isNotEmpty() }?.let(resolveUrl)
    return GlobalSearchResult(
        scenes = findScenes.scenes.map { scene ->
            val file = scene.files.firstOrNull()
            SceneCardModel(
                id = scene.id,
                title = scene.title?.takeIf(String::isNotBlank) ?: file?.basename.orEmpty(),
                durationText = file?.duration?.takeIf { it > 0 }?.let { formatPlayerPosition((it * 1000).toLong()) }.orEmpty(),
                studio = scene.studio?.name.orEmpty(),
                progress = 0f,
                thumbnailUrl = scene.paths.screenshot.url(),
                previewUrl = scene.paths.preview.url(),
                date = scene.date,
            )
        },
        galleries = findGalleries.galleries.map { gallery ->
            val fallback = gallery.folder?.path ?: gallery.files.firstOrNull()?.path
            SearchHit(
                id = gallery.id,
                title = gallery.title?.takeIf(String::isNotBlank) ?: fallback?.substringAfterLast('/').orEmpty(),
                subtitle = gallery.image_count.toString(),
                imageUrl = gallery.paths.cover.url(),
            )
        },
        images = findImages.images.map { image ->
            val file = image.visual_files.firstOrNull()
            val basename = file?.onImageFile?.basename ?: file?.onVideoFile?.basename
            GalleryImageModel(
                id = image.id,
                title = image.title?.takeIf(String::isNotBlank) ?: basename.orEmpty(),
                thumbnailUrl = image.paths.thumbnail.url(),
                previewUrl = image.paths.preview.url(),
                imageUrl = image.paths.image.url(),
                width = file?.onImageFile?.width ?: file?.onVideoFile?.width,
                height = file?.onImageFile?.height ?: file?.onVideoFile?.height,
                fileName = basename,
            )
        },
        performers = findPerformers.performers.map {
            SearchHit(it.id, it.name, it.disambiguation?.takeIf(String::isNotBlank), it.image_path.url())
        },
        studios = findStudios.studios.map { SearchHit(it.id, it.name, it.scene_count?.toString(), it.image_path.url()) },
        tags = findTags.tags.map { SearchHit(it.id, it.name, it.scene_count?.toString(), it.image_path.url()) },
        counts = mapOf(
            SearchKind.Videos to findScenes.count,
            SearchKind.Galleries to findGalleries.count,
            SearchKind.Images to findImages.count,
            SearchKind.Performers to findPerformers.count,
            SearchKind.Studios to findStudios.count,
            SearchKind.Tags to findTags.count,
        ),
    )
}

/** The last searches, newest first, on this device. */
class RecentSearches(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("stash_search", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())
    val items: StateFlow<List<String>> = state.asStateFlow()

    fun add(query: String) {
        val clean = query.trim().takeIf { it.length >= MIN_QUERY } ?: return
        save(listOf(clean) + state.value.filterNot { it.equals(clean, ignoreCase = true) })
    }

    fun remove(query: String) = save(state.value - query)

    fun clear() = save(emptyList())

    private fun load(): List<String> = prefs.getString(KEY, null)?.split('\n')?.filter(String::isNotBlank).orEmpty()

    private fun save(items: List<String>) {
        val kept = items.take(MAX)
        prefs.edit().putString(KEY, kept.joinToString("\n")).apply()
        state.value = kept
    }

    companion object {
        const val MIN_QUERY = 2
        private const val MAX = 8
        private const val KEY = "recent"
    }
}

/**
 * "See all" from the search hands its query (or a studio/tag) to Explore's own lists, which take it from here
 * the next time they're shown.
 */
sealed interface ExploreHandoff {
    data class Videos(val query: String = "", val tag: SearchHit? = null, val studio: SearchHit? = null) : ExploreHandoff
    data class Galleries(val query: String) : ExploreHandoff
    data class Images(val query: String) : ExploreHandoff
}

object ExploreHandoffs {
    private val state = MutableStateFlow<ExploreHandoff?>(null)
    val pending: StateFlow<ExploreHandoff?> = state.asStateFlow()

    fun send(handoff: ExploreHandoff) {
        state.value = handoff
    }

    /** Takes the pending handoff if it is of type [T]. */
    inline fun <reified T : ExploreHandoff> take(): T? = (pending.value as? T)?.also { clear() }

    fun clear() {
        state.value = null
    }
}
