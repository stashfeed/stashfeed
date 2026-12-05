package gomeng.dev.stashplayer.core.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/*
 * The local performer review (stash-sense/local-faces, review_app.py): a small service next to Stash
 * that collects face suggestions for images and scenes and lets you approve or reject them.
 * Default address: the Stash host on port 6961. The key is sent as "X-Review-Token".
 */

const val PERFORMER_REVIEW_DEFAULT_PORT = 6961

data class ReviewStashBox(val domain: String?, val imageUrl: String?)

data class ReviewGroup(
    val key: String,
    val name: String,
    val performerId: String?,
    val stashBox: ReviewStashBox?,
    val count: Int,
    val best: Int,
    val average: Int,
    val conflicts: Int,
    val scenes: Int,
    /** A face crop of one suggestion; the picture when the person has no Stash or StashDB image. */
    val crop: String? = null,
    /** Points taken off because this performer is often rejected; never assigned automatically while > 0. */
    val penalty: Int = 0,
) {
    /** Not in Stash yet: approving creates the performer from StashDB/ThePornDB first. */
    val isNew: Boolean get() = performerId == null
}

/** A profile page to check the suggestion against: Stash, StashDB, ThePornDB, Babepedia, … */
data class ReviewLink(val label: String, val url: String)

/** The suggestions of one performer and the pages to check them against. */
data class ReviewGroupDetail(val items: List<ReviewItem>, val links: List<ReviewLink>)

/** Friendly name of a stash-box domain. */
fun reviewBoxName(domain: String?): String = when (domain) {
    null, "" -> "StashDB"
    "stashdb.org" -> "StashDB"
    "theporndb.net" -> "ThePornDB"
    "pmvstash.org" -> "PMVStash"
    "fansdb.cc" -> "FansDB"
    else -> domain
}

data class ReviewFolderHint(val same: Int, val total: Int)

data class ReviewItem(
    val id: Long,
    val kind: String,
    val itemId: String,
    val name: String,
    val percent: Int,
    val source: String,
    val conflict: Boolean,
    val second: String?,
    val extraPerson: Boolean,
    val crop: String?,
    val folder: ReviewFolderHint?,
) {
    val isScene: Boolean get() = kind == "scene"
}

data class ReviewCounts(val pending: Int, val approved: Int, val rejected: Int, val auto: Int, val scanned: Int)

/** Open suggestions the queue hides right now: below the minimum %, or new people with too few hits. */
data class ReviewWaiting(val belowMin: Int, val newPeople: Int, val newPeopleItems: Int)

data class ReviewSummary(
    val counts: ReviewCounts,
    val groups: List<ReviewGroup>,
    val waiting: ReviewWaiting = ReviewWaiting(0, 0, 0),
    val newPersonMinItems: Int = 1,
    /** Lower-case names on the watch list: often confused, never assigned automatically. */
    val alwaysReview: Set<String> = emptySet(),
    val autoAssignPercent: Int?,
    val reviewMinPercent: Int,
    val stashUrl: String,
)

data class ReviewDecision(
    val id: Long,
    val kind: String,
    val itemId: String,
    val name: String,
    val percent: Int,
    val status: String,
    val crop: String?,
)

data class ReviewBucket(val from: Int, val to: Int, val approved: Int, val rejected: Int, val rate: Double?)

data class ReviewCalibration(
    val buckets: List<ReviewBucket>,
    val senseOnly: List<ReviewBucket>,
    val suggestedAutoPercent: Int?,
    val autoAssignPercent: Int?,
    /** Suggestions below this are hidden from the review (kept, they come back when it is lowered). */
    val reviewMinPercent: Int? = null,
    val targetRate: Double,
    val minDecisions: Int,
)

/** A Stash performer found by name or alias, to give wrongly suggested faces to. */
data class ReviewPerformerHit(
    val id: String,
    val name: String,
    val disambiguation: String?,
    val sceneCount: Int,
    val imageCount: Int,
)

/** Faces given to another performer: undo needs both id lists. */
data class ReviewReassignResult(
    val reassigned: Int,
    val name: String,
    val approvedIds: List<Long>,
    val rejectedIds: List<Long>,
)

/** A performer who is often suggested wrongly ("magnet"): some of her stored faces look like many others. */
data class ReviewMagnet(
    val performerId: String,
    val name: String,
    val rejected: Int,
    val approved: Int,
    val faces: Int,
    val suspects: Int,
    /** Stored faces that don't look like her other ones. */
    val deviating: Int = 0,
    val removed: Int = 0,
) {
    val wrongPercent: Int get() = Math.round(100f * rejected / maxOf(1, rejected + approved))
}

