package gomeng.dev.stashplayer.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import gomeng.dev.stashplayer.core.network.AgentSiteCheck
import gomeng.dev.stashplayer.core.network.EditableRef
import gomeng.dev.stashplayer.core.network.OnlineVideo
import gomeng.dev.stashplayer.core.network.StashSceneMarker
import gomeng.dev.stashplayer.feature.downloads.SiteDownloadSection
import gomeng.dev.stashplayer.feature.performers.OnlineVideoCard
import gomeng.dev.stashplayer.feature.performers.OnlineVideoStatus
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionVisualState
import gomeng.dev.stashplayer.feature.player.PlayerMarkersState
import gomeng.dev.stashplayer.feature.player.PlayerMarkersStrip
import gomeng.dev.stashplayer.feature.player.WatchPageActionBar
import gomeng.dev.stashplayer.feature.shorts.ForYouActionRail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Reference pictures of core building blocks. `./gradlew :app:recordRoborazziDebug` stores them under
 * app/src/test/screenshots; `verifyRoborazziDebug` fails when a change alters how they look.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xxhdpi")
class CoreComponentScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFB26BFF))) {
                Box(Modifier.background(Color(0xFF0B0B0F)).padding(16.dp)) { content() }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun item(action: PlayerExpandedStashAction, active: Boolean = false) = PlayerExpandedStashActionRowItem(
        action = action,
        label = action.name,
        contentDescription = action.name,
        visualState = if (active) PlayerExpandedStashActionVisualState.Active else PlayerExpandedStashActionVisualState.Inactive,
    )

    @Test
    fun siteDownloadSection() = shot("site_download_section") {
        val site = AgentSiteCheck("example_user", null, null, 312, 29, 280, 32, null, null)
        Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            SiteDownloadSection(site, isProfile = true, performer = null, onChoosePerformer = {})
            SiteDownloadSection(site, isProfile = true, performer = EditableRef(null, "Example User"), onChoosePerformer = {})
            SiteDownloadSection(site.copy(newPosts = 0), isProfile = true, performer = EditableRef("7", "Sam"), onChoosePerformer = {})
        }
    }

    @Test
    fun watchPageActionBar() = shot("watch_page_action_bar") {
        Box(Modifier.width(380.dp)) {
            WatchPageActionBar(
                primary = listOf(item(PlayerExpandedStashAction.Favorite, active = true), item(PlayerExpandedStashAction.Queue)),
                onAction = {},
                onMore = {},
            )
        }
    }

    @Test
    fun forYouActionRail() = shot("for_you_action_rail") {
        ForYouActionRail(
            liked = true,
            oCounter = 3,
            rating100 = 80,
            onLike = {},
            onIncrementO = {},
            onDecrementO = {},
            onRate = {},
            onOpenFull = {},
            onMore = {},
        )
    }

    @Test
    fun markersStrip() = shot("player_markers_strip") {
        Box(Modifier.width(380.dp)) {
            PlayerMarkersStrip(
                state = PlayerMarkersState(
                    markers = listOf(
                        StashSceneMarker("1", "Intro", 0.0, null, null),
                        StashSceneMarker("2", "Scene two", 95.0, null, null),
                        StashSceneMarker("3", "Finale", 1200.0, null, null),
                    ),
                    positionMs = 100_000L,
                ),
                onDark = true,
            )
        }
    }

    @Test
    fun photoSelectionToolbar() = shot("photo_selection_toolbar") {
        gomeng.dev.stashplayer.feature.gallery.GalleryPhotoSelectionBar(count = 3, onRate = {}, onAddPerformer = {}, onClear = {}, onDelete = {})
    }

    @Test
    fun datePill() = shot("date_pill") {
        gomeng.dev.stashplayer.core.ui.designsystem.StashDatePill(label = "March 2026", visible = true)
    }

    @Test
    fun loadingIndicator() {
        compose.mainClock.autoAdvance = false
        shot("loading_indicator") {
            gomeng.dev.stashplayer.core.ui.designsystem.StashLoadingIndicator(size = 64.dp)
        }
    }

    @Test
    fun performerInfo() = shot("performer_info") {
        Box(Modifier.width(380.dp)) {
            gomeng.dev.stashplayer.feature.performers.PerformerInfo(
                gomeng.dev.stashplayer.core.model.PerformerDetailModel(
                    card = gomeng.dev.stashplayer.core.model.PerformerCardModel(id = "1", name = "Jo"),
                    aliases = listOf("Joanna"),
                    country = "DE",
                    heightCm = 168,
                    eyeColor = "Green",
                    details = "Sample text for the screenshot.",
                ),
            )
        }
    }

    @Test
    fun onlineVideoCards() = shot("online_video_cards") {
        val video = OnlineVideo("k", "A title long enough to need the second line of the card", "https://example.org", null, durationText = "12:34", date = "2026-01-02", studio = "Studio")
        Column(Modifier.width(368.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(
                OnlineVideoStatus.InStash("1") to OnlineVideoStatus.Downloadable,
                OnlineVideoStatus.Downloading(0.4f) to OnlineVideoStatus.PageOnly,
                OnlineVideoStatus.Failed to OnlineVideoStatus.Downloaded,
            ).forEach { (left, right) ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OnlineVideoCard(video, left, {}, {}, {}, Modifier.weight(1f))
                    OnlineVideoCard(video.copy(title = "Short"), right, {}, {}, {}, Modifier.weight(1f))
                }
            }
        }
    }
}
