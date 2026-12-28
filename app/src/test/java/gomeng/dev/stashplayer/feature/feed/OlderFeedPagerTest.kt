package gomeng.dev.stashplayer.feature.feed

import gomeng.dev.stashplayer.core.model.FeedGallery
import gomeng.dev.stashplayer.core.model.FeedPhoto
import gomeng.dev.stashplayer.core.model.FeedScene
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.FeedPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OlderFeedPagerTest {
    private fun day(d: Int) = "2026-10-%02dT12:00:00Z".format(d)
    private fun scene(d: Int) = FeedScene(SceneCardModel("s$d", "s$d", "", "", 0f), emptyList(), createdAt = day(d))
    private fun gallery(d: Int) = FeedGallery(GalleryCardModel("g$d", "g$d"), emptyList(), createdAt = day(d))

    /** A fake server stream: [all] newest first, served [size] per page; counts the requests. */
    private class Source<T>(val all: List<T>, val size: Int) {
        var requests = 0
        suspend fun page(page: Int): FeedPage<T> {
            requests += 1
            return FeedPage(all.drop((page - 1) * size).take(size), all.size)
        }
    }

    @Test
    fun mergesBothKindsInTimeOrderAndNeverShowsAPostTooEarly() = runBlocking {
        // Scenes every day, galleries only on a few days: a gallery from day 10 must not appear before
        // the scenes from days 20..11 are loaded.
        val scenes = Source((30 downTo 1).map(::scene), size = 5)
        val galleries = Source(listOf(gallery(25), gallery(10), gallery(2)), size = 5)
        val pager = OlderFeedPager(
            FeedStream(5, FeedScene::createdAt, scenes::page),
            FeedStream(5, FeedGallery::createdAt, galleries::page),
            FeedStream(5, FeedPhoto::createdAt) { FeedPage(emptyList(), 0) },
        )

        pager.loadMore()
        val (firstScenes, firstGalleries) = pager.shown()
        // The first scene page is safe (galleries are exhausted after one short page); the gallery from day 25
        // waits until the scenes down to day 26 are known to be complete.
        assertEquals((30 downTo 26).map { "s$it" }, firstScenes.map { it.scene.id })
        assertEquals(emptyList<String>(), firstGalleries.map { it.gallery.id })

        pager.loadMore()
        assertEquals(listOf("g25"), pager.shown().galleries.map { it.gallery.id })

        while (pager.hasMore) pager.loadMore()
        assertEquals(30, pager.shown().scenes.size)
        assertFalse(pager.hasMore)
    }

    @Test
    fun aKindWithMoreHoldsBackOlderPostsOfTheOther() = runBlocking {
        val scenes = Source((30 downTo 21).map(::scene), size = 2)
        val galleries = Source((29 downTo 1 step 2).map(::gallery), size = 2)
        val pager = OlderFeedPager(
            FeedStream(2, FeedScene::createdAt, scenes::page),
            FeedStream(2, FeedGallery::createdAt, galleries::page),
            FeedStream(2, FeedPhoto::createdAt) { FeedPage(emptyList(), 0) },
        )
        pager.loadMore()
        val (shownScenes, shownGalleries) = pager.shown()
        val newestHidden = minOf(
            shownScenes.minOfOrNull { it.createdAt } ?: "~",
            shownGalleries.minOfOrNull { it.createdAt } ?: "~",
        )
        // Whatever is shown is at least as new as anything still unloaded in either kind.
        val unloadedScenes = (30 downTo 21).map(::scene).filterNot { s -> shownScenes.any { it.scene.id == s.scene.id } }
        assertEquals(true, unloadedScenes.all { it.createdAt <= newestHidden })
    }
}
