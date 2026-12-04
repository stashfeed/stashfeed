package gomeng.dev.stashplayer.feature.performers

import gomeng.dev.stashplayer.core.model.GalleryImageModel
import org.junit.Assert.assertEquals
import org.junit.Test

class LoosePhotoGroupingTest {
    private fun photo(id: String, day: Int, gallery: String? = null) =
        LoosePhoto(GalleryImageModel(id, id), "2026-11-%02dT10:00:00Z".format(day), gallery, gallery?.let { "G$it" }, emptyList())

    @Test
    fun neighboursFromOneGalleryOrOneDayBecomeOnePost() {
        val posts = groupLoosePhotos(
            listOf(photo("a", 5, "1"), photo("b", 5, "1"), photo("c", 5), photo("d", 5), photo("e", 4), photo("f", 4, "1")),
        )
        assertEquals(listOf(listOf("a", "b"), listOf("c", "d"), listOf("e"), listOf("f")), posts.map { post -> post.images.map { it.id } })
        assertEquals("G1", posts.first().galleryTitle)
        assertEquals("photos:a", posts.first().key)
    }
}
