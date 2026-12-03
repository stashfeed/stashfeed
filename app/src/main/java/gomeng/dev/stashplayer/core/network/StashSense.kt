package gomeng.dev.stashplayer.core.network

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stash Sense (github.com/carrotwaxr/stash-sense) finds performers by their faces. Its Stash plugin passes requests
 * to the Stash Sense container, so Stashfeed asks through Stash like the web UI does. The plugin ID, operation modes
 * and result fields are the plugin's interface.
 */
object StashSensePlugin {
    const val PLUGIN_ID = "stash-sense"

    /** The container works on one request at a time well; a second one in parallel can run it out of memory. */
    internal val oneAtATime = Mutex()

    /** Stash waits for the result before it answers; galleries may take up to the plugin's own 5 minutes. */
    private const val IDENTIFY_TIMEOUT_MINUTES = 6L

    internal val identifyHttp: OkHttpClient = StashHttp.shared.newBuilder()
        .readTimeout(IDENTIFY_TIMEOUT_MINUTES, TimeUnit.MINUTES)
        .callTimeout(IDENTIFY_TIMEOUT_MINUTES, TimeUnit.MINUTES)
        .build()
}

/** One performer Stash Sense thinks a face belongs to. [confidence] runs from 0 to 1. */
data class SenseMatch(
    val stashId: String,
    val name: String,
    val confidence: Float,
    val country: String?,
    val imageUrl: String?,
    /** The stash-box's domain, e.g. "stashdb.org". */
    val endpoint: String?,
    val alreadyTagged: Boolean,
    /** The matching performer in the library, if there is one (looked up by its stash-box ID). */
    val localPerformerId: String? = null,
) {
    /** The performer's page on the stash-box, as the web UI links it. */
    val pageUrl: String? get() = endpoint?.let { "https://$it/performers/$stashId" }
}

/** A person (scene) or a face (image) with Stash Sense's best match and the other candidates. */
data class SensePerson(
    val label: String,
    /** Scenes: frames the person appears in; galleries: images. */
    val appearances: Int,
    val of: Int,
    val matches: List<SenseMatch>,
    /** Images: where the face is, in the image's pixels. */
    val box: SenseBox? = null,
    /** Galleries: the images this performer was found in. */
    val imageIds: List<String> = emptyList(),
)

data class SenseBox(val x: Int, val y: Int, val width: Int, val height: Int)

data class SenseResult(val people: List<SensePerson>, val analyzed: Int, val errors: List<String>)

/** An image's size in pixels, to place Stash Sense's face boxes on it. */
data class SenseImageSize(val width: Int, val height: Int)

/** Whether Stash Sense is installed on the current server; null until checked. Shared so every screen agrees. */
object StashSenseAvailability {
    private val _installed = MutableStateFlow<Boolean?>(null)
    val installed: StateFlow<Boolean?> = _installed

    suspend fun refresh(profile: StashServerProfile?) {
        _installed.value = profile?.takeIf { it.isConfigured() }?.let { runCatching { StashSenseClient(it).isInstalled() }.getOrDefault(false) } ?: false
    }
}

data class StashSenseSettings(val sidecarUrl: String?, val minConfidence: Float, val maxResults: Int)

class StashSenseClient(private val profile: StashServerProfile) {
    private val fast = StashGraphQlClient(profile)
    private val admin = StashServerAdminClient(fast)
    private val slowAdmin = StashServerAdminClient(StashGraphQlClient(profile, StashSensePlugin.identifyHttp))

    suspend fun isInstalled(): Boolean = admin.plugins().any { it.id == StashSensePlugin.PLUGIN_ID && it.enabled }

    suspend fun settings(): StashSenseSettings {
        val settings = admin.pluginSettings(StashSensePlugin.PLUGIN_ID)
        return StashSenseSettings(
            sidecarUrl = settings.optNullableString("sidecarUrl"),
            // The plugin stores 0–100 as text; the web UI's default is 50.
            minConfidence = (settings.optNullableString("minConfidence")?.toFloatOrNull() ?: 50f).coerceIn(0f, 100f) / 100f,
            maxResults = settings.optNullableString("maxResults")?.toIntOrNull()?.coerceIn(1, 20) ?: 5,
        )
    }

