package gomeng.dev.stashplayer.feature.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryMasonryTest {
    @Test
    fun tileAspectIsClampedAndHasAFallback() {
        assertEquals(1.5f, galleryTileAspect(1500, 1000), 0.001f)
        assertEquals(0.6f, galleryTileAspect(500, 2000), 0.001f)
        assertEquals(1.8f, galleryTileAspect(4000, 1000), 0.001f)
        assertEquals(1f, galleryTileAspect(null, 1000), 0.001f)
        assertEquals(1f, galleryTileAspect(0, 0), 0.001f)
    }

    @Test
    fun pinchChangesColumnsWithinLimits() {
        assertEquals(2, galleryColumnsAfterPinch(3, 1.4f))
        assertEquals(4, galleryColumnsAfterPinch(3, 0.7f))
        assertEquals(3, galleryColumnsAfterPinch(3, 1.1f))
        assertEquals(2, galleryColumnsAfterPinch(2, 2f))
        assertEquals(6, galleryColumnsAfterPinch(6, 0.5f))
    }

    @Test
    fun selectionToggles() {
        val selection = GalleryPhotoSelection()
        assertFalse(selection.active)
        selection.toggle("1"); selection.toggle("2"); selection.toggle("1")
        assertEquals(setOf("2"), selection.ids)
        assertTrue(selection.active)
        selection.clear()
        assertFalse(selection.active)
    }
}
