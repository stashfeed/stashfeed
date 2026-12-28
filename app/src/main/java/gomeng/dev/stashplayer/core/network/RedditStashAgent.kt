package gomeng.dev.stashplayer.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/**
 * The Reddit Stash Agent plugin (github.com/carport727/reddit-stash-agent). Its plugin ID, task names and operation
 * modes are the plugin's public interface. A sync is started as a task, so it shows up in Stash's job queue with
 * progress, and the status comes from the read-only `status` operation.
 */
object RedditStashAgent {
    const val PLUGIN_ID = "reddit-stash-agent"
    const val TASK_START_SYNC = "Start Reddit Sync"

    const val SETTING_ENABLED = "enabled"
    const val SETTING_INTERVAL_HOURS = "interval_hours"
    const val DEFAULT_INTERVAL_HOURS = 6.0
}

private const val OUTDATED_AGENT_MESSAGE =
    "The Reddit Stash Agent on your server is older than 0.8.0 and can't download single posts. Update the agent container."

private const val AGENT_TOO_OLD_FOR_SITES =
    "Erome and RedGIFs profiles need the Reddit Stash Agent 0.12.0 or newer. Update the agent container and its plugin in Stash."

/** The first agent version that downloads videos from any site. */
private val VIDEO_AGENT_VERSION = listOf(0, 13)

private const val SITE_CHECK_POLL_MS = 1_000L
private const val SITE_CHECK_TIMEOUT_MS = 5 * 60_000L

/** What an Erome or RedGIFs link holds, before anything is downloaded. */
data class AgentSiteCheck(
    val user: String?,
    val title: String?,
    val thumbnailUrl: String?,
    val posts: Int,
    val newPosts: Int,
    /** Null for Erome users, whose albums are only opened when they are downloaded. */
    val videos: Int?,
    val images: Int?,
    /** The performer whose links contain this profile. */
    val performerId: String?,
    val performerName: String?,
)

/** What a link of any other site holds, and the scene or image in the library that already has this link. */
data class AgentVideoCheck(val metadata: DownloaderMetadata, val sceneId: String?, val imageId: String?)

/** A single-post download on the agent (0.8.0+), as `download_post` and `download_status` report it. */
data class RedditAgentDownload(
    val id: String,
    /** queued, running, success or failed. */
    val status: String,
    val progress: Float,
    val stepLabel: String?,
    val error: String?,
    val title: String?,
    val alreadyDownloaded: Boolean,
    val sceneIds: List<String>,
    val imageIds: List<String>,
    val galleryId: String?,
    val performerId: String? = null,
    /** Posts of a profile that could not be downloaded completely; the next run tries them again. */
    val failedPosts: Int = 0,
    val url: String? = null,
    val thumbnailUrl: String? = null,
    /** Size and speed, while a video is being downloaded. */
    val transfer: DownloaderProgress? = null,
) {
    val finished: Boolean get() = status != "queued" && status != "running"
}

data class RedditAgentCookies(
    val present: Boolean,
    val expired: Boolean,
    val daysLeft: Int?,
    val expiresAt: String?,
)

data class RedditAgentStatus(
    val running: Boolean,
    val lastResult: String?,
    val lastStartedAt: String?,
    val lastFinishedAt: String?,
    val lastError: String?,
    val step: Int,
    val stepCount: Int,
    val stepLabel: String?,
    val progress: Float,
    val summary: Map<String, String>,
    val autoSyncEnabled: Boolean,
    val intervalHours: Double,
    val nextRunAt: String?,
    val cookies: RedditAgentCookies?,
    val version: String?,
)

class RedditStashAgentClient(private val admin: StashServerAdminClient) {
    suspend fun status(): RedditAgentStatus = parseRedditAgentStatus(operation("status"))

    /** Queues "Start Reddit Sync": Stash runs it as a job that follows the sync with progress until it ends. */
    suspend fun startSync(): String = admin.runPluginTask(RedditStashAgent.PLUGIN_ID, RedditStashAgent.TASK_START_SYNC)

    suspend fun cancelSync() {
        operation("cancel")
    }

    /** Hands one Reddit post to the agent, which downloads it with its Reddit login and imports it into Stash. */
    suspend fun downloadPost(url: String): RedditAgentDownload = try {
        parseRedditAgentDownload(operation(mapOf("mode" to "download_post", "url" to url, "wait" to false)))
    } catch (failure: IllegalStateException) {
        // The plugin in Stash is new enough, but the agent service behind it doesn't know single downloads yet.
        if ("HTTP 404" in failure.message.orEmpty()) error(OUTDATED_AGENT_MESSAGE) else throw failure
    }

    /** Looks at an Erome or RedGIFs link on the server and waits for the answer (a large profile takes a while). */
    suspend fun checkSiteLink(url: String): AgentSiteCheck = siteOperation { parseAgentSiteCheck(checkLink(url)) }

