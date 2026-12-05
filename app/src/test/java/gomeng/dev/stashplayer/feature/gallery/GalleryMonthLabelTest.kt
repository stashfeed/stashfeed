package gomeng.dev.stashplayer.feature.gallery

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GalleryMonthLabelTest {
    @Test
    fun monthFromDateAndTime() {
        assertEquals("März 2026", galleryMonthLabel("2026-03-14", Locale.GERMAN))
        assertEquals("December 2025", galleryMonthLabel("2025-12-31T23:10:00+01:00", Locale.ENGLISH))
        assertNull(galleryMonthLabel(null))
        assertNull(galleryMonthLabel("2026"))
        assertNull(galleryMonthLabel("not a date"))
    }
}
