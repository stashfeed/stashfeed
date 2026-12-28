package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.feature.downloads.StashDownload
import gomeng.dev.stashplayer.feature.downloads.decodeDownloadHistory
import gomeng.dev.stashplayer.feature.downloads.encodeDownloadHistory
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AgentSiteLinksTest {
    @Test
    fun recognisesProfilesAndAlbums() {
        assertEquals(AgentSiteLink("Some_User"), agentSiteLink("https://www.erome.com/Some_User"))
        assertEquals(AgentSiteLink(null), agentSiteLink("https://www.erome.com/a/AbC12xyZ"))
        assertEquals(AgentSiteLink("sam"), agentSiteLink("https://www.redgifs.com/users/sam?order=new"))
    }

    @Test
    fun leavesOtherLinksAlone() {
        listOf(
            "https://www.redgifs.com/watch/happycat",
            "https://www.redgifs.com/users/sam/collections/x",
            "https://www.erome.com/explore",
            "https://www.erome.com/",
            "https://noterome.com/a/abc",
            "https://www.reddit.com/r/pics/comments/abc123/",
        ).forEach { assertNull(it, agentSiteLink(it)) }
    }

    @Test
    fun parsesTheCheckOfAProfile() {
        val check = parseAgentSiteCheck(
            JSONObject("""{"user":"sam","title":null,"posts":1672,"posts_new":29,"videos":1586,"images":86,"performer":{"id":"7","name":"Sam"}}"""),
        )
        assertEquals(1672, check.posts)
        assertEquals(29, check.newPosts)
        assertEquals("7", check.performerId)
        assertNull(check.title)

        val erome = parseAgentSiteCheck(JSONObject("""{"user":"sam","posts":3,"posts_new":3,"videos":null,"images":null,"performer":null}"""))
        assertNull(erome.videos)
        assertNull(erome.performerName)
    }

    @Test
    fun recognisesAgentsWithoutProfileDownloads() {
        assertTrue(isOutdatedAgentError("Unknown mode: check_link"))
        assertTrue(isOutdatedAgentError("Agent returned HTTP 405: Method Not Allowed"))
        assertFalse(isOutdatedAgentError("Agent returned HTTP 400: Not an Erome or RedGIFs link"))
    }

    @Test
    fun keepsProfileDownloadsInTheHistory() {
        val download = StashDownload(
            id = "1", url = "https://www.redgifs.com/users/sam", title = "sam", quality = "best",
            performerId = "7", newPerformer = "Sam", mediaCount = 40, failedPosts = 2,
        )
        val restored = decodeDownloadHistory(encodeDownloadHistory(listOf(download))).single()
        assertTrue(restored.isProfile)
        assertEquals(listOf("7", "Sam", 40, 2), listOf(restored.performerId, restored.newPerformer, restored.mediaCount, restored.failedPosts))
    }
}