    suspend fun identify(kind: EditableKind, id: String, alreadyOnItem: List<String> = emptyList()): SenseResult {
        val settings = settings()
        val sidecar = settings.sidecarUrl ?: error("Stash Sense has no container address. Set it in Stash under Settings → Plugins → Stash Sense.")
        val args = buildMap<String, Any?> {
            put("sidecar_url", sidecar)
            when (kind) {
                EditableKind.Scene -> {
                    put("mode", "identify_scene")
                    put("scene_id", id)
                    put("top_k", settings.maxResults)
                    if (alreadyOnItem.isNotEmpty()) put("scene_performer_stashdb_ids", alreadyOnItem)
                }
                EditableKind.Image -> {
                    put("mode", "identify_image")
                    put("image_id", id)
                }
                EditableKind.Gallery -> {
                    put("mode", "identify_gallery")
                    put("gallery_id", id)
                }
            }
        }
        val output = StashSensePlugin.oneAtATime.withLock {
            slowAdmin.runPluginOperation(StashSensePlugin.PLUGIN_ID, args) ?: error("Stash Sense returned nothing")
        }
        output.optNullableString("error")?.let { error(it) }
        val parsed = parseSenseResult(kind, output, settings.minConfidence, settings.maxResults)
        return parsed.copy(people = parsed.people.map { person -> person.copy(matches = person.matches.map { it.withLocalPerformer() }) })
    }

    suspend fun imageSize(imageId: String): SenseImageSize? = runCatching {
        val file = graphQlData(fast.executeRaw(IMAGE_SIZE_QUERY, mapOf("id" to imageId))).optJSONObject("findImage")
            ?.optJSONArray("visual_files")?.optJSONObject(0)
        file?.let { SenseImageSize(it.optInt("width"), it.optInt("height")).takeIf { size -> size.width > 0 && size.height > 0 } }
    }.getOrNull()

    /** The stash-box's GraphQL endpoint for a domain from a result, as Stash stores stash IDs with it. */
    suspend fun stashBoxEndpoint(domain: String?): String? {
        domain ?: return null
        val boxes = graphQlData(fast.executeRaw(STASH_BOXES_QUERY)).optJSONObject("configuration")
            ?.optJSONObject("general")?.optJSONArray("stashBoxes") ?: JSONArray()
        return (0 until boxes.length()).mapNotNull { boxes.optJSONObject(it)?.optNullableString("endpoint") }
            .firstOrNull { it.contains(domain, ignoreCase = true) } ?: "https://$domain/graphql"
    }

    private val localCache = mutableMapOf<String, String?>()

    private suspend fun SenseMatch.withLocalPerformer(): SenseMatch {
        val key = "$endpoint/$stashId"
        val local = localCache.getOrPut(key) {
            val box = stashBoxEndpoint(endpoint) ?: return@getOrPut null
            runCatching {
                graphQlData(fast.executeRaw(FIND_BY_STASH_ID, mapOf("endpoint" to box, "stashId" to stashId)))
                    .optJSONObject("findPerformers")?.optJSONArray("performers")?.optJSONObject(0)?.optNullableString("id")
            }.getOrNull()
        }
        return copy(localPerformerId = local)
    }

    private companion object {
        val IMAGE_SIZE_QUERY = """
            query SenseImageSize(${'$'}id: ID!) {
              findImage(id: ${'$'}id) { visual_files { ... on ImageFile { width height } ... on VideoFile { width height } } }
            }
        """
        val STASH_BOXES_QUERY = """
            query SenseStashBoxes { configuration { general { stashBoxes { endpoint name } } } }
        """
        val FIND_BY_STASH_ID = """
            query SenseLocalPerformer(${'$'}endpoint: String!, ${'$'}stashId: String!) {
              findPerformers(performer_filter: { stash_id_endpoint: { endpoint: ${'$'}endpoint, stash_id: ${'$'}stashId, modifier: EQUALS } }, filter: { per_page: 1 }) {
                performers { id }
              }
            }
        """
    }
}

