package gomeng.dev.stashplayer.core.model

import androidx.annotation.StringRes
import gomeng.dev.stashplayer.R

data class PerformerCardModel(
    val id: String,
    val name: String,
    val imageUrl: String? = null,
    val favorite: Boolean = false,
    val gender: String? = null,
    val sceneCount: Int = 0,
    val imageCount: Int = 0,
    val galleryCount: Int = 0,
    val rating100: Int? = null,
    val oCounter: Int? = null,
)

data class PerformerDetailModel(
    val card: PerformerCardModel,
    val aliases: List<String> = emptyList(),
    val details: String? = null,
    val birthdate: String? = null,
    val country: String? = null,
    val ethnicity: String? = null,
    val heightCm: Int? = null,
    val hairColor: String? = null,
    val eyeColor: String? = null,
    val tags: List<SceneCardTagChip> = emptyList(),
    val urls: List<String> = emptyList(),
)

data class StashPerformerPage(
    val performers: List<PerformerCardModel>,
    val totalCount: Int,
)

/** Which performers the Performers tab lists. "Following" maps to Stash's favorite flag, like the Binge plugin. */
enum class PerformerListScope(@StringRes val labelRes: Int) {
    Following(R.string.performers_scope_following),
    All(R.string.performers_scope_all),
}

enum class PerformerListSort(
    val graphQlSort: String,
    val direction: StashSortDirection,
    @StringRes val labelRes: Int,
) {
    Name("name", StashSortDirection.Asc, R.string.performers_sort_name),
    MostScenes("scenes_count", StashSortDirection.Desc, R.string.performers_sort_most_scenes),
    HighestRated("rating", StashSortDirection.Desc, R.string.performers_sort_rating),
    RecentlyAdded("created_at", StashSortDirection.Desc, R.string.performers_sort_recently_added),
    Random("random", StashSortDirection.Desc, R.string.performers_sort_random),
}

/** Scene sorts on the profile's Scenes tab — the same set the Binge plugin offers. */
enum class PerformerSceneSort(
    val graphQlSort: String,
    @StringRes val labelRes: Int,
) {
    Recent("date", R.string.performer_scene_sort_recent),
    MostViewed("play_count", R.string.performer_scene_sort_most_viewed),
    MostO("o_counter", R.string.performer_scene_sort_most_o),
    HighestRated("rating", R.string.performer_scene_sort_rating),
    RecentlyAdded("created_at", R.string.performer_scene_sort_recently_added),
}

/** One post in a performer's chronological feed (newest added first). */
sealed interface PerformerFeedItem {
    val key: String
    /** Stash `created_at`, ISO-8601; compared lexicographically. */
    val createdAt: String

    data class Scene(
        val scene: SceneCardModel,
        val date: String?,
        override val createdAt: String,
        /** The same scene with performers and frame size, for rendering it as a Home-style post. */
        val feed: FeedScene? = null,
    ) : PerformerFeedItem {
        override val key: String get() = "scene:${scene.id}"
    }

    data class Gallery(
        val gallery: GalleryCardModel,
        override val createdAt: String,
        val feed: FeedGallery? = null,
    ) : PerformerFeedItem {
        override val key: String get() = "gallery:${gallery.id}"
    }

    /**
     * Photos with the performer that aren't in one of her galleries (a single picture from someone else's
     * gallery, say), grouped by gallery or by day.
     */
    data class Photos(
        val images: List<GalleryImageModel>,
        override val createdAt: String,
        val galleryId: String? = null,
        val galleryTitle: String? = null,
        val performers: List<FeedPerformer> = emptyList(),
    ) : PerformerFeedItem {
        override val key: String get() = "photos:${images.first().id}"
    }
}

data class PerformerFeedPage<T : PerformerFeedItem>(
    val items: List<T>,
    val totalCount: Int,
)

/**
 * Merges two independently paged, newest-first sources (scenes and galleries) into one newest-first feed.
 *
 * Items are only released while both sources can still prove ordering: once a source's buffer runs dry but
 * the server has more pages, merging stops until that source is fetched again ([sourcesNeedingFetch]).
 */
