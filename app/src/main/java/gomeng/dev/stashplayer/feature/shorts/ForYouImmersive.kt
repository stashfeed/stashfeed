package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.material.icons.outlined.Face
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import gomeng.dev.stashplayer.core.ui.designsystem.StashHaptic
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.ratingStepForStashRating100
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * For You's immersive mode: only the video is left (no header, actions, info, bottom navigation or
 * system bars). Shared with the navigation host so it can hide the bottom bar.
 */
object ForYouImmersive {
    private val state = MutableStateFlow(false)
    val active: StateFlow<Boolean> = state.asStateFlow()
    fun set(value: Boolean) { state.value = value }
    fun toggle() { state.value = !state.value }
}

/** Sound on or off for the whole For You feed (kept while the app runs). */
object ForYouSound {
    private val state = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = state.asStateFlow()
    fun toggle() { state.value = !state.value }
}

/** Where a double tap landed: the outer thirds jump 10 s, the middle likes. */
enum class ForYouDoubleTap { Back, Forward, Like }

fun forYouDoubleTapAction(x: Float, width: Float): ForYouDoubleTap = when {
    width <= 0f -> ForYouDoubleTap.Like
    x / width < 0.3f -> ForYouDoubleTap.Back
    x / width > 0.7f -> ForYouDoubleTap.Forward
    else -> ForYouDoubleTap.Like
}

/** The "next" card shows in the last 5 seconds of videos longer than 15 seconds. */
fun shouldShowForYouNextPreview(positionMs: Long, durationMs: Long, hasNext: Boolean): Boolean =
    hasNext && durationMs > 15_000L && durationMs - positionMs in 0L..5_000L

/** A sideways swipe of a quarter of the width to the left opens the performer. */
fun isForYouPerformerSwipe(dragPx: Float, widthPx: Float): Boolean = widthPx > 0f && -dragPx >= widthPx * 0.25f

/** The middle of the video (40 % of its width, 30 % of its height) plays and pauses; the rest shows or hides the controls. */
fun isForYouCenterTap(x: Float, y: Float, width: Float, height: Float): Boolean {
    if (width <= 0f || height <= 0f) return true
    val fx = x / width
    val fy = y / height
    return fx in 0.30f..0.70f && fy in 0.35f..0.65f
}

@Composable
internal fun ForYouImmersiveSystemBars() = gomeng.dev.stashplayer.core.ui.designsystem.StashImmersiveSystemBars()