internal fun parseSenseMatch(json: JSONObject): SenseMatch? {
    val stashId = json.optNullableString("stashdb_id") ?: json.optNullableString("performer_id") ?: return null
    val name = json.optNullableString("name") ?: return null
    return SenseMatch(
        stashId = stashId,
        name = name,
        confidence = json.optDouble("confidence", 0.0).toFloat().coerceIn(0f, 1f),
        country = json.optNullableString("country"),
        imageUrl = json.optNullableString("image_url"),
        endpoint = json.optNullableString("endpoint"),
        alreadyTagged = json.optBoolean("already_tagged"),
    )
}

/**
 * Turns Stash Sense's scene, image or gallery answer into people with their candidates, best first. Candidates below
 * the plugin's minimum confidence are dropped, except each person's best match (shown as "no confident match").
 */
internal fun parseSenseResult(kind: EditableKind, json: JSONObject, minConfidence: Float, maxResults: Int): SenseResult {
    fun matches(array: JSONArray?): List<SenseMatch> {
        val all = (0 until (array?.length() ?: 0)).mapNotNull { array?.optJSONObject(it)?.let(::parseSenseMatch) }
            .sortedByDescending { it.confidence }
        return (all.take(1) + all.drop(1).filter { it.confidence >= minConfidence }).take(maxResults)
    }
    fun strings(array: JSONArray?): List<String> =
        (0 until (array?.length() ?: 0)).mapNotNull { array?.optString(it)?.takeIf(String::isNotBlank) }
    val errors = strings(json.optJSONArray("errors"))
    return when (kind) {
        EditableKind.Scene -> {
            val frames = json.optInt("frames_analyzed")
            val persons = json.optJSONArray("persons") ?: JSONArray()
            SenseResult(
                people = (0 until persons.length()).mapNotNull { persons.optJSONObject(it) }.mapIndexed { index, person ->
                    val all = person.optJSONArray("all_matches")?.takeIf { it.length() > 0 }
                        ?: JSONArray().also { array -> person.optJSONObject("best_match")?.let(array::put) }
                    SensePerson(label = "${index + 1}", appearances = person.optInt("frame_count"), of = frames, matches = matches(all))
                }.sortedByDescending { it.appearances },
                analyzed = frames,
                errors = errors,
            )
        }
        EditableKind.Image -> {
            val faces = json.optJSONArray("faces") ?: JSONArray()
            SenseResult(
                people = (0 until faces.length()).mapNotNull { faces.optJSONObject(it) }.mapIndexed { index, face ->
                    val box = face.optJSONObject("box")
                    SensePerson(
                        label = "${index + 1}",
                        appearances = 1,
                        of = 1,
                        matches = matches(face.optJSONArray("matches")),
                        box = box?.let { SenseBox(it.optInt("x"), it.optInt("y"), it.optInt("width"), it.optInt("height")) },
                    )
                },
                analyzed = 1,
                errors = errors,
            )
        }
        EditableKind.Gallery -> {
            val total = json.optInt("images_processed", json.optInt("total_images"))
            val performers = json.optJSONArray("performers") ?: JSONArray()
            SenseResult(
                people = (0 until performers.length()).mapNotNull { performers.optJSONObject(it) }.mapNotNull { performer ->
                    val match = parseSenseMatch(performer) ?: return@mapNotNull null
                    SensePerson(
                        label = match.name,
                        appearances = performer.optInt("image_count"),
                        of = total,
                        matches = listOf(match),
                        imageIds = strings(performer.optJSONArray("image_ids")),
                    )
                }.sortedByDescending { it.appearances },
                analyzed = total,
                errors = errors,
            )
        }
    }
}
