package gomeng.dev.stashplayer.core.ui.designsystem

import androidx.graphics.shapes.Morph
import org.junit.Assert.assertTrue
import org.junit.Test

class StashLoadingShapesTest {
    @Test
    fun everyMorphStaysInsideTheUnitCircle() {
        val shapes = StashLoadingShapes
        shapes.indices.forEach { i ->
            val morph = Morph(shapes[i], shapes[(i + 1) % shapes.size])
            listOf(0f, 0.5f, 1f).forEach { progress ->
                val cubics = morph.asCubics(progress)
                assertTrue(cubics.isNotEmpty())
                cubics.forEach { c ->
                    // The indicator scales radius 1 to its size: nothing may stick out past it.
                    assertTrue(c.anchor0X * c.anchor0X + c.anchor0Y * c.anchor0Y <= 1.0001f)
                }
            }
        }
    }
}