    /** Whether the agent takes links of any site; both the plugin in Stash and the container have to be new enough. */
    suspend fun downloadsVideos(): Boolean {
        val plugin = admin.plugins().firstOrNull { it.id == RedditStashAgent.PLUGIN_ID && it.enabled } ?: return false
        return isVideoAgentVersion(plugin.version) && isVideoAgentVersion(status().version)
    }

    suspend fun checkVideoLink(url: String): AgentVideoCheck = parseAgentVideoCheck(checkLink(url))

    /** Hands a video page (or an image link) to the agent, which downloads, checks and imports it on its own. */
    suspend fun downloadVideo(
        url: String,
        title: String?,
        quality: String,
        performerId: String?,
        newPerformer: String?,
        stashId: OnlineStashId?,
        force: Boolean,
    ): RedditAgentDownload {
        val args = mapOf(
            "mode" to "download",
            "url" to url,
            "wait" to false,
            "title" to title,
            "quality" to quality,
            "performer_id" to performerId,
            "new_performer" to newPerformer,
            "stash_id" to stashId?.id,
            "stash_endpoint" to stashId?.endpoint,
            "force" to force,
        )
        return parseRedditAgentDownload(operation(args.filterValues { it != null }))
    }

    /** The agent's own download list, which also holds downloads started on its page in Stash. */
    suspend fun downloads(): List<RedditAgentDownload> {
        val jobs = operation("downloads").optJSONArray("downloads") ?: return emptyList()
        return (0 until jobs.length()).mapNotNull { index -> jobs.optJSONObject(index)?.let(::parseRedditAgentDownload) }
    }

    private suspend fun checkLink(url: String): JSONObject {
        var job = operation(mapOf("mode" to "check_link", "url" to url))
        val id = job.optNullableString("id") ?: error("The agent returned no job")
        withTimeoutOrNull(SITE_CHECK_TIMEOUT_MS) {
            while (job.optString("status") == "queued" || job.optString("status") == "running") {
                delay(SITE_CHECK_POLL_MS)
                job = operation(mapOf("mode" to "download_status", "id" to id))
            }
        } ?: error("The agent took too long to read this link")
        if (job.optString("status") != "success") error(job.optNullableString("error") ?: "The agent could not read this link")
        return job.optJSONObject("result") ?: error("The agent returned no result")
    }

    /** Downloads everything new behind an Erome or RedGIFs link for a performer, or for a new one with that name. */
    suspend fun downloadSiteLink(url: String, performerId: String?, newPerformer: String?): RedditAgentDownload = siteOperation {
        val args = mapOf("mode" to "download_post", "url" to url, "wait" to false, "performer_id" to performerId, "new_performer" to newPerformer)
        parseRedditAgentDownload(operation(args.filterValues { it != null }))
    }

    suspend fun cancelDownload(id: String) {
        operation(mapOf("mode" to "cancel_download", "id" to id))
    }

    private suspend fun <T> siteOperation(block: suspend () -> T): T = try {
        block()
    } catch (failure: IllegalStateException) {
        if (failure !is CancellationException && isOutdatedAgentError(failure.message)) error(AGENT_TOO_OLD_FOR_SITES) else throw failure
    }

    suspend fun downloadStatus(id: String): RedditAgentDownload =
        parseRedditAgentDownload(operation(mapOf("mode" to "download_status", "id" to id)))

    /** Saves the auto-sync settings in Stash, then pushes them to the agent, which only reads them on "config". */
    suspend fun setAutoSync(enabled: Boolean, intervalHours: Double) {
        val settings = admin.pluginSettings(RedditStashAgent.PLUGIN_ID).toMap()
        settings[RedditStashAgent.SETTING_ENABLED] = enabled
        settings[RedditStashAgent.SETTING_INTERVAL_HOURS] = intervalHours
        admin.configurePlugin(RedditStashAgent.PLUGIN_ID, settings)
        operation("config")
    }

    private suspend fun operation(mode: String): JSONObject = operation(mapOf("mode" to mode))

    private suspend fun operation(args: Map<String, Any?>): JSONObject =
        admin.runPluginOperation(RedditStashAgent.PLUGIN_ID, args) ?: JSONObject()
}

private fun JSONObject.toMap(): MutableMap<String, Any?> =
    keys().asSequence().associateWithTo(mutableMapOf()) { key -> if (isNull(key)) null else get(key) }

/** An older plugin doesn't know the operation; an older agent doesn't know the address or takes only Reddit posts. */
internal fun isOutdatedAgentError(message: String?): Boolean =
    listOf("Unknown mode", "HTTP 404", "HTTP 405", "Not a Reddit post link").any { it in message.orEmpty() }

