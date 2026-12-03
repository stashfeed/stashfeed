package gomeng.dev.stashplayer.feature.review

import gomeng.dev.stashplayer.core.network.ReviewGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewQueueTest {
    private fun g(key: String) = ReviewGroup(key, key, null, null, 1, 90, 90, 0, 0)

    @Test
    fun nextPerformerFollowsTheQueue() {
        val queue = listOf(g("a"), g("b"), g("c"))
        assertEquals("b", nextReviewGroup(queue, "a")?.key)
        assertEquals("a", nextReviewGroup(queue, "c")?.key)        // wraps to the first one left
        assertEquals("a", nextReviewGroup(queue, "gone")?.key)     // current already removed after a reload
        assertNull(nextReviewGroup(listOf(g("a")), "a"))           // nothing left: back to the list
        assertNull(nextReviewGroup(emptyList(), null))
    }
}
