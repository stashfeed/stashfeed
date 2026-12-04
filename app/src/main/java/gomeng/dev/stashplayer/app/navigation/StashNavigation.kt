package gomeng.dev.stashplayer.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.feature.settings.SettingsDestinations
import gomeng.dev.stashplayer.feature.settings.SettingsSection
import kotlinx.serialization.Serializable

/**
 * Every screen of the app as a typed Navigation 3 key. [route] is the screen's old route string; the chrome
 * policies (bars, orientation, UI scale) in StashNavigationChrome.kt still decide by it.
 *
 * Screens that can be opened several times in one stack (a performer from a performer) carry a [uid], so each
 * copy keeps its own state and the back stack never holds two equal keys.
 */
@Serializable
sealed interface StashDestination : NavKey {
    val route: String

    @Serializable data object Setup : StashDestination { override val route: String get() = SetupRoute }
    @Serializable data object SetupReset : StashDestination { override val route: String get() = SetupResetRoute }
    @Serializable data object Home : StashDestination { override val route: String get() = "home" }
    @Serializable data object ForYou : StashDestination { override val route: String get() = "shorts" }
    @Serializable data object Explore : StashDestination { override val route: String get() = "browse" }
    @Serializable data object Performers : StashDestination { override val route: String get() = "performers" }
    @Serializable data object Library : StashDestination { override val route: String get() = "library" }
    @Serializable data object Downloads : StashDestination { override val route: String get() = "downloads" }
    @Serializable data object Galleries : StashDestination { override val route: String get() = "gallery" }
    @Serializable data object PerformerReview : StashDestination { override val route: String get() = "performer-review" }
    @Serializable data object Queue : StashDestination { override val route: String get() = "queue" }
    @Serializable data object Search : StashDestination { override val route: String get() = "search" }
    @Serializable data object Settings : StashDestination { override val route: String get() = SettingsDestinations.Root }

    @Serializable
    data class SettingsDetail(val section: SettingsSection) : StashDestination {
        override val route: String get() = section.route
    }

    @Serializable
    data class PerformerProfile(val performerId: String, val uid: Long = nextUid()) : StashDestination {
        override val route: String get() = PerformerProfileRoutePattern
    }

    @Serializable
    data class GalleryDetail(val galleryId: String, val uid: Long = nextUid()) : StashDestination {
        override val route: String get() = "gallery/{galleryId}"
    }

    @Serializable
    data class EditItem(val kind: EditableKind, val itemId: String, val identify: Boolean = false, val uid: Long = nextUid()) : StashDestination {
        override val route: String get() = EditItemRoutePattern
    }

    companion object {
        private var lastUid = 0L

        /** Unique per process and increasing, also across a restore (it starts at the current time). */
        fun nextUid(): Long {
            lastUid = maxOf(lastUid + 1, System.currentTimeMillis())
            return lastUid
        }

        /** The destination for a settings route string (the settings screens hand those around). */
        fun forRoute(route: String): StashDestination? = when {
            route == SettingsDestinations.Root -> Settings
            else -> SettingsSection.entries.firstOrNull { it.route == route }?.let(::SettingsDetail)
                ?: listOf(Home, ForYou, Explore, Performers, Library, Downloads, Galleries, PerformerReview, Queue)
                    .firstOrNull { it.route == route }
        }
    }
}

/** The tabs in the bottom bar; each keeps its own back stack, like before with saveState/restoreState. */
enum class StashTab(val root: StashDestination) {
    Home(StashDestination.Home),
    ForYou(StashDestination.ForYou),
    Explore(StashDestination.Explore),
    Performers(StashDestination.Performers),
    Du(StashDestination.Library),
}

/**
 * The app's back stacks, owned by the app (Navigation 3). The Home tab sits underneath every other tab, so back
 * from another tab's first screen returns to Home, as with the old NavController.
 */
