package gomeng.dev.stashplayer.feature.downloads

import android.content.Context
import gomeng.dev.stashplayer.core.network.OnlineStashId
import org.json.JSONArray
import org.json.JSONObject

/** The download list kept on the phone, newest first. */
private const val HISTORY_LIMIT = 100
private const val HISTORY_PREFS = "stashfeed_downloads"
private const val HISTORY_KEY = "history"

/** Stores the download list on the phone so it is still there after the app restarts. Progress is not kept. */
internal class StashDownloadHistory(context: Context) {
    private val prefs = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)

    fun load(): List<StashDownload> = runCatching { decodeDownloadHistory(prefs.getString(HISTORY_KEY, null)) }.getOrDefault(emptyList())

    @Synchronized
    fun save(downloads: List<StashDownload>) {
        prefs.edit().putString(HISTORY_KEY, encodeDownloadHistory(downloads.take(HISTORY_LIMIT))).apply()
    }
}

internal fun encodeDownloadHistory(downloads: List<StashDownload>): String = JSONArray().apply {
    downloads.forEach { download ->
        put(
            JSONObject()
                .put("id", download.id)
                .put("url", download.url)
                .put("title", download.title)
                .put("quality", download.quality)
                .put("thumbnailUrl", download.thumbnailUrl)
                .put("createdAt", download.createdAt)
                .put("phase", download.phase.name)
                .put("kind", download.kind.name)
                .put("sceneId", download.sceneId)
                .put("imageId", download.imageId)
                .put("galleryId", download.galleryId)
                .put("agentJobId", download.agentJobId)
                .put("performerId", download.performerId)
                .put("newPerformer", download.newPerformer)
                .put("mediaCount", download.mediaCount)
                .put("failedPosts", download.failedPosts)
                .put("stashEndpoint", download.stashId?.endpoint)
                .put("stashId", download.stashId?.id)
                .put("error", download.error),
        )
    }
}.toString()

internal fun decodeDownloadHistory(json: String?): List<StashDownload> {
    val array = JSONArray(json ?: return emptyList())
    return (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        fun text(key: String) = if (item.isNull(key)) null else item.optString(key).takeIf { it.isNotBlank() }
        StashDownload(
            id = text("id") ?: return@mapNotNull null,
            url = text("url") ?: return@mapNotNull null,
            title = text("title"),
            quality = text("quality") ?: "best",
            thumbnailUrl = text("thumbnailUrl"),
            createdAt = item.optLong("createdAt"),
            phase = runCatching { DownloadPhase.valueOf(text("phase").orEmpty()) }.getOrDefault(DownloadPhase.Interrupted),
            kind = runCatching { DownloadKind.valueOf(text("kind").orEmpty()) }.getOrDefault(DownloadKind.Video),
            sceneId = text("sceneId"),
            imageId = text("imageId"),
            galleryId = text("galleryId"),
            agentJobId = text("agentJobId"),
            performerId = text("performerId"),
            newPerformer = text("newPerformer"),
            mediaCount = item.optInt("mediaCount"),
            failedPosts = item.optInt("failedPosts"),
            stashId = text("stashEndpoint")?.let { endpoint -> text("stashId")?.let { OnlineStashId(endpoint, it) } },
            error = text("error"),
        )
    }
}
