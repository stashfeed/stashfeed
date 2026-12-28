package gomeng.dev.stashplayer.core.network

import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** The entry of a stash-box a video comes from, as Stash stores it on a scene. */
data class OnlineStashId(val endpoint: String, val id: String)

/** A video of a performer found online; it may or may not be in the library. */
data class OnlineVideo(
    /** Identifies the video within its source, e.g. the view key or the stash-box ID. */
    val key: String,
    val title: String,
    /** The page to open in the browser. */
    val pageUrl: String,
    /** A page the Stash Downloader can fetch the video from; null when there is only a paid or unknown site. */
    val downloadUrl: String?,
    val thumbnailUrl: String? = null,
    val durationText: String? = null,
    /** `yyyy-MM-dd` */
    val date: String? = null,
    val studio: String? = null,
    val stashId: OnlineStashId? = null,
)

data class OnlineVideoPage(val videos: List<OnlineVideo>, val hasMore: Boolean, val totalCount: Int? = null)

/** One place that lists videos of a performer. */
sealed interface OnlineSource {
    val id: String
    val label: String

    /** Not a data class: its text form must never contain the API key. */
    class StashBox(override val label: String, val endpoint: String, val apiKey: String, val performerIds: List<String>) : OnlineSource {
        override val id: String get() = "box:$endpoint"
        override fun toString(): String = "StashBox($endpoint)"
    }

    data class Pornhub(override val label: String, val profileUrl: String) : OnlineSource {
        override val id: String get() = profileUrl
    }

    data class XHamster(override val label: String, val profileUrl: String) : OnlineSource {
        override val id: String get() = profileUrl
    }
}

private val PORNHUB_PROFILE = Regex("""pornhub\.(?:com|org|net)/(model|pornstar|channels)/([^/?#\s]+)""", RegexOption.IGNORE_CASE)
private val XHAMSTER_PROFILE = Regex("""xhamster\d*\.(?:com|desi)/(creators|pornstars|users|channels)/([^/?#\s]+)""", RegexOption.IGNORE_CASE)

/** The Pornhub and xHamster profiles among a performer's [urls], each once; several on one site show their name. */
internal fun profileSources(urls: List<String>): List<OnlineSource> {
    fun profiles(pattern: Regex, base: String) = urls
        .mapNotNull { pattern.find(it) }
        .map { "$base/${it.groupValues[1].lowercase()}/${it.groupValues[2]}" }
        .distinctBy(String::lowercase)

    fun label(site: String, all: List<String>, url: String) = if (all.size == 1) site else "$site · ${url.substringAfterLast('/')}"
    val pornhub = profiles(PORNHUB_PROFILE, "https://www.pornhub.com")
    val xhamster = profiles(XHAMSTER_PROFILE, "https://xhamster.com")
    return pornhub.map { OnlineSource.Pornhub(label("Pornhub", pornhub, it), it) } +
        xhamster.map { OnlineSource.XHamster(label("xHamster", xhamster, it), it) }
}

/** Sites whose videos are free and that yt-dlp can download. */
private val FREE_VIDEO_HOSTS = listOf(
    "pornhub.com", "pornhub.org", "xhamster.com", "xhamster.desi", "xvideos.com", "xnxx.com", "redtube.com", "youporn.com",
    "tube8.com", "spankbang.com", "eporner.com", "redgifs.com", "txxx.com", "hqporner.com",
)

/** Whether [url] is a single video on a free site, not a profile or a site's front page. */
internal fun isFreeVideoUrl(url: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    val host = parsed.host
    if (FREE_VIDEO_HOSTS.none { host == it || host.endsWith(".$it") }) return false
    return when {
        "pornhub." in host -> PORNHUB_VIEW_KEY.containsMatchIn(url)
        "xhamster." in host -> parsed.pathSegments.firstOrNull() in setOf("videos", "shorts", "movies")
        else -> parsed.encodedPath.trim('/').isNotEmpty()
    }
}

