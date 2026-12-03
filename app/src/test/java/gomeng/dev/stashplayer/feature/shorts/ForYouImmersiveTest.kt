package gomeng.dev.stashplayer.feature.shorts

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForYouImmersiveTest {
    @Test
    fun middlePlaysAndPausesEdgesToggleTheControls() {
        assertTrue(isForYouCenterTap(500f, 1000f, 1000f, 2000f))
        assertFalse(isForYouCenterTap(280f, 1000f, 1000f, 2000f))   // was center before, now edge
        assertFalse(isForYouCenterTap(100f, 1000f, 1000f, 2000f))   // left edge
        assertFalse(isForYouCenterTap(500f, 200f, 1000f, 2000f))    // top
        assertFalse(isForYouCenterTap(900f, 1800f, 1000f, 2000f))   // bottom right
        assertTrue(isForYouCenterTap(0f, 0f, 0f, 0f))               // not measured yet: play/pause
    }

    @Test
    fun toggleFlipsTheSharedState() {
        ForYouImmersive.set(false)
        ForYouImmersive.toggle()
        assertTrue(ForYouImmersive.active.value)
        ForYouImmersive.toggle()
        assertFalse(ForYouImmersive.active.value)
    }

    @Test
    fun scrubMovesRelativeAndFormatsTime() {
        org.junit.Assert.assertEquals(0.75f, forYouScrubFraction(0.5f, 250f, 1000f), 0.0001f)
        org.junit.Assert.assertEquals(0f, forYouScrubFraction(0.1f, -500f, 1000f), 0.0001f)
        org.junit.Assert.assertEquals(1f, forYouScrubFraction(0.9f, 500f, 1000f), 0.0001f)
        org.junit.Assert.assertEquals("1:05", formatForYouTime(65_000L))
        org.junit.Assert.assertEquals("1:02:05", formatForYouTime(3_725_000L))
    }

    @Test
    fun doubleTapNextCardAndPerformerSwipe() {
        org.junit.Assert.assertEquals(ForYouDoubleTap.Back, forYouDoubleTapAction(100f, 1000f))
        org.junit.Assert.assertEquals(ForYouDoubleTap.Forward, forYouDoubleTapAction(900f, 1000f))
        org.junit.Assert.assertEquals(ForYouDoubleTap.Like, forYouDoubleTapAction(500f, 1000f))
        assertTrue(shouldShowForYouNextPreview(56_000L, 60_000L, hasNext = true))
        assertFalse(shouldShowForYouNextPreview(50_000L, 60_000L, hasNext = true))
        assertFalse(shouldShowForYouNextPreview(9_000L, 12_000L, hasNext = true))   // short clip
        assertFalse(shouldShowForYouNextPreview(58_000L, 60_000L, hasNext = false))
        assertTrue(isForYouPerformerSwipe(-300f, 1000f))
        assertFalse(isForYouPerformerSwipe(-200f, 1000f))
        assertFalse(isForYouPerformerSwipe(400f, 1000f))
        assertTrue(gomeng.dev.stashplayer.feature.player.isPlayerCenterTap(500f, 500f, 1000f, 1000f))
        assertFalse(gomeng.dev.stashplayer.feature.player.isPlayerCenterTap(100f, 500f, 1000f, 1000f))
    }
}
