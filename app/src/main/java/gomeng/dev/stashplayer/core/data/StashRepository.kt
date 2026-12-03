package gomeng.dev.stashplayer.core.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.ItemPerformer
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashItemEditing
import gomeng.dev.stashplayer.core.network.StashSceneMarker
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.sceneMarkers
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One place for data several screens read from Stash. Results are kept briefly in memory, so opening the same
 * scene, photo or performer again (or two parts of a screen asking at once) costs one request. After a change
 * (Identify, edit, delete) the matching entry is dropped with the `invalidate…` functions.
 */
@Singleton
class StashRepository @Inject constructor() {
    private val clients = mutableMapOf<StashServerProfile, StashGraphQlClient>()
    private val itemPerformers = TtlCache<Triple<String, EditableKind, String>, List<ItemPerformer>>(ttlMs = 60_000)
    private val markers = TtlCache<Pair<String, String>, List<StashSceneMarker>>(ttlMs = 5 * 60_000)

    /** The GraphQL client of a server, one per server profile. */
    @Synchronized
    fun client(profile: StashServerProfile): StashGraphQlClient = clients.getOrPut(profile) { StashGraphQlClient(profile) }

    suspend fun performersOf(profile: StashServerProfile, kind: EditableKind, id: String): List<ItemPerformer> =
        itemPerformers.get(Triple(profile.baseUrl, kind, id)) { StashItemEditing(client(profile)).performers(kind, id) }

    suspend fun sceneMarkers(profile: StashServerProfile, sceneId: String): List<StashSceneMarker> =
        markers.get(profile.baseUrl to sceneId) { client(profile).sceneMarkers(sceneId) }

    /** Performers of an item changed (Identify, edit): the next read goes to the server. */
    suspend fun invalidatePerformers(profile: StashServerProfile, kind: EditableKind, id: String) {
        itemPerformers.invalidate(Triple(profile.baseUrl, kind, id))
    }

    suspend fun invalidateScene(profile: StashServerProfile, sceneId: String) {
        markers.invalidate(profile.baseUrl to sceneId)
        itemPerformers.invalidate(Triple(profile.baseUrl, EditableKind.Scene, sceneId))
    }
}

/** Lets composables that aren't Hilt ViewModels yet reach the singletons (bridge while screens move to ViewModels). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface StashRepositoryEntryPoint {
    fun repository(): StashRepository
}

fun Context.stashRepository(): StashRepository =
    EntryPointAccessors.fromApplication(applicationContext, StashRepositoryEntryPoint::class.java).repository()

@Composable
fun rememberStashRepository(): StashRepository {
    val context = LocalContext.current
    return remember(context) { context.stashRepository() }
}
