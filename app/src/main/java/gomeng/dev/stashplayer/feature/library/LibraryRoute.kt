package gomeng.dev.stashplayer.feature.library

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.model.SceneCardModel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.designsystem.StashListGroup
import gomeng.dev.stashplayer.core.ui.designsystem.StashListRow
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpace
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashTopBar
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressScale
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.settings.SettingsListCopy
import gomeng.dev.stashplayer.feature.settings.SettingsSection
import gomeng.dev.stashplayer.feature.review.rememberPerformerReviewPending

/**
 * The "You" tab: who you're connected as, favorites and history, your lists, the tools (performer review, server
 * tasks) and every settings section as plain grouped rows.
 */
@Composable
fun LibraryRoute(
    isFoldLikeLayout: Boolean,
    hasAvailableUpdate: Boolean,
    stashBaseUrl: String?,
    onOpenQueue: () -> Unit,
    onOpenSettingsSection: (String) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenReview: () -> Unit = {},
    onOpenScene: (sceneId: String, scenes: List<SceneCardModel>) -> Unit = { _, _ -> },
) {
    val viewModel: LibraryViewModel = hiltViewModel()
    val profile by viewModel.profile.collectAsState()
    val queueScenes by viewModel.queueScenes.collectAsState()
    val favoriteScenes by viewModel.favoriteScenes.collectAsState()
    val historyScenes by viewModel.historyScenes.collectAsState()
    val horizontalPadding = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact

    Column(modifier = Modifier.fillMaxSize()) {
        StashTopBar(title = stashString(R.string.library_you_title))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding)
                .padding(top = StashSpace.S, bottom = StashSpacing.BottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(StashSpace.XL),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(StashSpace.L)) {
                Box(
                    modifier = Modifier.size(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        profile?.name?.trim()?.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile?.name.orEmpty().ifBlank { stashString(R.string.app_name) }, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = profile?.baseUrl?.removePrefix("https://")?.removePrefix("http://")?.trimEnd('/')
                            ?: stashString(R.string.library_not_connected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Favorites (a Stash group, on every device) and what you watched last, right here; "All" opens the lists.
            LibraryShelf(
                title = stashString(R.string.library_favorites_title),
                scenes = favoriteScenes,
                serverProfile = profile,
                emptyText = stashString(R.string.library_favorites_empty),
                onOpenAll = onOpenQueue,
                onOpenScene = { scene -> onOpenScene(scene.id, favoriteScenes) },
            )
            LibraryShelf(
                title = stashString(R.string.library_history_title),
                scenes = historyScenes,
                serverProfile = profile,
                emptyText = stashString(R.string.library_history_empty),
                onOpenAll = onOpenQueue,
                onOpenScene = { scene -> onOpenScene(scene.id, historyScenes) },
            )

            StashListGroup {
                StashListRow(
                    title = stashString(R.string.library_queue_title),
                    supporting = stashString(R.string.library_item_count, queueScenes.size),
                    icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    onClick = onOpenQueue,
                )
                StashListRow(
                    title = stashString(R.string.downloads_title),
                    supporting = stashString(R.string.downloads_library_subtitle),
                    icon = Icons.Outlined.Download,
                    showDivider = false,
                    onClick = onOpenDownloads,
                )
            }

            // Tools: the review only when the review service answers on this server (as on the performer list).
            val reviewPending = rememberPerformerReviewPending(stashBaseUrl)
            StashListGroup(title = stashString(R.string.library_tools_title)) {
                if (reviewPending != null) {
                    StashListRow(
                        title = stashString(R.string.review_banner_open),
                        supporting = when {
                            reviewPending < 0 -> stashString(R.string.review_banner_connect)
                            reviewPending == 0 -> stashString(R.string.review_banner_none)
                            else -> androidx.compose.ui.res.pluralStringResource(R.plurals.review_banner_count, reviewPending, reviewPending)
                        },
                        icon = Icons.Outlined.Face,
                        showBadge = reviewPending > 0,
                        onClick = onOpenReview,
                    )
                }
                StashListRow(
                    title = stringResource(SettingsSection.Tasks.title),
                    supporting = stringResource(SettingsSection.Tasks.description),
                    icon = Icons.Outlined.Dns,
                    showDivider = false,
                    onClick = { onOpenSettingsSection(SettingsSection.Tasks.route) },
                )
            }

            StashListGroup(title = stashString(R.string.navigation_settings_label)) {
                val sections = SettingsListCopy.sections.filter { it != SettingsSection.Tasks }
                sections.forEachIndexed { index, section ->
                    StashListRow(
                        title = stringResource(section.title),
                        supporting = stringResource(section.description),
                        showBadge = hasAvailableUpdate && section == SettingsSection.Support,
                        showDivider = index != sections.lastIndex,
                        onClick = { onOpenSettingsSection(section.route) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(StashRadius.M),
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = interaction,
        modifier = modifier.height(96.dp).stashPressScale(interaction),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** A titled row of video thumbnails with "All"; tapping one plays it with the rest of the row as queue. */
@Composable
private fun LibraryShelf(
    title: String,
    scenes: List<SceneCardModel>,
    serverProfile: gomeng.dev.stashplayer.core.network.StashServerProfile?,
    emptyText: String,
    onOpenAll: () -> Unit,
    onOpenScene: (SceneCardModel) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(StashSpace.S)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (scenes.isNotEmpty()) {
                androidx.compose.material3.TextButton(onClick = onOpenAll) {
                    Text(stashString(R.string.library_see_all, scenes.size))
                }
            }
        }
        if (scenes.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(StashSpace.S)) {
                items(scenes.take(20).size) { index ->
                    val scene = scenes[index]
                    Column(
                        modifier = Modifier.width(156.dp).stashPressable { onOpenScene(scene) },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(StashRadius.Tile))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            coil3.compose.AsyncImage(
                                model = gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile),
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(scene.title, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