/** One stored face of a magnet, with how often it was closest to a rejected (bad) or approved (good) suggestion. */
data class ReviewIndexFace(
    val faceId: Long,
    val source: String,
    val kind: String,
    val itemId: String,
    val bad: Int,
    val good: Int,
    val suspect: Boolean,
    val like: String?,
    /** Doesn't match her other stored faces: often not her. */
    val deviates: Boolean = false,
    /** The face crop from the review, when the face was learned there. */
    val crop: String? = null,
)

/** A face taken out of the index; [notHer] = she was also taken off that image/video in Stash. */
data class ReviewRemovedFace(val faceId: Long, val source: String, val kind: String, val itemId: String, val crop: String?, val notHer: Boolean)

data class ReviewMagnetDetail(
    val faces: List<ReviewIndexFace>,
    val rejectedCrops: List<String>,
    val removed: List<ReviewRemovedFace> = emptyList(),
)

data class ReviewRemoveResult(val removed: Int, val unassigned: Int)

data class ReviewDecideResult(val approved: Int, val rejected: Int)
data class ReviewCreatedPerformer(val name: String, val created: Boolean)
data class ReviewNeverResult(val name: String, val dropped: Int)

/** The service answered 401: no key, or a wrong one. */
class ReviewAuthException : Exception("The review service needs its access key")

class ReviewHttpException(message: String) : Exception(message)

/** Where the review service lives and its key; kept next to the other app settings on this device. */
class PerformerReviewSettings(private val context: Context) {
    val url: Flow<String?> = context.reviewDataStore.data.map { it[UrlKey]?.takeIf(String::isNotBlank) }
    val token: Flow<String> = context.reviewDataStore.data.map { it[TokenKey].orEmpty() }

    suspend fun save(url: String, token: String) {
        context.reviewDataStore.edit {
            it[UrlKey] = url.trim().trimEnd('/')
            it[TokenKey] = token.trim()
        }
    }

    private companion object {
        val UrlKey = stringPreferencesKey("review_url")
        val TokenKey = stringPreferencesKey("review_token")
    }
}

private val Context.reviewDataStore by preferencesDataStore(name = "performer_review")

/** The review service on the Stash host: same scheme and host, port 6961. */
fun defaultPerformerReviewUrl(stashBaseUrl: String): String? = runCatching {
    val uri = URI(stashBaseUrl.trim())
    val host = uri.host ?: return null
    "${uri.scheme ?: "http"}://$host:$PERFORMER_REVIEW_DEFAULT_PORT"
}.getOrNull()

class PerformerReviewClient(baseUrl: String, private val token: String) {
    val baseUrl: String = baseUrl.trim().trimEnd('/')

    /** Picture of a suggestion: the face crop if there is one, otherwise the image/scene thumbnail. */
    fun pictureUrl(item: ReviewItem): String = pictureUrl(item.crop, item.kind, item.itemId)
    fun pictureUrl(decision: ReviewDecision): String = pictureUrl(decision.crop, decision.kind, decision.itemId)
    fun avatarUrl(group: ReviewGroup): String? =
        group.performerId?.let { "$baseUrl/api/thumb/performer/$it" }
            ?: group.stashBox?.imageUrl
            ?: group.crop?.let { "$baseUrl/api/crop/$it" }
    val imageHeaders: Map<String, String> = if (token.isBlank()) emptyMap() else mapOf(TOKEN_HEADER to token)

    private fun pictureUrl(crop: String?, kind: String, itemId: String): String =
        if (!crop.isNullOrBlank()) "$baseUrl/api/crop/$crop" else "$baseUrl/api/thumb/$kind/$itemId"

    suspend fun summary(): ReviewSummary = parseReviewSummary(get("/api/summary"))

    suspend fun group(key: String): ReviewGroupDetail {
        val url = "$baseUrl/api/group".toHttpUrlOrNull()?.newBuilder()?.addQueryParameter("key", key)?.build()
            ?: throw ReviewHttpException("Bad address: $baseUrl")
        return parseReviewGroupDetail(send(Request.Builder().url(url)))
    }

    suspend fun decide(approve: List<Long>, reject: List<Long>): ReviewDecideResult {
        val json = post("/api/decide", JSONObject().put("approve", JSONArray(approve)).put("reject", JSONArray(reject)))
        return ReviewDecideResult(json.optInt("approved"), json.optInt("rejected"))
    }