class StashNavigator internal constructor(
    internal val stacks: Map<StashTab, MutableList<NavKey>>,
    currentTab: StashTab,
    private val onTabChange: (StashTab) -> Unit,
) {
    var currentTab: StashTab by mutableStateOf(currentTab)
        private set

    /** Whether the last change switched tabs; transitions cross-fade then instead of sliding. */
    var lastChangeWasTabSwitch: Boolean by mutableStateOf(false)
        private set

    private val currentStack: MutableList<NavKey> get() = stacks.getValue(currentTab)

    /** What's on screen, bottom to top: the Home root under the current tab's stack. */
    val visible: List<StashDestination>
        get() {
            val home = stacks.getValue(StashTab.Home).map { it as StashDestination }
            if (currentTab == StashTab.Home) return home
            return listOf(home.first()) + currentStack.map { it as StashDestination }
        }

    val current: StashDestination get() = visible.last()

    fun selectTab(tab: StashTab) {
        if (tab == currentTab) return
        lastChangeWasTabSwitch = true
        currentTab = tab
        onTabChange(tab)
    }

    /** Opens [destination] on top; a screen equal to the top one is not opened twice. */
    fun navigate(destination: StashDestination) {
        lastChangeWasTabSwitch = false
        val stack = currentStack
        if (stack.lastOrNull() == destination) return
        // Data-object screens exist once per stack: going to one already open goes back to it.
        val existing = stack.indexOf(destination)
        if (existing >= 0) {
            while (stack.size > existing + 1) stack.removeAt(stack.lastIndex)
            return
        }
        stack.add(destination)
    }

    /** Replaces the top screen (setup → home and the like). */
    fun replaceTop(destination: StashDestination) {
        lastChangeWasTabSwitch = false
        val stack = currentStack
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
        if (destination in stack) navigate(destination) else stack.add(destination)
    }

    /** Pops the current tab's stack down to [destination] (kept); does nothing when it isn't there. */
    fun popTo(destination: StashDestination) {
        val stack = currentStack
        val index = stack.lastIndexOf(destination)
        if (index < 0) return
        lastChangeWasTabSwitch = false
        while (stack.size > index + 1) stack.removeAt(stack.lastIndex)
    }

    /** Back: pops the current tab's stack; from another tab's first screen it returns to Home. */
    fun pop(): Boolean {
        val stack = currentStack
        if (stack.size > 1) {
            lastChangeWasTabSwitch = false
            stack.removeAt(stack.lastIndex)
            return true
        }
        if (currentTab != StashTab.Home) {
            lastChangeWasTabSwitch = true
            currentTab = StashTab.Home
            onTabChange(StashTab.Home)
            return true
        }
        return false
    }

    /** Starts over on Home with only [root] (after setup). */
    fun resetTo(root: StashDestination) {
        lastChangeWasTabSwitch = false
        stacks.forEach { (tab, stack) ->
            stack.clear()
            stack.add(if (tab == StashTab.Home) root else tab.root)
        }
        currentTab = StashTab.Home
        onTabChange(StashTab.Home)
    }
}

@Composable
fun rememberStashNavigator(startDestination: StashDestination): StashNavigator {
    var savedTab by rememberSaveable { mutableStateOf(StashTab.Home) }
    val home = rememberNavBackStack(startDestination)
    val forYou = rememberNavBackStack(StashDestination.ForYou)
    val explore = rememberNavBackStack(StashDestination.Explore)
    val performers = rememberNavBackStack(StashDestination.Performers)
    val du = rememberNavBackStack(StashDestination.Library)
    return remember(home, forYou, explore, performers, du) {
        StashNavigator(
            stacks = mapOf(
                StashTab.Home to home,
                StashTab.ForYou to forYou,
                StashTab.Explore to explore,
                StashTab.Performers to performers,
                StashTab.Du to du,
            ),
            currentTab = savedTab,
            onTabChange = { savedTab = it },
        )
    }
}

/** For tests and previews: plain lists instead of saved back stacks. */
internal fun stashNavigatorForTest(start: StashDestination = StashDestination.Home): StashNavigator =
    StashNavigator(
        stacks = StashTab.entries.associateWith { tab -> mutableListOf<NavKey>(if (tab == StashTab.Home) start else tab.root) },
        currentTab = StashTab.Home,
        onTabChange = {},
    )
