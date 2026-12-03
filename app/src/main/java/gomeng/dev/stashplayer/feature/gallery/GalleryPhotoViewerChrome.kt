package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashHaptic
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.ItemPerformer
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashItemEditing
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel

private val ChromeScrim = StashColors.Scrim

/** Back, title and position, and one ⋮ menu for everything else. */
@Composable
internal fun PhotoViewerTopBar(
    title: String?,
    indexLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    menu: @Composable (close: () -> Unit) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ChromeScrim)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.gallery_photo_viewer_close_content_description),
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(indexLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.gallery_photo_viewer_more_tools_content_description),
                    tint = Color.White,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                menu { menuOpen = false }
            }
        }
    }
}

/**
 * Floating card at the bottom: who is in the photo (with Identify), then stars and the O counter.
 * Tapping O adds one; holding it offers −1 and reset.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PhotoViewerBottomBar(
    imageId: String?,
    profile: StashServerProfile?,
    performersReloadKey: Int,
    identifyAvailable: Boolean,
    oCount: Int,
    oEnabled: Boolean,
    onIdentify: () -> Unit,
    onAddO: () -> Unit,
    onOMenu: () -> Unit,
    modifier: Modifier = Modifier,
    rating: @Composable () -> Unit,
) {
    var performers by remember(imageId) { mutableStateOf<List<ItemPerformer>>(emptyList()) }
    val repository = gomeng.dev.stashplayer.core.data.rememberStashRepository()
    LaunchedEffect(imageId, profile, performersReloadKey) {
        val activeProfile = profile ?: return@LaunchedEffect
        val id = imageId ?: return@LaunchedEffect
        runCatching {
            if (performersReloadKey > 0) repository.invalidatePerformers(activeProfile, EditableKind.Image, id)
            repository.performersOf(activeProfile, EditableKind.Image, id)
        }
            .onSuccess { performers = it }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(StashRadius.M))
            .background(ChromeScrim)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (performers.isNotEmpty() || identifyAvailable) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(performers, key = { it.id }) { performer -> PerformerPill(performer, profile) }
                }
                if (identifyAvailable) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(percent = 50))
                            .stashClickable(onClick = onIdentify)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.identify_action), style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { rating() }
            val oLabel = stringResource(R.string.gallery_image_o_counter_label, oCount)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .stashClickable(enabled = oEnabled, haptic = StashHaptic.Tick, onLongClick = onOMenu, onClick = onAddO)
                    .semantics { contentDescription = oLabel }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Whatshot, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text(oCount.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

@Composable
private fun PerformerPill(performer: ItemPerformer, profile: StashServerProfile?) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(start = 3.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
            val model = rememberStashThumbnailModel(performer.imageUrl, profile)
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Text(performer.name, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
    }
}