private val PORNHUB_VIEW_KEY = Regex("""[?&]viewkey=([0-9a-z]+)""", RegexOption.IGNORE_CASE)
private val XHAMSTER_VIDEO_ID = Regex("""xhamster\d*\.[a-z]+/(?:videos|shorts)/(?:.*-)?(xh\w+|\d+)/?(?:[?#].*)?$""", RegexOption.IGNORE_CASE)

/**
 * The part of a video's address that stays the same whatever the language subdomain, title or tracking parameters,
 * so a video counts as "in Stash" even when it was saved with a slightly different link.
 */
internal fun onlineVideoKey(url: String): String =
    PORNHUB_VIEW_KEY.find(url)?.let { "viewkey=${it.groupValues[1]}" }
        ?: XHAMSTER_VIDEO_ID.find(url)?.groupValues?.get(1)
        ?: urlMatchKey(url)

/** Matches every scene URL containing one of [keys], for Stash's regular expression filter. */
internal fun onlineUrlPattern(keys: Collection<String>): String =
    keys.joinToString("|") { key -> key.replace(Regex("""[^A-Za-z0-9_/=-]""")) { "\\" + it.value } }

/** Reads the videos of an [OnlineSource], newest first. */
class OnlineVideoClient(private val http: OkHttpClient = StashHttp.shared) {
    /** An API key must reach nobody but its own box, so these requests never follow a redirect. */
    private val boxHttp by lazy { http.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    suspend fun page(source: OnlineSource, page: Int): OnlineVideoPage = when (source) {
        is OnlineSource.StashBox -> if (isThePornDb(source.endpoint)) thePornDb(source, page) else stashBox(source, page)
        is OnlineSource.Pornhub -> parsePornhubVideos(html("${source.profileUrl}/videos?page=$page"))
        is OnlineSource.XHamster -> parseXHamsterVideos(html(xHamsterPageUrl(source.profileUrl, page)))
    }

    private suspend fun stashBox(source: OnlineSource.StashBox, page: Int): OnlineVideoPage {
        val variables = JSONObject().put("ids", JSONArray(source.performerIds)).put("page", page).put("perPage", BOX_PAGE_SIZE)
        val body = JSONObject().put("query", BOX_SCENES_QUERY).put("variables", variables).toString()
        val request = Request.Builder().url(source.endpoint)
            .header("ApiKey", source.apiKey)
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return parseStashBoxScenes(send(boxHttp, request, source.label), source.endpoint, page)
    }

    /** ThePornDB is no stash-box; its own interface lists a performer's scenes, with the same key. */
    private suspend fun thePornDb(source: OnlineSource.StashBox, page: Int): OnlineVideoPage {
        val request = Request.Builder()
            .url("https://api.theporndb.net/performers/${source.performerIds.first()}/scenes?page=$page&per_page=$BOX_PAGE_SIZE")
            .header("Authorization", "Bearer ${source.apiKey}")
            .header("Accept", "application/json")
            .build()
        return parseThePornDbScenes(send(boxHttp, request, source.label), source.endpoint, page)
    }

    private suspend fun html(url: String): String = send(
        http,
        Request.Builder().url(url)
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept-Language", "en")
            // The same answer the site's age question sets, and the desktop layout this app can read.
            .header("Cookie", "platform=pc; accessAgeDisclaimerPH=1; age_verified=1")
            .build(),
        url.toHttpUrlOrNull()?.host.orEmpty(),
    )

    private suspend fun send(client: OkHttpClient, request: Request, name: String): String = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("$name: HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }
}

private const val BOX_PAGE_SIZE = 25
private const val BROWSER_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:140.0) Gecko/20100101 Firefox/140.0"

/** Runs on the stash-box, not on Stash, so it isn't checked against the Stash schema like the .graphql files. */
private const val BOX_SCENES_QUERY =
    "query PerformerScenes(\$ids: [ID!]!, \$page: Int!, \$perPage: Int!) { " +
        "queryScenes(input: { performers: { value: \$ids, modifier: INCLUDES }, page: \$page, per_page: \$perPage, sort: DATE, direction: DESC }) { " +
        "count scenes { id title date duration urls { url } images { url width height } studio { name } } } }"

internal fun isThePornDb(endpoint: String): Boolean =
    endpoint.toHttpUrlOrNull()?.host.let { it == "theporndb.net" || it?.endsWith(".theporndb.net") == true }

internal fun xHamsterPageUrl(profileUrl: String, page: Int): String {
    // Users list their videos newest first anyway; the other profiles have a "newest" view.
    val list = if ("/users/" in profileUrl) "$profileUrl/videos" else "$profileUrl/newest"
    return if (page <= 1) list else "$list/$page"
}

internal fun parseStashBoxScenes(json: String, endpoint: String, page: Int): OnlineVideoPage {
    val result = parseGraphQlData(json).optJSONObject("queryScenes") ?: return OnlineVideoPage(emptyList(), hasMore = false)
    val site = endpoint.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }.orEmpty()
    val videos = result.optJSONArray("scenes").items().mapNotNull { scene ->
        val id = scene.text("id") ?: return@mapNotNull null
        val urls = scene.optJSONArray("urls").items().mapNotNull { it.text("url") }
        val images = scene.optJSONArray("images").items()
        OnlineVideo(
            key = id,
            title = scene.text("title") ?: id,
            pageUrl = urls.firstOrNull() ?: "$site/scenes/$id",
            downloadUrl = urls.firstOrNull(::isFreeVideoUrl),
            // Landscape pictures fit the card; some scenes only have a portrait cover.
            thumbnailUrl = (images.firstOrNull { it.optInt("width") >= it.optInt("height") } ?: images.firstOrNull())?.text("url"),
            durationText = durationText(scene.optInt("duration")),
            date = scene.text("date"),
            studio = scene.optJSONObject("studio")?.text("name"),
            stashId = OnlineStashId(endpoint, id),
        )
    }
    val total = result.optInt("count")
    return OnlineVideoPage(videos, hasMore = videos.isNotEmpty() && page * BOX_PAGE_SIZE < total, totalCount = total)
}

