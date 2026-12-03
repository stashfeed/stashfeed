package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashSceneMarker
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.currentAt
import gomeng.dev.stashplayer.core.network.sceneMarkers
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel

/** The current scene's markers and how to jump to one; provided by the player for its overlay and watch page. */
data class PlayerMarkersState(
    val markers: List<StashSceneMarker> = emptyList(),
    val profile: StashServerProfile? = null,
    val positionMs: Long = 0L,
    val onSeekTo: (Long) -> Unit = {},
)

val LocalPlayerMarkers = compositionLocalOf { PlayerMarkersState() }

@Composable
fun rememberSceneMarkers(sceneId: String, profile: StashServerProfile?): List<StashSceneMarker> {
    val repository = gomeng.dev.stashplayer.core.data.rememberStashRepository()
    var markers by remember(sceneId) { mutableStateOf<List<StashSceneMarker>>(emptyList()) }
    LaunchedEffect(sceneId, profile) {
        val active = profile ?: return@LaunchedEffect
        markers = runCatching { repository.sceneMarkers(active, sceneId) }.getOrDefault(emptyList())
    }
    return markers
}

/** Markers as small cards (screenshot, title, time); the one playing now is outlined. Tap jumps there. */
@Composable
fun PlayerMarkersStrip(
    state: PlayerMarkersState,
    onDark: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    compact: Boolean = false,
) {
    if (state.markers.isEmpty()) return
    val current = state.markers.currentAt(state.positionMs)
    val listState = rememberLazyListState()
    LaunchedEffect(current?.id) {
        val index = state.markers.indexOfFirst { it.id == current?.id }
        if (index >= 0) listState.animateScrollToItem(index)
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.markers, key = { it.id }) { marker ->
            MarkerCard(marker, state.profile, active = marker.id == current?.id, onDark = onDark, compact = compact) { state.onSeekTo(marker.positionMs) }
        }
    }
}

@Composable
private fun MarkerCard(
    marker: StashSceneMarker,
    profile: StashServerProfile?,
    active: Boolean,
    onDark: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val width = if (compact) 92.dp else 116.dp
    val height = if (compact) 52.dp else 65.dp
    val shape = RoundedCornerShape(StashRadius.Tile)
    val accent = MaterialTheme.colorScheme.primary
    val textColor = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface
    Column(
        Modifier
            .stashPressable(role = Role.Button, onClick = onClick)
            .width(width)
            .clip(shape)
            ,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .size(width = width, height = height)
                .clip(shape)
                .background(if (onDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(if (active) Modifier.border(2.dp, accent, shape) else Modifier),
        ) {
            val model = rememberStashThumbnailModel(marker.screenshotUrl, profile)
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Text(
                formatMarkerTime(marker.positionMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .padding(4.dp)
                    .background(StashColors.Scrim, RoundedCornerShape(StashRadius.XS))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        Text(
            marker.title.ifBlank { formatMarkerTime(marker.positionMs) },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) accent else textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
        )
    }
}

fun formatMarkerTime(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000L
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
