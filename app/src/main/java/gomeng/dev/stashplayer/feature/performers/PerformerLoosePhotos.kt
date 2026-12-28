package gomeng.dev.stashplayer.feature.performers

import com.apollographql.apollo.api.Optional
import gomeng.dev.stashplayer.core.model.FeedPerformer
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.PerformerFeedItem
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.graphql.PerformerLoosePhotosQuery
import gomeng.dev.stashplayer.graphql.type.CriterionModifier
import gomeng.dev.stashplayer.graphql.type.GalleryFilterType
import gomeng.dev.stashplayer.graphql.type.ImageFilterType
import gomeng.dev.stashplayer.graphql.type.MultiCriterionInput

/** One photo of the performer outside her galleries, with what grouping needs. */
internal data class LoosePhoto(
    val image: GalleryImageModel,
    val createdAt: String,
    val galleryId: String?,
    val galleryTitle: String?,
    val performers: List<FeedPerformer>,
)

internal data class LoosePhotoPage(val photos: List<LoosePhoto>, val rawCount: Int, val totalCount: Int)

/**
 * Photos tagged with the performer from galleries that aren't tagged with her: a single picture from a gallery of
 * someone else. Her own galleries already show as gallery posts. Stash joins the galleries for this filter, so it
 * never returns photos without a gallery; [performerSinglePhotos] gets those.
 */
internal suspend fun StashGraphQlClient.performerLoosePhotos(performerId: String, page: Int, perPage: Int): LoosePhotoPage {
    val withPerformer = Optional.present(MultiCriterionInput(value = Optional.present(listOf(performerId)), modifier = CriterionModifier.INCLUDES))
    val filter = ImageFilterType(
        performers = withPerformer,
        NOT = Optional.present(ImageFilterType(galleries_filter = Optional.present(GalleryFilterType(performers = withPerformer)))),
    )
    return loosePhotos(filter, performerId, page, perPage)
}

/** Photos tagged with the performer that are in no gallery at all. */
internal suspend fun StashGraphQlClient.performerSinglePhotos(performerId: String, page: Int, perPage: Int): LoosePhotoPage {
    val withPerformer = Optional.present(MultiCriterionInput(value = Optional.present(listOf(performerId)), modifier = CriterionModifier.INCLUDES))
    val filter = ImageFilterType(performers = withPerformer, is_missing = Optional.present("galleries"))
    return loosePhotos(filter, performerId, page, perPage)
}

private suspend fun StashGraphQlClient.loosePhotos(filter: ImageFilterType, performerId: String, page: Int, perPage: Int): LoosePhotoPage {
    val result = run(PerformerLoosePhotosQuery(perPage = perPage, page = page, filter = Optional.present(filter))).findImages
    fun String?.url(): String? = this?.trim()?.takeIf { it.isNotEmpty() }?.let(::authenticatedUrl)
    val photos = result.images
        // The server already leaves these out; this also covers older Stash versions without sub-filters.
        .filterNot { image -> image.galleries.any { gallery -> gallery.performers.any { it.id == performerId } } }
        .map { image ->
            val file = image.visual_files.firstOrNull()
            val basename = file?.onImageFile?.basename ?: file?.onVideoFile?.basename
            val gallery = image.galleries.firstOrNull()
            LoosePhoto(
                image = GalleryImageModel(
                    id = image.id,
                    title = image.title?.takeIf(String::isNotBlank) ?: basename.orEmpty(),
                    thumbnailUrl = image.paths.thumbnail.url(),
                    previewUrl = image.paths.preview.url(),
                    imageUrl = image.paths.image.url(),
                    width = file?.onImageFile?.width ?: file?.onVideoFile?.width,
                    height = file?.onImageFile?.height ?: file?.onVideoFile?.height,
                    fileName = basename,
                    createdAt = image.created_at,
                ),
                createdAt = image.created_at,
                galleryId = gallery?.id,
                galleryTitle = gallery?.title?.takeIf(String::isNotBlank),
                performers = image.performers.map { FeedPerformer(it.id, it.name, it.image_path.url(), favorite = it.favorite) },
            )
        }
    return LoosePhotoPage(photos, rawCount = result.images.size, totalCount = result.count)
}

/** Neighbouring photos from the same gallery (or, without a gallery, the same day) become one post. */
internal fun groupLoosePhotos(photos: List<LoosePhoto>): List<PerformerFeedItem.Photos> {
    val groups = mutableListOf<MutableList<LoosePhoto>>()
    photos.forEach { photo ->
        val last = groups.lastOrNull()?.last()
        val same = last != null && if (photo.galleryId != null || last.galleryId != null) {
            photo.galleryId == last.galleryId
        } else {
            photo.createdAt.take(10) == last.createdAt.take(10)
        }
        if (same) groups.last() += photo else groups += mutableListOf(photo)
    }
    return groups.map { group ->
        PerformerFeedItem.Photos(
            images = group.map { it.image },
            createdAt = group.first().createdAt,
            galleryId = group.first().galleryId,
            galleryTitle = group.first().galleryTitle,
            performers = group.flatMap { it.performers }.distinctBy { it.id },
        )
    }
}