    suspend fun createPerformer(key: String): ReviewCreatedPerformer {
        val json = post("/api/create-performer", JSONObject().put("key", key))
        return ReviewCreatedPerformer(json.optString("name"), json.optBoolean("created"))
    }

    /** Stash performers by name or alias (at least 2 letters; men and placeholders are left out by the service). */
    suspend fun searchPerformers(query: String): List<ReviewPerformerHit> {
        val url = "$baseUrl/api/performers".toHttpUrlOrNull()?.newBuilder()?.addQueryParameter("q", query.trim())?.build()
            ?: throw ReviewHttpException("Bad address: $baseUrl")
        return parseReviewPerformerHits(send(Request.Builder().url(url)).optJSONArray("performers"))
    }

    /** The faces belong to someone else: rejected here, assigned to [performerId] in Stash. */
    suspend fun reassign(ids: List<Long>, performerId: String): ReviewReassignResult =
        parseReviewReassign(post("/api/reassign", JSONObject().put("ids", JSONArray(ids)).put("performer_id", performerId)))

    suspend fun magnets(): List<ReviewMagnet> = parseReviewMagnets(get("/api/magnets").optJSONArray("performers"))

    suspend fun magnet(performerId: String): ReviewMagnetDetail =
        parseReviewMagnetDetail(get("/api/magnets/" + java.net.URLEncoder.encode(performerId, "UTF-8")))

    /**
     * Takes stored faces out of the local index; with [notHer] she is also taken off those images/videos in Stash.
     * [restoreFaces] undoes both.
     */
    suspend fun removeFaces(faceIds: List<Long>, notHer: Boolean = false): ReviewRemoveResult =
        post("/api/index/remove", JSONObject().put("face_ids", JSONArray(faceIds)).put("not_her", notHer)).let {
            ReviewRemoveResult(it.optInt("removed"), it.optInt("unassigned"))
        }

    suspend fun restoreFaces(faceIds: List<Long>): Int =
        post("/api/index/restore", JSONObject().put("face_ids", JSONArray(faceIds))).optInt("restored")

    /** Picture of a stored face: a Stash item, or a file from the enroll folder. */
    fun facePictureUrl(face: ReviewIndexFace): String = facePictureUrl(face.crop, face.kind, face.itemId)
    fun facePictureUrl(face: ReviewRemovedFace): String = facePictureUrl(face.crop, face.kind, face.itemId)

    private fun facePictureUrl(crop: String?, kind: String, itemId: String): String = when {
        !crop.isNullOrBlank() -> "$baseUrl/api/crop/$crop"
        kind == "folder" -> "$baseUrl/api/enroll/" + itemId.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        else -> "$baseUrl/api/thumb/$kind/$itemId"
    }

    fun cropUrl(name: String): String = "$baseUrl/api/crop/$name"

    suspend fun undo(ids: List<Long>) {
        post("/api/undo", JSONObject().put("ids", JSONArray(ids)))
    }

    suspend fun recent(): List<ReviewDecision> = parseReviewDecisions(get("/api/recent").optJSONArray("items"))

    suspend fun calibration(): ReviewCalibration = parseReviewCalibration(get("/api/calibration"))

    /** Blocks the person for good: never suggested, never created; her open suggestions are dropped. */
    suspend fun neverSuggest(key: String): ReviewNeverResult =
        post("/api/never", JSONObject().put("key", key)).let { ReviewNeverResult(it.optString("name"), it.optInt("dropped")) }

    /** Show suggestions in the review from [percent] (the service accepts 60–80). */
    suspend fun setReviewMin(percent: Int) {
        post("/api/config", JSONObject().put("review_min_pct", percent))
    }

    /** null goes back to the learning phase (nothing is assigned automatically). */
    suspend fun setAutoAssign(percent: Int?) {
        post("/api/config", JSONObject().put("auto_assign_pct", percent ?: JSONObject.NULL))
    }

    private suspend fun get(path: String): JSONObject = send(Request.Builder().url(baseUrl + path))

    private suspend fun post(path: String, body: JSONObject): JSONObject =
        send(Request.Builder().url(baseUrl + path).post(body.toString().toRequestBody(JSON)))