internal fun isVideoAgentVersion(version: String?): Boolean {
    val parts = version.orEmpty().split('.').map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val major = parts.getOrElse(0) { 0 }
    return major > VIDEO_AGENT_VERSION[0] || (major == VIDEO_AGENT_VERSION[0] && parts.getOrElse(1) { 0 } >= VIDEO_AGENT_VERSION[1])
}

internal fun parseAgentVideoCheck(json: JSONObject): AgentVideoCheck {
    fun names(key: String): List<String> {
        val array = json.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }
    }
    return AgentVideoCheck(
        metadata = DownloaderMetadata(
            title = json.optNullableString("title"),
            uploader = json.optNullableString("uploader"),
            durationSeconds = if (json.isNull("duration")) null else json.optDouble("duration"),
            height = if (json.isNull("height")) null else json.optInt("height"),
            thumbnailUrl = json.optNullableString("thumbnail_url"),
            performers = names("performers"),
            tags = names("tags"),
        ),
        sceneId = json.optNullableString("scene_id"),
        imageId = json.optNullableString("image_id"),
    )
}

private fun parseAgentTransfer(json: JSONObject): DownloaderProgress {
    fun number(key: String) = if (json.isNull(key)) null else json.optDouble(key).takeIf { !it.isNaN() }
    return DownloaderProgress(
        percentage = null,
        downloadedBytes = number("downloaded_bytes")?.toLong(),
        totalBytes = number("total_bytes")?.toLong(),
        speedBytesPerSecond = number("speed"),
        etaSeconds = number("eta")?.toLong(),
    )
}

internal fun parseAgentSiteCheck(json: JSONObject): AgentSiteCheck {
    val performer = json.optJSONObject("performer")
    fun count(key: String) = if (json.isNull(key)) null else json.optInt(key)
    return AgentSiteCheck(
        user = json.optNullableString("user"),
        title = json.optNullableString("title"),
        thumbnailUrl = json.optNullableString("thumbnail_url"),
        posts = json.optInt("posts"),
        newPosts = json.optInt("posts_new"),
        videos = count("videos"),
        images = count("images"),
        performerId = performer?.optNullableString("id"),
        performerName = performer?.optNullableString("name"),
    )
}

internal fun parseRedditAgentStatus(json: JSONObject): RedditAgentStatus {
    val scheduler = json.optJSONObject("scheduler") ?: JSONObject()
    val summary = json.optJSONObject("summary") ?: JSONObject()
    return RedditAgentStatus(
        running = json.optBoolean("running"),
        lastResult = json.optNullableString("last_result"),
        lastStartedAt = json.optNullableString("last_started_at"),
        lastFinishedAt = json.optNullableString("last_finished_at"),
        lastError = json.optNullableString("last_error"),
        step = json.optInt("step"),
        stepCount = json.optInt("step_count"),
        stepLabel = json.optNullableString("step_label"),
        progress = json.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f),
        summary = summary.keys().asSequence().associateWith { key -> summary.opt(key)?.toString().orEmpty() },
        autoSyncEnabled = scheduler.optBoolean("enabled"),
        intervalHours = scheduler.optDouble("interval_hours", RedditStashAgent.DEFAULT_INTERVAL_HOURS),
        nextRunAt = scheduler.optNullableString("next_run_at"),
        cookies = json.optJSONObject("reddit_cookies")?.let { cookies ->
            RedditAgentCookies(
                present = cookies.optBoolean("present"),
                expired = cookies.optBoolean("expired"),
                daysLeft = if (cookies.isNull("days_left") || !cookies.has("days_left")) null else cookies.optInt("days_left"),
                expiresAt = cookies.optNullableString("expires_at"),
            )
        },
        version = json.optNullableString("version"),
    )
}

internal fun parseRedditAgentDownload(json: JSONObject): RedditAgentDownload {
    val result = json.optJSONObject("result") ?: JSONObject()
    fun ids(key: String): List<String> {
        val array = result.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }
    return RedditAgentDownload(
        id = json.optNullableString("id") ?: error("The agent returned no download job"),
        status = json.optNullableString("status") ?: "queued",
        progress = json.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f),
        stepLabel = json.optNullableString("step_label"),
        error = json.optNullableString("error"),
        title = result.optNullableString("title") ?: json.optNullableString("title"),
        alreadyDownloaded = result.optBoolean("already_downloaded"),
        sceneIds = ids("scene_ids"),
        imageIds = ids("image_ids"),
        galleryId = result.optNullableString("gallery_id"),
        performerId = result.optNullableString("performer_id"),
        failedPosts = result.optInt("posts_failed"),
        url = json.optNullableString("url"),
        thumbnailUrl = json.optNullableString("thumbnail_url"),
        transfer = json.optJSONObject("transfer")?.let(::parseAgentTransfer),
    )
}