/** Like, O, rating, full player and More: icons on a soft disc with a short label below. */
@Composable
internal fun ForYouActionRail(
    liked: Boolean,
    oCounter: Int,
    rating100: Int?,
    onLike: () -> Unit,
    onIncrementO: () -> Unit,
    onDecrementO: () -> Unit,
    onRate: () -> Unit,
    onOpenFull: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stars = ratingStepForStashRating100(rating100) / 2f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RailAction(
            icon = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            label = null,
            description = stashString(if (liked) R.string.shorts_liked_content_description else R.string.shorts_like_content_description),
            tint = if (liked) MaterialTheme.colorScheme.primary else Color.White,
            haptic = StashHaptic.Tick,
            onClick = onLike,
        )
        RailAction(
            icon = Icons.Outlined.WaterDrop,
            label = oCounter.toString(),
            description = stashString(R.string.for_you_o_counter, oCounter),
            haptic = StashHaptic.Tick,
            onClick = onIncrementO,
            onLongClick = onDecrementO,
        )
        RailAction(
            icon = if (stars > 0f) Icons.Filled.Star else Icons.Outlined.StarBorder,
            label = if (stars > 0f) (if (stars % 1f == 0f) stars.toInt().toString() else stars.toString()) else null,
            description = stashString(R.string.for_you_rate),
            tint = if (stars > 0f) MaterialTheme.colorScheme.primary else Color.White,
            onClick = onRate,
        )
        RailAction(
            icon = Icons.Outlined.OpenInFull,
            label = null,
            description = stashString(R.string.for_you_open_full),
            onClick = onOpenFull,
        )
        RailAction(
            icon = Icons.Outlined.MoreHoriz,
            label = null,
            description = stashString(R.string.for_you_action_more),
            onClick = onMore,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RailAction(
    icon: ImageVector,
    label: String?,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color = Color.White,
    haptic: StashHaptic = StashHaptic.None,
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .stashPressable(haptic = haptic, onLongClick = onLongClick, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(46.dp).background(StashColors.ScrimSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        label?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Rarely used: not interested and delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ForYouMoreSheet(
    notInterested: Boolean,
    onNotInterested: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onIdentify: (() -> Unit)? = null,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            onIdentify?.let { identify ->
                ListItem(
                    headlineContent = { Text(stashString(R.string.identify_title_scene)) },
                    supportingContent = { Text(stashString(R.string.for_you_identify_hint)) },
                    leadingContent = { Icon(Icons.Outlined.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.stashClickable { onDismiss(); identify() },
                )
            }
            ListItem(
                headlineContent = {
                    Text(stashString(if (notInterested) R.string.shorts_not_interested_selected_content_description else R.string.shorts_not_interested_content_description))
                },
                leadingContent = {
                    Icon(
                        Icons.Outlined.ThumbDown,
                        contentDescription = null,
                        tint = if (notInterested) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.stashClickable(role = Role.Button) { onDismiss(); onNotInterested() },
            )
            ListItem(
                headlineContent = { Text(stashString(R.string.shorts_delete_content_description), color = MaterialTheme.colorScheme.error) },
                leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.stashClickable(role = Role.Button) { onDismiss(); onDelete() },
            )
        }
    }
}

/** New position while dragging along the bar: the drag moves it relative to where it started (full width = whole video). */
fun forYouScrubFraction(startFraction: Float, dragPx: Float, widthPx: Float): Float =
    if (widthPx <= 0f) startFraction.coerceIn(0f, 1f) else (startFraction + dragPx / widthPx).coerceIn(0f, 1f)

/** "1:05" or "1:02:05". */
fun formatForYouTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/**
 * Seek bar for For You: a thin line that grows while you drag. The whole strip (full width, [touchHeight]
 * tall) takes a sideways drag; a tap jumps to that spot. While dragging, the time shows above it.
 */
@Composable
internal fun ForYouScrubBar(
    fraction: Float,
    durationMs: Long,
    enabled: Boolean,
    touchHeight: androidx.compose.ui.unit.Dp,
    onScrub: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberStashHaptics()
    var dragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragFraction by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(fraction) }
    val shown = if (dragging) dragFraction else fraction
    val latestFraction by androidx.compose.runtime.rememberUpdatedState(fraction)
    val trackHeight by androidx.compose.animation.core.animateDpAsState(if (dragging) 8.dp else 4.dp, label = "track")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .then(
                if (!enabled) Modifier else Modifier
                    .pointerInput(durationMs) {
                        var start = 0f
                        var moved = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                start = latestFraction
                                moved = 0f
                                dragFraction = start
                                dragging = true
                                haptics.tick()
                            },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                moved += amount
                                dragFraction = forYouScrubFraction(start, moved, size.width.toFloat())
                                onScrub(dragFraction)
                            },
                            onDragEnd = { dragging = false; onScrubEnd(dragFraction) },
                            onDragCancel = { dragging = false; onScrubEnd(dragFraction) },
                        )
                    }
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            val target = (offset.x / size.width).coerceIn(0f, 1f)
                            onScrub(target)
                            onScrubEnd(target)
                        }
                    },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (dragging && durationMs > 0L) {
            Text(
                "${formatForYouTime((shown * durationMs).toLong())} / ${formatForYouTime(durationMs)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-56).dp)
                    .background(StashColors.Scrim, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        Box(
            Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.28f)),
        ) {
            Box(
                Modifier.fillMaxWidth(shown.coerceIn(0f, 1f)).height(trackHeight)
                    .background(if (dragging) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f)),
            )
        }
    }
}