data class PerformerFeedMergeState(
    val emitted: List<PerformerFeedItem> = emptyList(),
    val sceneBuffer: List<PerformerFeedItem.Scene> = emptyList(),
    val galleryBuffer: List<PerformerFeedItem.Gallery> = emptyList(),
    val photoBuffer: List<PerformerFeedItem.Photos> = emptyList(),
    val singlePhotoBuffer: List<PerformerFeedItem.Photos> = emptyList(),
    val nextScenePage: Int = 1,
    val nextGalleryPage: Int = 1,
    val nextPhotoPage: Int = 1,
    val nextSinglePhotoPage: Int = 1,
    val scenesExhausted: Boolean = false,
    val galleriesExhausted: Boolean = false,
    /** Start exhausted to merge only scenes and galleries (as before loose photos existed). */
    val photosExhausted: Boolean = false,
    /** Photos in no gallery at all; Stash can't return them together with the ones above. */
    val singlePhotosExhausted: Boolean = false,
) {
    val isComplete: Boolean
        get() = scenesExhausted && galleriesExhausted && photosExhausted && singlePhotosExhausted &&
            sceneBuffer.isEmpty() && galleryBuffer.isEmpty() && photoBuffer.isEmpty() && singlePhotoBuffer.isEmpty()

    val needsSceneFetch: Boolean get() = sceneBuffer.isEmpty() && !scenesExhausted
    val needsGalleryFetch: Boolean get() = galleryBuffer.isEmpty() && !galleriesExhausted
    val needsPhotoFetch: Boolean get() = photoBuffer.isEmpty() && !photosExhausted
    val needsSinglePhotoFetch: Boolean get() = singlePhotoBuffer.isEmpty() && !singlePhotosExhausted
    val needsFetch: Boolean get() = needsSceneFetch || needsGalleryFetch || needsPhotoFetch || needsSinglePhotoFetch

    /** [rawCount]: images on the server page before grouping, which decides whether more pages exist. */
    fun withPhotoPage(posts: List<PerformerFeedItem.Photos>, rawCount: Int, totalCount: Int, perPage: Int): PerformerFeedMergeState {
        val loadedSoFar = (nextPhotoPage - 1) * perPage + rawCount
        return copy(
            photoBuffer = photoBuffer + posts,
            nextPhotoPage = nextPhotoPage + 1,
            photosExhausted = rawCount == 0 || loadedSoFar >= totalCount,
        )
    }

    /** Like [withPhotoPage], for photos that are in no gallery. */
    fun withSinglePhotoPage(posts: List<PerformerFeedItem.Photos>, rawCount: Int, totalCount: Int, perPage: Int): PerformerFeedMergeState {
        val loadedSoFar = (nextSinglePhotoPage - 1) * perPage + rawCount
        return copy(
            singlePhotoBuffer = singlePhotoBuffer + posts,
            nextSinglePhotoPage = nextSinglePhotoPage + 1,
            singlePhotosExhausted = rawCount == 0 || loadedSoFar >= totalCount,
        )
    }

    fun withScenePage(page: PerformerFeedPage<PerformerFeedItem.Scene>, perPage: Int): PerformerFeedMergeState {
        val loadedSoFar = (nextScenePage - 1) * perPage + page.items.size
        return copy(
            sceneBuffer = sceneBuffer + page.items,
            nextScenePage = nextScenePage + 1,
            scenesExhausted = page.items.isEmpty() || loadedSoFar >= page.totalCount,
        )
    }

    fun withGalleryPage(page: PerformerFeedPage<PerformerFeedItem.Gallery>, perPage: Int): PerformerFeedMergeState {
        val loadedSoFar = (nextGalleryPage - 1) * perPage + page.items.size
        return copy(
            galleryBuffer = galleryBuffer + page.items,
            nextGalleryPage = nextGalleryPage + 1,
            galleriesExhausted = page.items.isEmpty() || loadedSoFar >= page.totalCount,
        )
    }

    /** Moves every item whose position is already certain from the buffers into [emitted]. */
    fun merge(): PerformerFeedMergeState {
        val output = emitted.toMutableList()
        val scenes = ArrayDeque(sceneBuffer)
        val galleries = ArrayDeque(galleryBuffer)
        val photos = ArrayDeque(photoBuffer)
        val singlePhotos = ArrayDeque(singlePhotoBuffer)
        val sources = listOf(
            scenes to scenesExhausted,
            galleries to galleriesExhausted,
            photos to photosExhausted,
            singlePhotos to singlePhotosExhausted,
        )
        while (true) {
            // The newest head is certain only when every source either has a head or has nothing more.
            if (sources.any { (buffer, exhausted) -> buffer.isEmpty() && !exhausted }) break
            val next = sources.mapNotNull { (buffer, _) -> buffer.firstOrNull()?.let { buffer to it } }
                .maxByOrNull { (_, item) -> item.createdAt } ?: break
            output += next.first.removeFirst()
        }
        return copy(
            emitted = output,
            sceneBuffer = scenes.toList(),
            galleryBuffer = galleries.toList(),
            photoBuffer = photos.toList(),
            singlePhotoBuffer = singlePhotos.toList(),
        )
    }
}
