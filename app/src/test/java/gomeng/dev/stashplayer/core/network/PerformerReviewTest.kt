package gomeng.dev.stashplayer.core.network

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformerReviewTest {
    @Test
    fun summaryWithNewAndKnownPerformers() {
        val s = parseReviewSummary(
            JSONObject(
                """{"counts":{"pending":34,"approved":5,"scanned":140},"auto_assign_pct":null,"review_min_pct":70,
                "stash_url":"http://stash.local:9999/","groups":[
                 {"cand_key":"p:12","name":"Mila Hart","performer_id":"12","stashbox":null,"n":9,"best":96.4,"avg":88.6,"conflicts":1,"scenes":2},
                 {"cand_key":"sb:stashdb.org:uuid","name":"Ava Lin","performer_id":null,
                  "stashbox":{"domain":"stashdb.org","image_url":"https://img/a.jpg"},"n":3,"best":81,"avg":80,"conflicts":0,"scenes":0}]}""",
            ),
        )
        assertEquals(34, s.counts.pending)
        assertEquals(0, s.counts.rejected)
        assertNull(s.autoAssignPercent)
        assertEquals(70, s.reviewMinPercent)
        assertEquals("http://stash.local:9999", s.stashUrl)
        assertFalse(s.groups[0].isNew)
        assertTrue(s.groups[1].isNew)
        assertEquals("stashdb.org", s.groups[1].stashBox?.domain)
        assertEquals(96, s.groups[0].best)
    }

    @Test
    fun itemsAndPictureUrls() {
        val items = parseReviewItems(
            JSONArray(
                """[{"id":7,"kind":"scene","item_id":"88","name":"Mila Hart","pct":91,"margin":12,"source":"both",
                     "conflict":1,"second":"Ava Lin","mode":"extra","path":"/x/a.mp4","box":null,"crop":"s88_0.jpg",
                     "faces":1,"folder":{"same":4,"total":5}},
                    {"id":8,"kind":"image","item_id":"9","name":"Mila Hart","pct":80,"source":"local","conflict":0,
                     "second":null,"mode":"only","crop":null,"folder":null}]""",
            ),
        )
        val client = PerformerReviewClient("http://h:6961/", "k")
        assertTrue(items[0].isScene && items[0].conflict && items[0].extraPerson)
        assertEquals(ReviewFolderHint(4, 5), items[0].folder)
        assertEquals("http://h:6961/api/crop/s88_0.jpg", client.pictureUrl(items[0]))
        assertEquals("http://h:6961/api/thumb/image/9", client.pictureUrl(items[1]))
        assertNull(items[1].second)
    }

    @Test
    fun calibrationAndDefaultUrl() {
        val c = parseReviewCalibration(
            JSONObject(
                """{"buckets":[{"from":90,"to":95,"approved":19,"rejected":1,"rate":0.95},{"from":95,"to":100,"approved":0,"rejected":0,"rate":null}],
                "sense_only":{"buckets":[]},"suggested_auto_pct":95,"auto_assign_pct":null,"target_rate":0.98,"min_decisions":20}""",
            ),
        )
        assertEquals(2, c.buckets.size)
        assertNull(c.buckets[1].rate)
        assertEquals(95, c.suggestedAutoPercent)
        assertNull(c.autoAssignPercent)
        assertEquals("http://10.0.0.5:6961", defaultPerformerReviewUrl("http://10.0.0.5:9999/"))
        assertEquals("https://stash.example:6961", defaultPerformerReviewUrl("https://stash.example/"))
    }

    @Test
    fun penaltyAndReviewMinimum() {
        val summary = parseReviewSummary(
            JSONObject(
                """{"counts":{},"groups":[{"cand_key":"p:1","name":"A","performer_id":"1","n":4,"best":88,"avg":80,"penalty":18},
                {"cand_key":"p:2","name":"B","performer_id":"2","n":2,"best":75,"avg":72}],"review_min_pct":70.0}""",
            ),
        )
        assertEquals(listOf(18, 0), summary.groups.map { it.penalty })
        assertEquals(70, summary.reviewMinPercent)
        val c = parseReviewCalibration(JSONObject("""{"buckets":[],"auto_assign_pct":85,"review_min_pct":65.0}"""))
        assertEquals(65, c.reviewMinPercent)
        assertNull(parseReviewCalibration(JSONObject("""{"buckets":[]}""")).reviewMinPercent)
    }

    @Test
    fun groupLinksAndCropAvatar() {
        val detail = parseReviewGroupDetail(
            JSONObject(
                """{"key":"sb:stashdb.org:u","items":[],"links":[
                    {"label":"StashDB","url":"https://stashdb.org/performers/u"},{"label":"Babepedia"},
                    {"label":"Babepedia","url":"https://www.babepedia.com/babe/Ava_Lin"}]}""",
            ),
        )
        assertEquals(listOf("StashDB", "Babepedia"), detail.links.map { it.label })
        assertTrue(parseReviewGroupDetail(JSONObject("""{"items":[]}""")).links.isEmpty())
        val group = ReviewGroup("k", "Ava", null, null, 1, 80, 80, 0, 0, crop = "c1.jpg")
        assertEquals("http://h:6961/api/crop/c1.jpg", PerformerReviewClient("http://h:6961", "").avatarUrl(group))
        assertEquals("ThePornDB", reviewBoxName("theporndb.net"))
        assertEquals("StashDB", reviewBoxName(null))
    }

    @Test
    fun performerSearchAndReassign() {
        val hits = parseReviewPerformerHits(
            JSONArray(
                """[{"id":"5","name":"Lena Frost","disambiguation":null,"gender":"FEMALE","image_count":40,"scene_count":3},
                    {"name":"no id"}]""",
            ),
        )
        assertEquals(1, hits.size)
        assertNull(hits[0].disambiguation)
        assertEquals(3, hits[0].sceneCount)
        val r = parseReviewReassign(JSONObject("""{"reassigned":2,"name":"Lena Frost","approved_ids":[11,12],"rejected_ids":[7]}"""))
        assertEquals(listOf(11L, 12L), r.approvedIds)
        assertEquals(listOf(7L), r.rejectedIds)
        assertEquals(2, r.reassigned)
    }

    @Test
    fun waitingAndIndexMagnets() {
        val s = parseReviewSummary(
            JSONObject("""{"counts":{},"groups":[],"waiting":{"below_min":4,"new_people":34,"new_people_items":34},"new_person_min_items":2,"review_min_pct":70}"""),
        )
        assertEquals(ReviewWaiting(4, 34, 34), s.waiting)
        assertEquals(2, s.newPersonMinItems)
        assertEquals(ReviewWaiting(0, 0, 0), parseReviewSummary(JSONObject("""{"counts":{},"groups":[]}""")).waiting)

        val magnets = parseReviewMagnets(
            JSONArray("""[{"performer_id":"7","name":"Mia","rejected":15,"approved":5,"faces":40,"suspects":3},{"name":"no id"}]"""),
        )
        assertEquals(1, magnets.size)
        assertEquals(75, magnets[0].wrongPercent)

        val detail = parseReviewMagnetDetail(
            JSONObject(
                """{"performer_id":"7","faces":[
                    {"face_id":11,"source":"folder","ref":"Mia/a b.jpg","kind":"folder","item_id":"Mia/a b.jpg","bad":5,"good":0,"suspect":true,"like":"Ava"},
                    {"face_id":12,"source":"image","ref":"9","kind":"image","item_id":"9","bad":0,"good":4,"suspect":false,"like":null}],
                   "rejected_crops":["c1.jpg",""]}""",
            ),
        )
        assertEquals(listOf("c1.jpg"), detail.rejectedCrops)
        assertTrue(detail.faces[0].suspect)
        assertNull(detail.faces[1].like)
        val client = PerformerReviewClient("http://h:6961", "")
        assertEquals("http://h:6961/api/enroll/Mia/a%20b.jpg", client.facePictureUrl(detail.faces[0]))
        assertEquals("http://h:6961/api/thumb/image/9", client.facePictureUrl(detail.faces[1]))
    }

    @Test
    fun watchListDeviatingAndRemovedFaces() {
        val s = parseReviewSummary(JSONObject("""{"counts":{},"groups":[],"always_review":["Octokuro"]}"""))
        assertEquals(setOf("octokuro"), s.alwaysReview)
        val m = parseReviewMagnets(JSONArray("""[{"performer_id":"3","name":"A","rejected":1,"approved":9,"faces":20,"suspects":0,"deviating":2,"removed":1}]""")).single()
        assertEquals(2, m.deviating)
        assertEquals(1, m.removed)
        val d = parseReviewMagnetDetail(
            JSONObject(
                """{"faces":[{"face_id":5,"source":"review","kind":"image","item_id":"8","crop":"c5.jpg","bad":0,"good":0,"suspect":false,"deviates":true,"own":0.61,"like":null}],
                   "rejected_crops":[],"removed":[{"face_id":9,"source":"image","kind":"image","item_id":"4","crop":null,"not_her":true,"at":1.0}]}""",
            ),
        )
        assertTrue(d.faces.single().deviates)
        val client = PerformerReviewClient("http://h:6961", "")
        assertEquals("http://h:6961/api/crop/c5.jpg", client.facePictureUrl(d.faces.single()))
        assertTrue(d.removed.single().notHer)
        assertEquals("http://h:6961/api/thumb/image/4", client.facePictureUrl(d.removed.single()))
    }
}
