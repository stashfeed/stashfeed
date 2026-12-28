package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.graphql.FeedGalleriesPageQuery
import gomeng.dev.stashplayer.graphql.FeedPhotosPageQuery
import gomeng.dev.stashplayer.graphql.FeedScenesPageQuery
import gomeng.dev.stashplayer.core.model.FeedGallery
import gomeng.dev.stashplayer.core.model.FeedPerformer
import gomeng.dev.stashplayer.core.model.FeedPhoto
import gomeng.dev.stashplayer.core.model.FeedScene
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.model.StashPerformerGender
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import org.json.JSONArray
import org.json.JSONObject

/** Posts per request; the feed window is fetched page by page until it is complete. */
const val HOME_FEED_PAGE_SIZE = 200

/** Guard against a runaway loop: at most this many pages per window query (40,000 posts). */
const val HOME_FEED_MAX_PAGES = 200

/** Which timestamp the window applies to: when it was added (`created_at`) or released (`date`). */
enum class HomeFeedWindowField(val graphQlField: String) {
    CreatedAt("created_at"),
    Date("date"),
}

/** Paged feed scenes (a performer's profile feed): same fields as the Home window query, plus the total. */
internal val FEED_SCENES_PAGE_QUERY = FeedScenesPageQuery.OPERATION_DOCUMENT

internal val FEED_GALLERIES_PAGE_QUERY = FeedGalleriesPageQuery.OPERATION_DOCUMENT

internal val FEED_PHOTOS_PAGE_QUERY = FeedPhotosPageQuery.OPERATION_DOCUMENT

/** One page of feed posts and the total they come from. */
data class FeedPage<T>(val items: List<T>, val totalCount: Int)

internal fun parseFeedPageCount(json: String, root: String): Int =
    parseGraphQlData(json).optJSONObject(root)?.optInt("count") ?: 0

/** The criterion that limits the feed to posts added (or released) after [since]; [newer] false: before it. */
internal fun homeFeedWindowCriterion(field: HomeFeedWindowField, since: String, newer: Boolean = true): Pair<String, Any?> =
    field.graphQlField to mapOf("value" to since, "modifier" to if (newer) "GREATER_THAN" else "LESS_THAN")

/** Fetches pages until the result is complete (fewer than a page, or the total reached). */
internal suspend fun <T> collectAllFeedPages(fetch: suspend (page: Int) -> FeedPage<T>): List<T> {
    val all = mutableListOf<T>()
    for (page in 1..HOME_FEED_MAX_PAGES) {
        val result = fetch(page)
        all += result.items
        if (result.items.size < HOME_FEED_PAGE_SIZE || all.size >= result.totalCount) break
    }
    return all
}

internal fun parseHomeFeedScenesResponse(json: String, resolveUrl: (String) -> String): List<FeedScene> =
    parseGraphQlData(json).optJSONObject("findScenes")?.optJSONArray("scenes").objects().mapNotNull { scene ->
        val id = scene.optTrimmedString("id") ?: return@mapNotNull null
        val createdAt = scene.optTrimmedString("created_at") ?: return@mapNotNull null
        val file = scene.optJSONArray("files").objects().firstOrNull()
        val duration = file?.optDouble("duration", 0.0)?.takeUnless { it.isNaN() } ?: 0.0
        val resume = scene.optDouble("resume_time", 0.0).takeUnless { it.isNaN() } ?: 0.0
        val paths = scene.optJSONObject("paths")
        val performers = scene.optJSONArray("performers").objects().mapNotNull { it.toFeedPerformerOrNull(resolveUrl) }
        FeedScene(
            scene = SceneCardModel(
                id = id,
                title = scene.optTrimmedString("title") ?: file?.optTrimmedString("basename") ?: id,
                durationText = formatPlayerPosition((duration * 1000.0).toLong()),
                studio = scene.optJSONObject("studio")?.optTrimmedString("name").orEmpty(),
                progress = if (duration > 0.0) (resume / duration).toFloat().coerceIn(0f, 1f) else 0f,
                thumbnailUrl = paths?.optTrimmedString("screenshot")?.let(resolveUrl),
                playCount = scene.optIntOrNull("play_count"),
                tagChips = scene.optJSONArray("tags").objects().mapNotNull { it.toChipOrNull() },
                performerChips = performers.map { SceneCardTagChip(id = it.id, label = it.name) },
                date = scene.optTrimmedString("date"),
                createdAt = createdAt,
                oCounter = scene.optIntOrNull("o_counter"),
                rating100 = scene.optIntOrNull("rating100"),
            ),
            performers = performers,
            previewUrl = paths?.optTrimmedString("preview")?.let(resolveUrl),
            animatedPreviewUrl = paths?.optTrimmedString("webp")?.let(resolveUrl),
            createdAt = createdAt,
            date = scene.optTrimmedString("date"),
            width = file?.optIntOrNull("width"),
            height = file?.optIntOrNull("height"),
        )
    }

