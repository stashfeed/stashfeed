package gomeng.dev.stashplayer.core.network

import org.json.JSONArray
import org.json.JSONObject

/** A marker (chapter) of a scene: where it starts, what it's called and its screenshot. */
data class StashSceneMarker(
    val id: String,
    val title: String,
    val seconds: Double,
    val endSeconds: Double?,
    val screenshotUrl: String?,
) {
    val positionMs: Long get() = (seconds * 1000).toLong()
}

suspend fun StashGraphQlClient.sceneMarkers(sceneId: String): List<StashSceneMarker> {
    val gql = """
        query SceneMarkers(${'$'}id: ID!) {
          findScene(id: ${'$'}id) { scene_markers { id title seconds end_seconds screenshot primary_tag { name } } }
        }
    """
    return parseSceneMarkers(graphQlData(executeRaw(gql, mapOf("id" to sceneId))).optJSONObject("findScene")?.optJSONArray("scene_markers"))
}

/** Sorted by time; an empty title falls back to the primary tag (as in Stash's web UI). */
internal fun parseSceneMarkers(array: JSONArray?): List<StashSceneMarker> {
    if (array == null) return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val m = array.optJSONObject(i) ?: return@mapNotNull null
        val id = m.optNullableString("id") ?: return@mapNotNull null
        val title = m.optNullableString("title")?.takeIf { it.isNotBlank() }
            ?: m.optJSONObject("primary_tag")?.optNullableString("name")
            ?: ""
        StashSceneMarker(
            id = id,
            title = title,
            seconds = m.optDouble("seconds", 0.0),
            endSeconds = if (m.isNull("end_seconds")) null else m.optDouble("end_seconds"),
            screenshotUrl = m.optNullableString("screenshot"),
        )
    }.sortedBy { it.seconds }
}

/** The marker playing at [positionMs]: the last one that started at or before it. */
fun List<StashSceneMarker>.currentAt(positionMs: Long): StashSceneMarker? = lastOrNull { it.positionMs <= positionMs }

