package gomeng.dev.stashplayer.feature.player

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Delete
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.ItemPerformer
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashItemEditing
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionVisualState
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashAlpha
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChip
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChipModel
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressScale
import gomeng.dev.stashplayer.core.ui.i18n.stashString

/** The actions that stay on the watch page; everything else lives in the More sheet. */
internal val WatchPagePrimaryActions = listOf(
    PlayerExpandedStashAction.Favorite,
    PlayerExpandedStashAction.Queue,
)

/** Splits the row items into the three visible actions and the ones for More (rating has its own row). */
internal fun splitWatchPageActions(
    items: List<PlayerExpandedStashActionRowItem>,
): Pair<List<PlayerExpandedStashActionRowItem>, List<PlayerExpandedStashActionRowItem>> {
    val primary = WatchPagePrimaryActions.mapNotNull { action -> items.firstOrNull { it.action == action } }
    // Rating and O sit together in their own row.
    val more = items.filter {
        it.action !in WatchPagePrimaryActions && it.action != PlayerExpandedStashAction.Rating && it.action != PlayerExpandedStashAction.OCounter &&
            it.action != PlayerExpandedStashAction.WatchLater // "Watch later" was dropped in 1.6
    }
    return primary to more
}

/** Meta line under the title: studio · date · resolution · length; the rating has its own stars. */
internal fun watchPageMetaLine(badges: List<String>): String? =
    badges.filterNot { it.trim().startsWith("★") }.map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString(" · ").takeIf { it.isNotEmpty() }

/** Who is in the scene, with Identify as the last avatar when Stash Sense is installed. */
@Composable
internal fun WatchPagePerformersRow(
    sceneId: String,
    profile: StashServerProfile?,
    reloadKey: Int,
    identifyAvailable: Boolean,
    onOpenPerformer: (String) -> Unit,
    onIdentify: () -> Unit,
) {
    var performers by remember(sceneId) { mutableStateOf<List<ItemPerformer>?>(null) }
    val repository = gomeng.dev.stashplayer.core.data.rememberStashRepository()
    LaunchedEffect(sceneId, profile, reloadKey) {
        val activeProfile = profile ?: return@LaunchedEffect
        if (reloadKey > 0) repository.invalidatePerformers(activeProfile, EditableKind.Scene, sceneId)
        performers = runCatching {
            repository.performersOf(activeProfile, EditableKind.Scene, sceneId)
        }.getOrNull() ?: performers
    }
    val list = performers.orEmpty()
    if (list.isEmpty() && !identifyAvailable) return
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(list, key = { it.id }) { performer ->
            PerformerAvatar(
                label = performer.name,
                onClick = { onOpenPerformer(performer.id) },
            ) {
                val model = rememberStashThumbnailModel(performer.imageUrl, profile)
                AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        if (identifyAvailable) {
            item(key = "identify") {
                PerformerAvatar(
                    label = stashString(R.string.identify_action),
                    onClick = onIdentify,
                    dashed = true,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun PerformerAvatar(
    label: String,
    onClick: () -> Unit,
    dashed: Boolean = false,
    image: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(64.dp)
            .stashPressScale(interaction)
            .clip(RoundedCornerShape(StashRadius.Tile))
            .stashClickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(
                    if (dashed) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape) else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) { image() }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (dashed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Favorite, Later, Queue and More as four equal icon buttons with a short label. */
@Composable
internal fun WatchPageActionBar(
    primary: List<PlayerExpandedStashActionRowItem>,
    onAction: (PlayerExpandedStashAction) -> Unit,
    onMore: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        primary.forEach { item ->
            WatchPageActionButton(
                icon = item.action.watchPageIcon(item.visualState),
                label = item.action.shortLabel(item),
                contentDescription = item.contentDescription,
                active = item.visualState == PlayerExpandedStashActionVisualState.Active,
                enabled = item.enabled,
                modifier = Modifier.weight(1f),
                onClick = { onAction(item.action) },
            )
        }
        WatchPageActionButton(
            icon = Icons.Outlined.MoreHoriz,
            label = stashString(R.string.watch_more),
            contentDescription = stashString(R.string.watch_more_description),
            active = false,
            enabled = true,
            modifier = Modifier.weight(1f),
            onClick = onMore,
        )
    }
}

@Composable
private fun PlayerExpandedStashAction.shortLabel(item: PlayerExpandedStashActionRowItem): String = when (this) {
    PlayerExpandedStashAction.Favorite -> stashString(R.string.watch_favorite)
    PlayerExpandedStashAction.WatchLater -> stashString(R.string.watch_later)
    PlayerExpandedStashAction.Queue -> stashString(R.string.watch_queue)
    else -> item.label
}

@Composable
private fun WatchPageActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val haptics = rememberStashHaptics()
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(StashRadius.M)
    val alpha = if (enabled) 1f else StashAlpha.DisabledContent
    val tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .stashPressScale(interaction)
            .clip(shape)
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer)
            .stashClickable(interactionSource = interaction, enabled = enabled, role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = tint.copy(alpha = alpha), modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Everything that isn't used every time: Stash tag, edit, identify, details. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WatchPageMoreSheet(
    items: List<PlayerExpandedStashActionRowItem>,
    onAction: (PlayerExpandedStashAction) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {

            items.forEach { item ->
                val active = item.visualState == PlayerExpandedStashActionVisualState.Active
                ListItem(
                    headlineContent = { Text(item.label) },
                    supportingContent = item.valueLabel?.let { value -> { Text(value) } },
                    leadingContent = {
                        Icon(
                            item.action.watchPageIcon(item.visualState),
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .stashClickable(enabled = item.enabled, role = Role.Button) {
                            onDismiss()
                            onAction(item.action)
                        }
                        .semantics { contentDescription = item.contentDescription },
                )
            }
        }
            onDelete?.let { delete ->
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ListItem(
                    headlineContent = { Text(stashString(R.string.delete_action), color = MaterialTheme.colorScheme.error) },
                    leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.stashClickable { onDismiss(); delete() },
                )
            }
    }
}

/** Tags on one line; "+N" shows the rest. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WatchPageTagLine(labels: List<String>) {
    if (labels.isEmpty()) return
    var expanded by remember(labels) { mutableStateOf(false) }
    // Collapsed: as many tags as roughly fit one line, then "+N". Decided up front (no layout measuring in
    // composition, which crashed on videos with many tags).
    val shown = if (expanded) labels.size else watchPageTagsOnOneLine(labels)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
        verticalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
    ) {
        labels.take(shown).forEach { StashTagChip(tag = StashTagChipModel(label = it)) }
        val hidden = labels.size - shown
        if (hidden > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .stashClickable(role = Role.Button) { expanded = true }
                    .semantics { contentDescription = "+$hidden" },
            ) {
                StashTagChip(tag = StashTagChipModel(label = "+$hidden"))
            }
        }
    }
}

/** How many tags fit one phone-width line: by text length (chip padding counted), at least one. */
internal fun watchPageTagsOnOneLine(labels: List<String>, budget: Int = 36): Int {
    var used = 0
    labels.forEachIndexed { index, label ->
        used += label.length + 4
        if (used > budget) return maxOf(1, index)
    }
    return labels.size
}