internal fun parseHomeFeedGalleriesResponse(json: String, resolveUrl: (String) -> String): List<FeedGallery> =
    parseGraphQlData(json).optJSONObject("findGalleries")?.optJSONArray("galleries").objects().mapNotNull { gallery ->
        val id = gallery.optTrimmedString("id") ?: return@mapNotNull null
        val createdAt = gallery.optTrimmedString("created_at") ?: return@mapNotNull null
        val folder = gallery.optJSONObject("folder")
        val files = gallery.optJSONArray("files").objects()
        val performers = gallery.optJSONArray("performers").objects().mapNotNull { it.toFeedPerformerOrNull(resolveUrl) }
        FeedGallery(
            gallery = GalleryCardModel(
                id = id,
                title = gallery.optTrimmedString("title")
                    ?: folder?.optTrimmedString("basename")
                    ?: files.firstNotNullOfOrNull { it.optTrimmedString("basename") }
                    ?: id,
                coverUrl = gallery.optJSONObject("paths")?.optTrimmedString("cover")?.let(resolveUrl),
                imageCount = gallery.optIntOrNull("image_count"),
                date = gallery.optTrimmedString("date"),
                studio = gallery.optJSONObject("studio")?.optTrimmedString("name"),
                performerCount = performers.size,
                performerChips = performers.map { SceneCardTagChip(id = it.id, label = it.name) },
                createdAt = createdAt,
            ),
            performers = performers,
            createdAt = createdAt,
            paths = listOfNotNull(folder?.optTrimmedString("path")) + files.mapNotNull { it.optTrimmedString("path") },
        )
    }

internal fun parseFeedPhotosResponse(json: String, resolveUrl: (String) -> String): List<FeedPhoto> =
    parseGraphQlData(json).optJSONObject("findImages")?.optJSONArray("images").objects().mapNotNull { image ->
        val id = image.optTrimmedString("id") ?: return@mapNotNull null
        val createdAt = image.optTrimmedString("created_at") ?: return@mapNotNull null
        val files = image.optJSONArray("visual_files").objects()
        val file = files.firstOrNull()
        val paths = image.optJSONObject("paths")
        FeedPhoto(
            image = GalleryImageModel(
                id = id,
                title = image.optTrimmedString("title") ?: file?.optTrimmedString("basename").orEmpty(),
                thumbnailUrl = paths?.optTrimmedString("thumbnail")?.let(resolveUrl),
                previewUrl = paths?.optTrimmedString("preview")?.let(resolveUrl),
                imageUrl = paths?.optTrimmedString("image")?.let(resolveUrl),
                width = file?.optIntOrNull("width"),
                height = file?.optIntOrNull("height"),
                fileName = file?.optTrimmedString("basename"),
                createdAt = createdAt,
            ),
            performers = image.optJSONArray("performers").objects().mapNotNull { it.toFeedPerformerOrNull(resolveUrl) },
            createdAt = createdAt,
            paths = files.mapNotNull { it.optTrimmedString("path") },
        )
    }

private fun JSONObject.toFeedPerformerOrNull(resolveUrl: (String) -> String): FeedPerformer? {
    val id = optTrimmedString("id") ?: return null
    val name = optTrimmedString("name") ?: return null
    return FeedPerformer(
        id = id,
        name = name,
        imageUrl = optTrimmedString("image_path")?.let(resolveUrl),
        gender = StashPerformerGender.fromGraphQl(optTrimmedString("gender")),
        favorite = optBoolean("favorite", false),
    )
}

private fun JSONObject.toChipOrNull(): SceneCardTagChip? {
    val id = optTrimmedString("id") ?: return null
    val name = optTrimmedString("name") ?: return null
    return SceneCardTagChip(id = id, label = name)
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONObject.optTrimmedString(name: String): String? =
    if (!has(name) || isNull(name)) null else optString(name).trim().takeIf { it.isNotBlank() }

private fun JSONObject.optIntOrNull(name: String): Int? =
    if (!has(name) || isNull(name)) null else optInt(name)
