package gomeng.dev.stashplayer.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformerFeedMergeStateTest {
    private fun scene(id: String, createdAt: String) = PerformerFeedItem.Scene(
        scene = SceneCardModel(id = id, title = id, durationText = "", studio = "", progress = 0f),
        date = null,
        createdAt = createdAt,
    )

    private fun gallery(id: String, createdAt: String) = PerformerFeedItem.Gallery(
        gallery = GalleryCardModel(id = id, title = id),
        createdAt = createdAt,
    )

    @Test
    fun `merges both sources newest first`() {
        val state = PerformerFeedMergeState(photosExhausted = true, singlePhotosExhausted = true)
            .withScenePage(PerformerFeedPage(listOf(scene("s1", "2024-05-03"), scene("s2", "2024-05-01")), totalCount = 2), perPage = 20)
            .withGalleryPage(PerformerFeedPage(listOf(gallery("g1", "2024-05-02")), totalCount = 1), perPage = 20)
            .merge()

        assertEquals(listOf("scene:s1", "gallery:g1", "scene:s2"), state.emitted.map { it.key })
        assertTrue(state.isComplete)
    }

    @Test
    fun `stops merging when a source with more pages runs dry`() {
        val state = PerformerFeedMergeState(photosExhausted = true, singlePhotosExhausted = true)
            .withScenePage(PerformerFeedPage(listOf(scene("s1", "2024-05-03"), scene("s2", "2024-05-01")), totalCount = 2), perPage = 20)
            // One gallery loaded, but the server has 5: the next gallery might be newer than s2.
            .withGalleryPage(PerformerFeedPage(listOf(gallery("g1", "2024-05-02")), totalCount = 5), perPage = 1)
            .merge()

        assertEquals(listOf("scene:s1", "gallery:g1"), state.emitted.map { it.key })
        assertTrue(state.needsGalleryFetch)
        assertFalse(state.needsSceneFetch)
        assertFalse(state.isComplete)
    }

    @Test
    fun `continues after the missing page arrives`() {
        val state = PerformerFeedMergeState(photosExhausted = true, singlePhotosExhausted = true)
            .withScenePage(PerformerFeedPage(listOf(scene("s1", "2024-05-03"), scene("s2", "2024-05-01")), totalCount = 2), perPage = 20)
            .withGalleryPage(PerformerFeedPage(listOf(gallery("g1", "2024-05-02")), totalCount = 2), perPage = 1)
            .merge()
            .withGalleryPage(PerformerFeedPage(listOf(gallery("g2", "2024-04-01")), totalCount = 2), perPage = 1)
            .merge()

        assertEquals(listOf("scene:s1", "gallery:g1", "scene:s2", "gallery:g2"), state.emitted.map { it.key })
        assertTrue(state.isComplete)
    }

    @Test
    fun `empty sources complete without items`() {
        val state = PerformerFeedMergeState(photosExhausted = true, singlePhotosExhausted = true)
            .withScenePage(PerformerFeedPage(emptyList(), totalCount = 0), perPage = 20)
            .withGalleryPage(PerformerFeedPage(emptyList(), totalCount = 0), perPage = 20)
            .merge()

        assertTrue(state.emitted.isEmpty())
        assertTrue(state.isComplete)
    }

    @Test
    fun loosePhotosJoinTheTimelineAndWaitForTheirSource() {
        val photo = PerformerFeedItem.Photos(images = listOf(GalleryImageModel("i1", "i1")), createdAt = "2026-11-02T10:00:00Z")
        var state = PerformerFeedMergeState(singlePhotosExhausted = true)
            .withScenePage(PerformerFeedPage(listOf(scene("s1", "2026-11-03T10:00:00Z"), scene("s2", "2026-11-01T10:00:00Z")), 2), perPage = 20)
            .withGalleryPage(PerformerFeedPage(emptyList(), 0), perPage = 20)
            .merge()
        // Photos not fetched yet: nothing is certain.
        assertEquals(emptyList<String>(), state.emitted.map { it.key })
        state = state.withPhotoPage(listOf(photo), rawCount = 1, totalCount = 1, perPage = 40).merge()
        assertEquals(listOf("scene:s1", "photos:i1", "scene:s2"), state.emitted.map { it.key })
        assertEquals(true, state.isComplete)
    }

    @Test
    fun photosInNoGalleryAreMergedAsTheirOwnSource() {
        fun post(id: String, day: Int) = PerformerFeedItem.Photos(listOf(GalleryImageModel(id, id)), "2026-09-%02dT10:00:00Z".format(day))
        val start = PerformerFeedMergeState(scenesExhausted = true, galleriesExhausted = true)
            .withPhotoPage(listOf(post("gallery", 5)), rawCount = 1, totalCount = 1, perPage = 40)
        // Nothing is certain until the single photos were asked for too.
        assertEquals(emptyList<PerformerFeedItem>(), start.merge().emitted)
        val done = start.withSinglePhotoPage(listOf(post("new", 9), post("old", 1)), rawCount = 2, totalCount = 2, perPage = 40).merge()
        assertEquals(listOf("photos:new", "photos:gallery", "photos:old"), done.emitted.map { it.key })
        assertEquals(true, done.isComplete)
    }
}
