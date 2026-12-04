package gomeng.dev.stashplayer.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import gomeng.dev.stashplayer.core.ui.components.LocalStashPaneWidthDp
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/** Windows at least this wide show a list and the screen opened from it side by side. */
const val STASH_TWO_PANE_MIN_WIDTH_DP = 840

/** Entry metadata marking list screens and the detail screens they open. */
object StashPanes {
    private const val KEY = "stash.pane"
    val list: Map<String, Any> = mapOf(KEY to "list")
    val detail: Map<String, Any> = mapOf(KEY to "detail")

    internal fun isList(entry: NavEntry<*>) = entry.metadata[KEY] == "list"
    internal fun isDetail(entry: NavEntry<*>) = entry.metadata[KEY] == "detail"
}

/**
 * On wide windows (tablet, unfolded foldable): a list screen on the left and what was opened from it on the
 * right, or a quiet placeholder until something is opened. Narrow windows keep one screen at a time.
 */
class StashListDetailStrategy<T : Any>(
    private val twoPane: Boolean,
    private val placeholder: @Composable () -> Unit,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!twoPane || entries.isEmpty()) return null
        val last = entries.last()
        return when {
            StashPanes.isList(last) -> ListDetailScene(list = last, detail = null, previousEntries = entries.dropLast(1), placeholder = placeholder)
            StashPanes.isDetail(last) && entries.size >= 2 && StashPanes.isList(entries[entries.size - 2]) -> ListDetailScene(
                list = entries[entries.size - 2],
                detail = last,
                previousEntries = entries.dropLast(1),
                placeholder = placeholder,
            )
            else -> null
        }
    }
}

private class ListDetailScene<T : Any>(
    private val list: NavEntry<T>,
    private val detail: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
    private val placeholder: @Composable () -> Unit,
) : Scene<T> {
    // Keyed by the list, so opening another detail swaps the right pane without moving the list.
    override val key: Any = "list-detail:${list.contentKey}"
    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)
    override val content: @Composable () -> Unit = {
        BoxWithConstraints {
            val listWidth = (maxWidth * 0.38f).coerceIn(320.dp, 420.dp)
            val detailWidth = maxWidth - listWidth - 1.dp
            Row {
                Box(Modifier.width(listWidth).fillMaxHeight()) {
                    CompositionLocalProvider(LocalStashPaneWidthDp provides listWidth.value.toInt()) { list.Content() }
                }
                VerticalDivider()
                Box(Modifier.width(detailWidth).fillMaxHeight()) {
                    CompositionLocalProvider(LocalStashPaneWidthDp provides detailWidth.value.toInt()) {
                        if (detail != null) detail.Content() else placeholder()
                    }
                }
            }
        }
    }
}
