package gomeng.dev.stashplayer.app.navigation

import gomeng.dev.stashplayer.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StashNavigatorTest {
    @Test
    fun eachTabKeepsItsOwnStackOnTopOfHome() {
        val nav = stashNavigatorForTest()
        val profile = StashDestination.PerformerProfile("5")
        nav.selectTab(StashTab.Performers)
        nav.navigate(profile)
        assertEquals(listOf(StashDestination.Home, StashDestination.Performers, profile), nav.visible)

        nav.selectTab(StashTab.Explore)
        assertEquals(listOf(StashDestination.Home, StashDestination.Explore), nav.visible)

        nav.selectTab(StashTab.Performers)
        assertEquals(profile, nav.current)
    }

    @Test
    fun backFromAnotherTabsFirstScreenReturnsHomeThenLeaves() {
        val nav = stashNavigatorForTest()
        nav.selectTab(StashTab.ForYou)
        assertTrue(nav.pop())
        assertEquals(StashTab.Home, nav.currentTab)
        assertTrue(nav.lastChangeWasTabSwitch)
        assertFalse(nav.pop())
    }

    @Test
    fun theSameScreenIsNeverStackedTwice() {
        val nav = stashNavigatorForTest()
        nav.navigate(StashDestination.Library)
        nav.navigate(StashDestination.Settings)
        nav.navigate(StashDestination.SettingsDetail(SettingsSection.entries.first()))
        nav.navigate(StashDestination.Settings)
        assertEquals(listOf(StashDestination.Home, StashDestination.Library, StashDestination.Settings), nav.visible)
        nav.navigate(StashDestination.Settings)
        assertEquals(3, nav.visible.size)
    }

    @Test
    fun aPerformerOpenedFromAPerformerIsANewScreen() {
        val first = StashDestination.PerformerProfile("5")
        val again = StashDestination.PerformerProfile("5")
        assertNotEquals(first, again)
        val nav = stashNavigatorForTest()
        nav.navigate(first)
        nav.navigate(StashDestination.PerformerProfile("6"))
        nav.navigate(again)
        assertEquals(4, nav.visible.size)
        assertEquals(PerformerProfileRoutePattern, nav.current.route)
    }

    @Test
    fun youIsATabWithItsOwnStack() {
        val nav = stashNavigatorForTest()
        nav.selectTab(StashTab.Du)
        assertEquals(listOf(StashDestination.Home, StashDestination.Library), nav.visible)
        nav.navigate(StashDestination.SettingsDetail(SettingsSection.Tasks))
        nav.selectTab(StashTab.Home)
        nav.selectTab(StashTab.Du)
        assertEquals(StashDestination.SettingsDetail(SettingsSection.Tasks), nav.current)
    }

    @Test
    fun seeAllFromSearchReturnsToExplore() {
        val nav = stashNavigatorForTest()
        nav.selectTab(StashTab.Explore)
        nav.navigate(StashDestination.Search)
        nav.popTo(StashDestination.Explore)
        assertEquals(listOf(StashDestination.Home, StashDestination.Explore), nav.visible)
    }

    @Test
    fun setupIsReplacedByHome() {
        val nav = stashNavigatorForTest(StashDestination.Setup)
        assertEquals(SetupRoute, nav.current.route)
        nav.resetTo(StashDestination.Home)
        assertEquals(listOf(StashDestination.Home), nav.visible)
    }

    @Test
    fun settingsRoutesMapToTypedScreens() {
        assertEquals(StashDestination.Settings, StashDestination.forRoute("settings"))
        val section = SettingsSection.entries.last()
        assertEquals(StashDestination.SettingsDetail(section), StashDestination.forRoute(section.route))
        assertEquals(StashDestination.Queue, StashDestination.forRoute("queue"))
        assertEquals(null, StashDestination.forRoute("nowhere"))
    }
}
