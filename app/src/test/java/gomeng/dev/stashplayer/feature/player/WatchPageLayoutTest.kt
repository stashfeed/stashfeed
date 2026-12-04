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
    fun favoriteAndQueueStayVisibleTheRestGoesToMore() {
        val all = PlayerExpandedStashAction.entries.reversed().map(::item)
        val (primary, more) = splitWatchPageActions(all)
        assertEquals(
            listOf(PlayerExpandedStashAction.Favorite, PlayerExpandedStashAction.Queue),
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

    @Test
    fun tagLineKeepsWhatFitsAndAlwaysOne() {
        assertEquals(3, watchPageTagsOnOneLine(listOf("Blonde", "Solo", "Outdoor")))
        assertEquals(2, watchPageTagsOnOneLine(listOf("Blonde", "Solo", "Very long tag name here", "x")))
        assertEquals(1, watchPageTagsOnOneLine(listOf("An extremely long single tag that never fits", "b")))
        assertEquals(40, watchPageTagsOnOneLine(List(40) { "" }, budget = 1000))
    }
}