internal fun parseThePornDbScenes(json: String, endpoint: String, page: Int): OnlineVideoPage {
    val root = JSONObject(json)
    val videos = root.optJSONArray("data").items().mapNotNull { scene ->
        val id = scene.text("id") ?: return@mapNotNull null
        val url = scene.text("url")
        OnlineVideo(
            key = id,
            title = scene.text("title") ?: id,
            pageUrl = url ?: "https://theporndb.net/scenes/${scene.text("slug") ?: id}",
            downloadUrl = url?.takeIf(::isFreeVideoUrl),
            thumbnailUrl = scene.optJSONObject("background")?.let { it.text("medium") ?: it.text("large") ?: it.text("full") } ?: scene.text("image"),
            durationText = durationText(scene.optInt("duration")),
            date = scene.text("date"),
            studio = scene.optJSONObject("site")?.text("name"),
            stashId = OnlineStashId(endpoint, id),
        )
    }
    val meta = root.optJSONObject("meta")
    val lastPage = meta?.let { it.optInt("last_page", it.optInt("last")) } ?: 0
    return OnlineVideoPage(videos, hasMore = videos.isNotEmpty() && page < lastPage, totalCount = meta?.optInt("total"))
}

private val PORNHUB_LIST = Regex("""<ul[^>]*class="([^"]*\bvideos\b[^"]*)"[^>]*>""")
private val PORNHUB_ITEM = Regex("""<li[^>]*data-video-vkey="([^"]+)"[^>]*>""")
private val PORNHUB_TITLE = Regex("""<a[^>]*href="/view_video\.php[^"]*"[^>]*\btitle="([^"]*)"""")
private val PORNHUB_THUMB = Regex("""<img[^>]*?\ssrc="(https://[^"]+)"""")
private val PORNHUB_DURATION = Regex("""<var[^>]*class="[^"]*\bduration\b[^"]*"[^>]*>\s*([\d:]+)\s*</var>""")
private val PORNHUB_NEXT = Regex("""class="page_next"[^>]*>\s*<a[^>]*href="[^"]+"""")

/** The videos on a Pornhub profile's "videos" page, without those in the site's menus. */
internal fun parsePornhubVideos(html: String): OnlineVideoPage {
    val videos = PORNHUB_LIST.findAll(html).filterNot { "dropdown" in it.groupValues[1] }.flatMap { list ->
        val end = html.indexOf("</ul>", list.range.last).let { if (it < 0) html.length else it }
        val section = html.substring(list.range.last + 1, end)
        val items = PORNHUB_ITEM.findAll(section).toList()
        items.mapIndexed { index, item ->
            val body = section.substring(item.range.last + 1, items.getOrNull(index + 1)?.range?.first ?: section.length)
            val key = item.groupValues[1]
            val url = "https://www.pornhub.com/view_video.php?viewkey=$key"
            OnlineVideo(
                key = key,
                title = PORNHUB_TITLE.find(body)?.groupValues?.get(1)?.let(::decodeHtml)?.ifBlank { null } ?: key,
                pageUrl = url,
                downloadUrl = url,
                thumbnailUrl = PORNHUB_THUMB.find(body)?.groupValues?.get(1)?.let(::decodeHtml),
                durationText = PORNHUB_DURATION.find(body)?.groupValues?.get(1),
            )
        }
    }.distinctBy { it.key }.toList()
    return OnlineVideoPage(videos, hasMore = videos.isNotEmpty() && PORNHUB_NEXT.containsMatchIn(html))
}

/** xHamster pages carry their list as JSON in `window.initials`. */
internal fun parseXHamsterVideos(html: String): OnlineVideoPage {
    val start = html.indexOf("window.initials").takeIf { it >= 0 }?.let { html.indexOf('{', it) }?.takeIf { it >= 0 }
        ?: error("xHamster: the page could not be read")
    val end = html.indexOf("</script>", start).takeIf { it >= 0 } ?: html.length
    // The parser stops at the end of the object, so the rest of the script doesn't matter.
    val data = JSONObject(html.substring(start, end))
    val list = data.optJSONObject("videoListComponent")
        ?: data.optJSONObject("trendingVideoSectionComponent")?.optJSONObject("videoListProps")
    val videos = list?.optJSONArray("videoThumbProps").items().mapNotNull { video ->
        val url = video.text("pageURL")?.takeIf(::isFreeVideoUrl) ?: return@mapNotNull null
        OnlineVideo(
            key = onlineVideoKey(url),
            title = video.text("title") ?: url,
            pageUrl = url,
            downloadUrl = url,
            thumbnailUrl = video.text("thumbURL"),
            durationText = durationText(video.optInt("duration")),
            date = video.optLong("created").takeIf { it > 0 }?.let { Instant.ofEpochSecond(it).atZone(ZoneOffset.UTC).toLocalDate().toString() },
        )
    }.distinctBy { it.key }
    val pagination = data.optJSONObject("paginationComponent")
    val current = pagination?.optInt("currentPageNumber") ?: data.optInt("page", 1)
    val last = pagination?.optInt("lastPageNumber") ?: data.optInt("maxVideoPages", 1)
    return OnlineVideoPage(videos, hasMore = videos.isNotEmpty() && current < last)
}

private fun durationText(seconds: Int): String? = when {
    seconds <= 0 -> null
    seconds >= 3600 -> "%d:%02d:%02d".format(java.util.Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    else -> "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
}

private val HTML_NUMBER = Regex("""&#(x?)([0-9a-fA-F]+);""")

/** Decodes the few entities that appear in titles and addresses. */
private fun decodeHtml(text: String): String = HTML_NUMBER.replace(text) { match ->
    val code = match.groupValues[2].toIntOrNull(if (match.groupValues[1].isEmpty()) 10 else 16)
    if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
}.replace("&quot;", "\"").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").trim()

private fun JSONArray?.items(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONObject.text(name: String): String? = if (isNull(name)) null else optString(name).trim().takeIf { it.isNotEmpty() }