    private suspend fun send(builder: Request.Builder): JSONObject = withContext(Dispatchers.IO) {
        if (token.isNotBlank()) builder.header(TOKEN_HEADER, token)
        http.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.code == 401) throw ReviewAuthException()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(text).let { it.optString("detail").ifBlank { it.optString("error") } } }.getOrNull()
                throw ReviewHttpException(detail?.ifBlank { null } ?: "HTTP ${response.code}")
            }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }

    companion object {
        const val TOKEN_HEADER = "X-Review-Token"
        private val JSON = "application/json".toMediaType()

        // Approving many suggestions writes to Stash one by one; give it time.
        private val http = StashHttp.shared.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }
}

private fun JSONObject.optStringOrNull(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

private fun JSONObject.optIntOrNull(name: String): Int? =
    if (!has(name) || isNull(name)) null else optDouble(name).takeUnless { it.isNaN() }?.toInt()

internal fun parseReviewSummary(json: JSONObject): ReviewSummary {
    val counts = json.optJSONObject("counts") ?: JSONObject()
    val groups = json.optJSONArray("groups") ?: JSONArray()
    return ReviewSummary(
        counts = ReviewCounts(
            pending = counts.optInt("pending"),
            approved = counts.optInt("approved"),
            rejected = counts.optInt("rejected"),
            auto = counts.optInt("auto"),
            scanned = counts.optInt("scanned"),
        ),
        groups = (0 until groups.length()).mapNotNull { i ->
            val g = groups.optJSONObject(i) ?: return@mapNotNull null
            val box = g.optJSONObject("stashbox")
            ReviewGroup(
                key = g.optString("cand_key"),
                name = g.optString("name"),
                performerId = g.optStringOrNull("performer_id"),
                stashBox = box?.let { ReviewStashBox(it.optStringOrNull("domain"), it.optStringOrNull("image_url")) },
                count = g.optInt("n"),
                best = g.optInt("best"),
                average = g.optInt("avg"),
                conflicts = g.optInt("conflicts"),
                scenes = g.optInt("scenes"),
                crop = g.optStringOrNull("crop"),
                penalty = g.optInt("penalty"),
            )
        },
        waiting = json.optJSONObject("waiting").let { w ->
            ReviewWaiting(w?.optInt("below_min") ?: 0, w?.optInt("new_people") ?: 0, w?.optInt("new_people_items") ?: 0)
        },
        newPersonMinItems = json.optInt("new_person_min_items", 1),
        alwaysReview = json.optJSONArray("always_review").let { a ->
            if (a == null) emptySet() else (0 until a.length()).mapNotNull { a.optString(it).lowercase().takeIf(String::isNotBlank) }.toSet()
        },
        autoAssignPercent = json.optIntOrNull("auto_assign_pct"),
        reviewMinPercent = json.optIntOrNull("review_min_pct") ?: 0,
        stashUrl = json.optString("stash_url").trimEnd('/'),
    )
}

private fun JSONArray?.longs(): List<Long> =
    if (this == null) emptyList() else (0 until length()).map { optLong(it) }

internal fun parseReviewPerformerHits(array: JSONArray?): List<ReviewPerformerHit> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val p = array.optJSONObject(i) ?: return@mapNotNull null
        val id = p.optStringOrNull("id") ?: return@mapNotNull null
        ReviewPerformerHit(
            id = id,
            name = p.optString("name"),
            disambiguation = p.optStringOrNull("disambiguation"),
            sceneCount = p.optInt("scene_count"),
            imageCount = p.optInt("image_count"),
        )
    }
}

internal fun parseReviewReassign(json: JSONObject): ReviewReassignResult = ReviewReassignResult(
    reassigned = json.optInt("reassigned"),
    name = json.optString("name"),
    approvedIds = json.optJSONArray("approved_ids").longs(),
    rejectedIds = json.optJSONArray("rejected_ids").longs(),
)

internal fun parseReviewMagnets(array: JSONArray?): List<ReviewMagnet> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val m = array.optJSONObject(i) ?: return@mapNotNull null
        ReviewMagnet(
            performerId = m.optStringOrNull("performer_id") ?: return@mapNotNull null,
            name = m.optString("name"),
            rejected = m.optInt("rejected"),
            approved = m.optInt("approved"),
            faces = m.optInt("faces"),
            suspects = m.optInt("suspects"),
            deviating = m.optInt("deviating"),
            removed = m.optInt("removed"),
        )
    }
}

