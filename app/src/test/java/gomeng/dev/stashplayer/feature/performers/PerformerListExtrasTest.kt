package gomeng.dev.stashplayer.feature.performers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PerformerListExtrasTest {
    @Test
    fun lettersIgnoreAccentsAndGroupOthers() {
        assertEquals('E', performerIndexLetter("Élodie"))
        assertEquals('M', performerIndexLetter(" mia"))
        assertEquals('#', performerIndexLetter("2Fast"))
        assertEquals('#', performerIndexLetter(""))
    }

    @Test
    fun firstNameAtOrAfterALetter() {
        val names = listOf("1More", "Anna", "Bea", "Dora", "Eve")
        assertEquals(3, firstIndexAtOrAfter(names, 'C'))   // no C yet: the next letter
        assertEquals(1, firstIndexAtOrAfter(names, 'A'))
        assertEquals(0, firstIndexAtOrAfter(names, '#'))
        assertNull(firstIndexAtOrAfter(names, 'F'))          // not loaded yet
    }
}
