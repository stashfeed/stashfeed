package gomeng.dev.stashplayer.core.network
import gomeng.dev.stashplayer.graphql.SceneDeleteOMutation

/** Removes the newest O event; Stash returns the remaining count. */
internal val SCENE_DELETE_O_MUTATION = SceneDeleteOMutation.OPERATION_DOCUMENT

internal fun parseSceneDeleteOResponse(json: String): Int =
    parseGraphQlData(json).optJSONObject("sceneDeleteO")?.optInt("count", 0) ?: 0
