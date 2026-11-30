package gomeng.dev.stashplayer.core.network

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StashSenseTest {
    private val match = """{"stashdb_id":"uuid-a","name":"Mila Hart","confidence":0.92,"distance":0.2,"country":"NL",
        "image_url":"https://img.example/a.jpg","endpoint":"stashdb.org","already_tagged":false}"""
    private val weak = """{"stashdb_id":"uuid-b","name":"Ava Lin","confidence":0.3,"distance":0.7,"endpoint":"stashdb.org"}"""
    private val likely = """{"stashdb_id":"uuid-c","name":"Noor Vale","confidence":0.65,"distance":0.4,"endpoint":"stashdb.org"}"""

    @Test
    fun scenePeopleSortedByFramesWithCandidatesAboveMinimum() {
        val result = parseSenseResult(
            EditableKind.Scene,
            JSONObject(
                """{"scene_id":"1","frames_analyzed":60,"faces_detected":70,"persons":[
                    {"person_id":0,"frame_count":12,"best_match":$weak,"all_matches":[$weak,$likely]},
                    {"person_id":1,"frame_count":41,"best_match":$match,"all_matches":[$match,$weak]}],"errors":[]}""",
            ),
            minConfidence = 0.5f,
            maxResults = 5,
        )
        assertEquals(60, result.analyzed)
        assertEquals(listOf(41, 12), result.people.map { it.appearances })
        // The strongest stays even if weak, other candidates need the minimum.
        assertEquals(listOf("Mila Hart"), result.people[0].matches.map { it.name })
        assertEquals(listOf("Noor Vale"), result.people[1].matches.map { it.name })
        assertEquals("https://stashdb.org/performers/uuid-a", result.people[0].matches[0].pageUrl)
    }

    @Test
    fun imageFacesKeepTheirBoxes() {
        val result = parseSenseResult(
            EditableKind.Image,
            JSONObject("""{"face_count":1,"faces":[{"box":{"x":120,"y":80,"width":96,"height":96,"confidence":0.98},"matches":[$match]}]}"""),
            minConfidence = 0.5f,
            maxResults = 5,
        )
        val face = result.people.single()
        assertEquals(SenseBox(120, 80, 96, 96), face.box)
        assertEquals("uuid-a", face.matches.single().stashId)
    }

    @Test
    fun galleryPerformersWithTheirImages() {
        val result = parseSenseResult(
            EditableKind.Gallery,
            JSONObject(
                """{"gallery_id":"9","total_images":24,"images_processed":24,"faces_detected":30,"performers":[
                    {"performer_id":"uuid-a","name":"Lena Frost","best_distance":0.2,"avg_distance":0.3,"confidence":0.9,
                     "image_count":18,"image_ids":["1","2"],"image_url":null,"endpoint":"stashdb.org"}],"errors":["image 7: no face"]}""",
            ),
            minConfidence = 0.5f,
            maxResults = 5,
        )
        val performer = result.people.single()
        assertEquals("Lena Frost", performer.label)
        assertEquals(18, performer.appearances)
        assertEquals(24, performer.of)
        assertEquals(listOf("1", "2"), performer.imageIds)
        assertNull(performer.matches.single().imageUrl)
        assertTrue(result.errors.single().contains("no face"))
    }
}
