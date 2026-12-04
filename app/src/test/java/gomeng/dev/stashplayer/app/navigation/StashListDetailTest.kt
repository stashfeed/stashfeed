package gomeng.dev.stashplayer.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.SceneStrategyScope
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-mdpi")
class StashListDetailTest {
    @get:Rule
    val compose = createComposeRule()

    private fun entry(key: String, metadata: Map<String, Any> = emptyMap(), color: Color = Color(0xFF1B1B22)) =
        NavEntry(key, key, metadata) { _: String ->
            Box(Modifier.fillMaxSize().background(color), contentAlignment = Alignment.Center) { Text(key, color = Color.White) }
        }

    private val home = entry("home")
    private val list = entry("performers", StashPanes.list)
    private val detail = entry("profile", StashPanes.detail, Color(0xFF2A2140))

    private fun scene(twoPane: Boolean, vararg entries: NavEntry<String>) = with(StashListDetailStrategy<String>(twoPane) { Text("pick") }) {
        SceneStrategyScope<String>().calculateScene(entries.toList())
    }

    @Test
    fun narrowWindowsKeepOneScreen() {
        assertNull(scene(false, home, list, detail))
    }

    @Test
    fun wideWindowsPairTheListWithItsDetail() {
        val pair = scene(true, home, list, detail)!!
        assertEquals(listOf("performers", "profile"), pair.entries.map { it.contentKey })
        assertEquals(listOf("home", "performers"), pair.previousEntries.map { it.contentKey })
        // The same scene key with or without a detail, so the list doesn't move when one opens.
        assertEquals(scene(true, home, list)!!.key, pair.key)
    }

    @Test
    fun aDetailWithoutItsListStaysAlone() {
        assertNull(scene(true, home, detail))
        assertNull(scene(true, home))
    }

    @Test
    fun twoPaneScreenshot() {
        val pair = scene(true, home, list, detail)!!
        compose.setContent { MaterialTheme(colorScheme = darkColorScheme()) { pair.content() } }
        compose.onRoot().captureRoboImage("src/test/screenshots/list_detail_tablet.png")
    }
}
