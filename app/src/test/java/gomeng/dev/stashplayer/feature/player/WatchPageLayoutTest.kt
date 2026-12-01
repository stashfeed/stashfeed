package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionVisualState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchPageLayoutTest {
    private fun item(action: PlayerExpandedStashAction) =
        PlayerExpandedStashActionRowItem(action, action.name, action.name, PlayerExpandedStashActionVisualState.Inactive)

    @Test
    fun favoriteLaterQueueStayVisibleTheRestGoesToMore() {
        val all = PlayerExpandedStashAction.entries.reversed().map(::item)
        val (primary, more) = splitWatchPageActions(all)
        assertEquals(
            listOf(PlayerExpandedStashAction.Favorite, PlayerExpandedStashAction.WatchLater, PlayerExpandedStashAction.Queue),
            primary.map { it.action },
        )
        // Rating and O have their own row next to the stars.
        assertEquals(
            setOf(
                PlayerExpandedStashAction.StashTag,
                PlayerExpandedStashAction.MoreDetails,
                PlayerExpandedStashAction.Edit,
                PlayerExpandedStashAction.Identify,
            ),
            more.map { it.action }.toSet(),
        )
    }

    @Test
    fun metaLineSkipsTheRatingBadge() {
        assertEquals("Studio · 2024-05-01 · 1080p · 24:13", watchPageMetaLine(listOf("Studio", "★ 4.5", "2024-05-01", " 1080p ", "24:13")))
        assertNull(watchPageMetaLine(listOf("★ 3")))
    }
}
