package gomeng.dev.stashplayer.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineVideosTest {
    @Test
    fun findsEachProfileOnceAndNamesThemWhenThereAreSeveral() {
        val sources = profileSources(
            listOf(
                "https://de.pornhub.com/model/some-one", "https://www.pornhub.com/model/some-one/videos", "https://www.pornhub.com/pornstar/some-one",
                "https://xhamster.com/creators/some-one", "https://www.instagram.com/some-one", "https://www.pornhub.com/view_video.php?viewkey=abc",
            ),
        )
        assertEquals(
            listOf("https://www.pornhub.com/model/some-one", "https://www.pornhub.com/pornstar/some-one", "https://xhamster.com/creators/some-one"),
            sources.map { it.id },
        )
        assertEquals("xHamster", sources.last().label)
        assertEquals("Pornhub · some-one", sources.first().label)
    }

    @Test
    fun onlyVideosOnFreeSitesCanBeDownloaded() {
        assertTrue(isFreeVideoUrl("https://www.pornhub.com/view_video.php?viewkey=abc123"))
        assertTrue(isFreeVideoUrl("https://xhamster.com/videos/a-title-xhAbC1"))
        assertFalse(isFreeVideoUrl("https://www.pornhub.com/model/some-one"))
        assertFalse(isFreeVideoUrl("https://xhamster.com/creators/some-one"))
        assertFalse(isFreeVideoUrl("https://www.xvideos.com/"))
        assertFalse(isFreeVideoUrl("https://studio.example/scene/1"))
        assertFalse(isFreeVideoUrl("https://notpornhub.com/view_video.php?viewkey=abc123"))
    }

    @Test
    fun theSameVideoHasOneKeyWhateverItsLinkLooksLike() {
        assertEquals("viewkey=ph5a", onlineVideoKey("https://de.pornhub.com/view_video.php?viewkey=ph5a&pkey=12"))
        assertEquals("xhAbC1", onlineVideoKey("https://xhamster.com/videos/a-title-xhAbC1"))
        assertEquals("xhAbC1", onlineVideoKey("https://de.xhamster.com/videos/other-title-xhAbC1?utm_source=x"))
        assertEquals("1234567", onlineVideoKey("https://xhamster.com/videos/a-title-1234567"))
        assertEquals("""viewkey=ph5a|a\.b/c\?d=1""", onlineUrlPattern(listOf("viewkey=ph5a", "a.b/c?d=1")))
    }

    @Test
    fun readsStashBoxScenesAndPicksTheFreeLink() {
        val json = """{"data":{"queryScenes":{"count":30,"scenes":[
            {"id":"s1","title":"One","date":"2026-01-02","duration":3725,"studio":{"name":"Studio"},
             "urls":[{"url":"https://studio.example/1"},{"url":"https://xhamster.com/videos/one-xhA1"}],
             "images":[{"url":"https://img/p","width":10,"height":20},{"url":"https://img/l","width":20,"height":10}]},
            {"id":"s2","title":null,"date":null,"duration":null,"studio":null,"urls":[],"images":[]}]}}}"""
        val page = parseStashBoxScenes(json, "https://box.example/graphql", page = 1)
        val (one, two) = page.videos
        assertTrue(page.hasMore)
        assertEquals(30, page.totalCount)
        assertEquals("https://studio.example/1", one.pageUrl)
        assertEquals("https://xhamster.com/videos/one-xhA1", one.downloadUrl)
        assertEquals("https://img/l", one.thumbnailUrl)
        assertEquals("1:02:05", one.durationText)
        assertEquals(OnlineStashId("https://box.example/graphql", "s1"), one.stashId)
        assertEquals("https://box.example/scenes/s2", two.pageUrl)
        assertNull(two.downloadUrl)
        assertNull(two.durationText)
        assertFalse(parseStashBoxScenes(json, "https://box.example/graphql", page = 2).hasMore)
    }

    @Test
    fun readsThePornDbScenes() {
        val json = """{"data":[{"id":"u1","title":"One","slug":"one","date":"2026-01-02","url":null,"duration":61,
            "background":{"medium":"https://img/m"},"site":{"name":"Site"}}],"meta":{"total":40,"per_page":25,"current_page":1,"last_page":2}}"""
        val page = parseThePornDbScenes(json, "https://theporndb.net/graphql", page = 1)
        assertTrue(page.hasMore)
        assertEquals("https://theporndb.net/scenes/one", page.videos.single().pageUrl)
        assertEquals("https://img/m", page.videos.single().thumbnailUrl)
        assertEquals("1:01", page.videos.single().durationText)
        assertTrue(isThePornDb("https://theporndb.net/graphql"))
        assertFalse(isThePornDb("https://theporndb.net.example.org/graphql"))
    }

    @Test
    fun readsPornhubListsWithoutTheMenu() {
        fun item(key: String, title: String) = """<li class="pcVideoListItem" data-video-vkey="$key" data-id="1"><div>
            <a href="/view_video.php?viewkey=$key" title="$title" class="img">
            <img src="https://img.example/$key.jpg?a=1&amp;b=2" alt="x"/><var class="bgShadeEffect duration tooltipTrig" data-title="Video Duration">10:03</var></a></div></li>"""
        val html = """<ul class="dropdownHottestVideos videos" id="hottestMenuSection">${item("menu", "Menu")}</ul>
            <ul class="full-row-thumbs videos row-5-thumbs"  id="mostRecentVideosSection">${item("a1", "It&#039;s one")}${item("b2", "Two")}</ul>"""
        val page = parsePornhubVideos("""$html<li class="page_next"><a href="/model/x/videos?page=2">Next</a></li>""")
        assertEquals(listOf("a1" to "It's one", "b2" to "Two"), page.videos.map { it.key to it.title })
        assertEquals("https://img.example/a1.jpg?a=1&b=2", page.videos.first().thumbnailUrl)
        assertEquals("10:03", page.videos.first().durationText)
        assertTrue(page.hasMore)
        assertFalse(parsePornhubVideos("""$html<li class="page_next disabled"><a href="">Next</a></li>""").hasMore)
    }

    @Test
    fun readsXHamsterCreatorAndUserPages() {
        val video = """{"id":1,"duration":176,"created":1735689600,"title":"One","pageURL":"https://xhamster.com/videos/one-xhA1","thumbURL":"https://img/1"}"""
        val creator = parseXHamsterVideos(
            """<script>window.initials={"trendingVideoSectionComponent":{"videoListProps":{"videoThumbProps":[$video]}},
            "paginationComponent":{"currentPageNumber":1,"lastPageNumber":3}};</script><script>other()</script>""",
        )
        assertTrue(creator.hasMore)
        assertEquals("xhA1", creator.videos.single().key)
        assertEquals("2025-01-01", creator.videos.single().date)
        assertEquals("2:56", creator.videos.single().durationText)
        val user = parseXHamsterVideos("""<script>window.initials={"page":2,"maxVideoPages":2,"videoListComponent":{"videoThumbProps":[$video]}};</script>""")
        assertEquals(1, user.videos.size)
        assertFalse(user.hasMore)
        assertEquals("https://xhamster.com/creators/x/newest/2", xHamsterPageUrl("https://xhamster.com/creators/x", 2))
        assertEquals("https://xhamster.com/users/x/videos", xHamsterPageUrl("https://xhamster.com/users/x", 1))
    }

    @Test
    fun anApiKeyNeverShowsInText() {
        assertFalse("secret" in OnlineSource.StashBox("Box", "https://box.example/graphql", "secret", listOf("1")).toString())
    }
}
