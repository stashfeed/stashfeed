package gomeng.dev.stashplayer.core.ui.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star

/*
 * The few Material 3 Expressive pieces Stashfeed uses, built on Material 3 1.4 (its own Expressive components need
 * compileSdk 37 / AGP 9, and its MotionScheme is still internal in 1.4): spring motion, a shape-morphing loading indicator, floating toolbars and a date pill.
 * The calm dark look with one accent stays; these only move, they don't add colour.
 */

/* ---------------------------------------------------------------------------------------------------------------
 * Loading indicator
 * ------------------------------------------------------------------------------------------------------------- */

/** The shapes the indicator morphs through, centred on 0,0 with radius 1. */
internal val StashLoadingShapes: List<RoundedPolygon> by lazy {
    listOf(
        RoundedPolygon.star(numVerticesPerRadius = 9, radius = 1f, innerRadius = 0.82f, rounding = CornerRounding(0.18f)),
        RoundedPolygon(numVertices = 5, radius = 1f, rounding = CornerRounding(0.32f)),
        RoundedPolygon.star(numVerticesPerRadius = 12, radius = 1f, innerRadius = 0.86f, rounding = CornerRounding(0.1f)),
        RoundedPolygon.star(numVerticesPerRadius = 4, radius = 1f, innerRadius = 0.62f, rounding = CornerRounding(0.36f)),
        RoundedPolygon.circle(numVertices = 8, radius = 0.92f),
    )
}

private const val MorphStepMs = 650L

internal fun Morph.toComposePath(progress: Float, path: Path = Path()): Path {
    path.rewind()
    var first = true
    asCubics(progress).forEach { c ->
        if (first) {
            path.moveTo(c.anchor0X, c.anchor0Y)
            first = false
        }
        path.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
    }
    path.close()
    return path
}

/**
 * Indeterminate loading: one shape that slowly turns and morphs into the next on a spring, as in Material 3
 * Expressive. Replaces the thin spinner wherever a whole screen or list is loading.
 */
@Composable
fun StashLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val shapes = StashLoadingShapes
    val morphs = remember(shapes) { shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) } }
    var step by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val still = LocalInspectionMode.current
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 200f, visibilityThreshold = 0.001f))
            kotlinx.coroutines.delay(MorphStepMs / 3)
            step = (step + 1) % morphs.size
        }
    }
    val spin by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 4800, easing = LinearEasing)),
        label = "spin",
    )
    val path = remember { Path() }
    Canvas(
        modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val radius = this.size.minDimension / 2f * 0.86f
        val p = progress.value.coerceIn(0f, 1.05f)
        // Each morph also turns the shape a quarter, so the change reads as one motion.
        val angle = spin + (step + p.coerceAtMost(1f)) * 90f
        morphs[step].toComposePath(p.coerceAtMost(1f), path)
        translate(center.x, center.y) {
            rotate(angle, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                scale(radius, radius, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    drawPath(path, color)
                }
            }
        }
    }
}

/** A loading indicator centred in the space it gets, for full-screen and list loading states. */
@Composable
fun StashLoadingBox(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Box(modifier, contentAlignment = Alignment.Center) { StashLoadingIndicator(size = size) }
}

/* ---------------------------------------------------------------------------------------------------------------
 * Floating toolbar
 * ------------------------------------------------------------------------------------------------------------- */

/** How floating toolbars come and go: up from the bottom edge with a little scale, settling on a spring. */
val StashFloatingToolbarEnter: EnterTransition =
    slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } +
        scaleIn(spring(dampingRatio = 0.8f, stiffness = 380f), initialScale = 0.9f) +
        fadeIn(spring(stiffness = 1600f))
val StashFloatingToolbarExit: ExitTransition =
    slideOutVertically(spring(stiffness = 800f)) { it / 2 } +
        scaleOut(spring(stiffness = 800f), targetScale = 0.9f) +
        fadeOut(spring(stiffness = 3800f))

/**
 * A pill that floats above the content (Google Photos style): compact, centred, with its own shadow.
 * [onMedia] is the dark glass variant for the photo viewer.
 */
@Composable
fun StashFloatingToolbar(
    modifier: Modifier = Modifier,
    onMedia: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = if (onMedia) StashColors.Scrim else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (onMedia) Color.White else MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (onMedia) 0.dp else 3.dp,
        shadowElevation = 6.dp,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

/** [StashFloatingToolbar] that springs in and out with [visible]. */
@Composable
fun StashAnimatedFloatingToolbar(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onMedia: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    AnimatedVisibility(visible = visible, modifier = modifier, enter = StashFloatingToolbarEnter, exit = StashFloatingToolbarExit) {
        StashFloatingToolbar(onMedia = onMedia, content = content)
    }
}

/* ---------------------------------------------------------------------------------------------------------------
 * Date pill
 * ------------------------------------------------------------------------------------------------------------- */

/** While scrolling through photos: where you are in time ("März 2026"), fades away once you stop. */
@Composable
fun StashDatePill(label: String?, visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible && !label.isNullOrBlank(),
        modifier = modifier,
        enter = fadeIn(spring(stiffness = 1600f)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 800f), initialScale = 0.85f),
        exit = fadeOut(spring(stiffness = 800f)) + scaleOut(spring(stiffness = 800f), targetScale = 0.9f),
    ) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 4.dp,
        ) {
            Text(
                label.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}