internal fun parseReviewMagnetDetail(json: JSONObject): ReviewMagnetDetail {
    val faces = json.optJSONArray("faces") ?: JSONArray()
    val crops = json.optJSONArray("rejected_crops") ?: JSONArray()
    return ReviewMagnetDetail(
        faces = (0 until faces.length()).mapNotNull { i ->
            val f = faces.optJSONObject(i) ?: return@mapNotNull null
            ReviewIndexFace(
                faceId = f.optLong("face_id"),
                source = f.optString("source"),
                kind = f.optString("kind"),
                itemId = f.optString("item_id"),
                bad = f.optInt("bad"),
                good = f.optInt("good"),
                suspect = f.optBoolean("suspect"),
                like = f.optStringOrNull("like"),
                deviates = f.optBoolean("deviates"),
                crop = f.optStringOrNull("crop"),
            )
        },
        rejectedCrops = (0 until crops.length()).mapNotNull { crops.optString(it).takeIf(String::isNotBlank) },
        removed = json.optJSONArray("removed").let { a ->
            if (a == null) emptyList() else (0 until a.length()).mapNotNull { i ->
                val r = a.optJSONObject(i) ?: return@mapNotNull null
                ReviewRemovedFace(
                    faceId = r.optLong("face_id"),
                    source = r.optString("source"),
                    kind = r.optString("kind"),
                    itemId = r.optString("item_id"),
                    crop = r.optStringOrNull("crop"),
                    notHer = r.optBoolean("not_her"),
                )
            }
        },
    )
}

internal fun parseReviewGroupDetail(json: JSONObject): ReviewGroupDetail {
    val links = json.optJSONArray("links") ?: JSONArray()
    return ReviewGroupDetail(
        items = parseReviewItems(json.optJSONArray("items")),
        links = (0 until links.length()).mapNotNull { i ->
            val l = links.optJSONObject(i) ?: return@mapNotNull null
            val url = l.optStringOrNull("url") ?: return@mapNotNull null
            ReviewLink(label = l.optStringOrNull("label") ?: url, url = url)
        },
    )
}

internal fun parseReviewItems(items: JSONArray?): List<ReviewItem> {
    if (items == null) return emptyList()
    return (0 until items.length()).mapNotNull { i ->
        val it = items.optJSONObject(i) ?: return@mapNotNull null
        val folder = it.optJSONObject("folder")
        ReviewItem(
            id = it.optLong("id"),
            kind = it.optString("kind"),
            itemId = it.optString("item_id"),
            name = it.optString("name"),
            percent = it.optInt("pct"),
            source = it.optString("source"),
            conflict = it.optInt("conflict") != 0,
            second = it.optStringOrNull("second"),
            extraPerson = it.optString("mode") == "extra",
            crop = it.optStringOrNull("crop"),
            folder = folder?.let { f -> ReviewFolderHint(f.optInt("same"), f.optInt("total")) },
        )
    }
}

internal fun parseReviewDecisions(items: JSONArray?): List<ReviewDecision> {
    if (items == null) return emptyList()
    return (0 until items.length()).mapNotNull { i ->
        val it = items.optJSONObject(i) ?: return@mapNotNull null
        ReviewDecision(
            id = it.optLong("id"),
            kind = it.optString("kind"),
            itemId = it.optString("item_id"),
            name = it.optString("name"),
            percent = Math.round(it.optDouble("pct", 0.0)).toInt(),
            status = it.optString("status"),
            crop = it.optStringOrNull("crop"),
        )
    }
}

private fun parseBuckets(array: JSONArray?): List<ReviewBucket> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val b = array.optJSONObject(i) ?: return@mapNotNull null
        ReviewBucket(
            from = b.optInt("from"),
            to = b.optInt("to"),
            approved = b.optInt("approved"),
            rejected = b.optInt("rejected"),
            rate = if (b.isNull("rate")) null else b.optDouble("rate"),
        )
    }
}

internal fun parseReviewCalibration(json: JSONObject): ReviewCalibration = ReviewCalibration(
    buckets = parseBuckets(json.optJSONArray("buckets")),
    senseOnly = parseBuckets(json.optJSONObject("sense_only")?.optJSONArray("buckets")),
    suggestedAutoPercent = json.optIntOrNull("suggested_auto_pct"),
    autoAssignPercent = json.optIntOrNull("auto_assign_pct"),
    reviewMinPercent = json.optIntOrNull("review_min_pct"),
    targetRate = json.optDouble("target_rate", 0.98),
    minDecisions = json.optInt("min_decisions", 20),
)
