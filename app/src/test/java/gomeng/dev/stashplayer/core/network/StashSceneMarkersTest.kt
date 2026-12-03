package gomeng.dev.stashplayer.core.network

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StashSceneMarkersTest {
    @Test
    fun sortedWithTagFallbackAndCurrent() {
        val markers = parseSceneMarkers(
            JSONArray(
                """[{"id":"2","title":"","seconds":95.5,"end_seconds":null,"screenshot":"s2","primary_tag":{"name":"Intro"}},
                    {"id":"1","title":"Start","seconds":0,"end_seconds":12,"screenshot":null,"primary_tag":null},
                    {"title":"no id","seconds":5}]""",
            ),
        )
        assertEquals(listOf("1", "2"), markers.map { it.id })
        assertEquals("Intro", markers[1].title)
        assertEquals(95_500L, markers[1].positionMs)
        assertNull(markers[1].endSeconds)
        assertEquals("1", markers.currentAt(60_000L)?.id)
        assertEquals("2", markers.currentAt(100_000L)?.id)
        assertNull(emptyList<StashSceneMarker>().currentAt(1L))
    }
}
