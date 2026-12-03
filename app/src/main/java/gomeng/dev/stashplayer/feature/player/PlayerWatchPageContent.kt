package gomeng.dev.stashplayer.feature.player

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import gomeng.dev.stashplayer.core.model.StashSceneDeleteOptions
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.ui.components.StashDeleteKind
import gomeng.dev.stashplayer.core.ui.components.StashDeleteDialog
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.ui.res.pluralStringResource
import gomeng.dev.stashplayer.feature.edit.QuickIdentifySheet
import gomeng.dev.stashplayer.feature.edit.IdentifyTarget
import gomeng.dev.stashplayer.core.network.EditableKind
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosLayoutContext
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.PlayerDebugInfoUiState
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionVisualState
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragRelease
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragSession
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.PlayerPresentationGestureMode
import gomeng.dev.stashplayer.core.player.PlayerPresentationGestureStartArea
import gomeng.dev.stashplayer.core.player.PlayerPresentationMode
import gomeng.dev.stashplayer.core.player.SceneWatchPageContentState
import gomeng.dev.stashplayer.core.player.SceneWatchPageSection
import gomeng.dev.stashplayer.core.player.buildPlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.dragBy
import gomeng.dev.stashplayer.core.player.playerLockedTouchHint
import gomeng.dev.stashplayer.core.player.release
import gomeng.dev.stashplayer.core.player.startPlayerPresentationDragSession
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.designsystem.StashAlpha
import gomeng.dev.stashplayer.core.ui.components.SimilarVideosSection
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadge
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadgeModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashSurfaceRole
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChip
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChipModel
import gomeng.dev.stashplayer.core.ui.designsystem.stashSurfaceTreatment
import gomeng.dev.stashplayer.core.ui.designsystem.toStashSurfaceThemeColor
import gomeng.dev.stashplayer.R
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressScale
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import gomeng.dev.stashplayer.core.ui.i18n.stashString

@Composable
fun PlayerWatchPageContent(
    state: SceneWatchPageContentState,
    actionItems: List<PlayerExpandedStashActionRowItem>,
    debugEntry: PlayerExpandedStashActionRowItem,
    debugInfoUiState: PlayerDebugInfoUiState,
    ratingStep: Int,
    ratingMessage: String?,
    ratingUpdating: Boolean,
    sceneId: String,
    similarRecommendations: List<SimilarSceneRecommendation>,
    similarRecommendationsLoading: Boolean,
    similarRecommendationsError: String?,
    similarRecommendationsSource: SimilarVideosRecommendationSource,
    queuedSceneIds: Set<String>,
    serverProfile: StashServerProfile?,
    onSelectRatingStep: (Int) -> Unit,
    onAddCurrentSceneToQueue: () -> Unit,
    onIncrementOCounter: () -> Unit,
    onOpenStashTag: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onEdit: () -> Unit,
    onIdentify: () -> Unit,
    onOpenPerformer: (String) -> Unit,
    onSceneDeleted: () -> Unit = {},
    onPlaySimilarScene: (String) -> Unit,
    onAddSimilarSceneToQueue: (String) -> Unit,
    onRetrySimilarRecommendations: () -> Unit,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onGestureHudText: (String?) -> Unit,
    presentationGestureLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    val deleteScope = rememberCoroutineScope()
    var identifyOpen by remember { mutableStateOf(false) }
    var performersReload by remember { mutableIntStateOf(0) }
    val identifyAvailable = actionItems.any { it.action == PlayerExpandedStashAction.Identify }
    val (primaryActions, moreActions) = remember(actionItems, debugEntry) { splitWatchPageActions(actionItems + debugEntry) }
    val startIdentify = { if (serverProfile != null) identifyOpen = true else onIdentify() }
    val runAction: (PlayerExpandedStashAction) -> Unit = { action ->
        when (action) {
            PlayerExpandedStashAction.Favorite -> onToggleFavorite()
            PlayerExpandedStashAction.WatchLater -> onToggleWatchLater()
            PlayerExpandedStashAction.Queue -> onAddCurrentSceneToQueue()
            PlayerExpandedStashAction.StashTag -> onOpenStashTag()
            PlayerExpandedStashAction.OCounter -> onIncrementOCounter()
            PlayerExpandedStashAction.MoreDetails -> detailsDialogOpen = true
            PlayerExpandedStashAction.Rating -> Unit
            PlayerExpandedStashAction.Edit -> onEdit()
            PlayerExpandedStashAction.Identify -> startIdentify()
        }
    }
    var ratingControlsInteracting by remember { mutableStateOf(false) }
    var contentContainerHeightPx by remember { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()
    val latestContentScrolledToTop by rememberUpdatedState(scrollState.value == 0)
    val latestRatingControlsInteracting by rememberUpdatedState(ratingControlsInteracting)
    val latestContentContainerHeightPx by rememberUpdatedState(contentContainerHeightPx)
    val latestOnPresentationDragUpdate by rememberUpdatedState(onPresentationDragUpdate)
    val latestOnPresentationDragRelease by rememberUpdatedState(onPresentationDragRelease)
    val latestOnGestureHudText by rememberUpdatedState(onGestureHudText)
    val latestPresentationGestureLocked by rememberUpdatedState(presentationGestureLocked)
    val surfaceTreatment = stashSurfaceTreatment(StashSurfaceRole.ElevatedCard)
    Surface(
        modifier = Modifier
            .then(modifier)
            .fillMaxWidth()
            .onSizeChanged { size -> contentContainerHeightPx = size.height.toFloat() }
            .navigationBarsPadding(),
        color = surfaceTreatment.containerRole.toStashSurfaceThemeColor().copy(alpha = surfaceTreatment.containerAlpha),
        contentColor = surfaceTreatment.contentRole.toStashSurfaceThemeColor(),
        tonalElevation = surfaceTreatment.tonalElevationDp.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(
                    state = scrollState,
                    enabled = !ratingControlsInteracting,
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            state.sectionOrder.forEach { section ->
                when (section) {
                    SceneWatchPageSection.SceneHeader -> PlayerWatchPageHeader(
                        title = state.title,
                        metaLine = watchPageMetaLine(state.metadataBadges),
                        performers = {
                            WatchPagePerformersRow(
                                sceneId = sceneId,
                                profile = serverProfile,
                                reloadKey = performersReload,
                                identifyAvailable = identifyAvailable,
                                onOpenPerformer = onOpenPerformer,
                                onIdentify = startIdentify,
                            )
                        },
                        modifier = Modifier.watchPageContentPullToFullscreenGesture(
                            contentScrolledToTop = { latestContentScrolledToTop },
                            locked = { latestPresentationGestureLocked },
                            blocked = { latestRatingControlsInteracting },
                            containerHeightPx = { latestContentContainerHeightPx },
                            onPresentationDragUpdate = latestOnPresentationDragUpdate,
                            onPresentationDragRelease = latestOnPresentationDragRelease,
                            onHudText = latestOnGestureHudText,
                        ),
                    )
                    SceneWatchPageSection.ActionRow -> WatchPageActionBar(
                        primary = primaryActions,
                        onAction = runAction,
                        onMore = { moreOpen = true },
                    )
                    SceneWatchPageSection.RatingControls -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            PlayerRatingControls(
                                ratingStep = ratingStep,
                                ratingMessage = ratingMessage,
                                ratingUpdating = ratingUpdating,
                                onSelectRatingStep = onSelectRatingStep,
                                onRatingInteractionStart = { ratingControlsInteracting = true },
                                onRatingInteractionEnd = { ratingControlsInteracting = false },
                            )
                        }
                        actionItems.firstOrNull { it.action == PlayerExpandedStashAction.OCounter }?.let { oItem ->
                            PlayerWatchPageActionChip(item = oItem, onClick = onIncrementOCounter)
                        }
                    }
                    // Folded into the meta line under the title.
                    SceneWatchPageSection.MetadataBadges -> Unit
                    SceneWatchPageSection.Tags -> {
                        WatchPageTagLine(labels = state.tagLabels)
                        val markers = LocalPlayerMarkers.current
                        if (markers.markers.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    pluralStringResource(R.plurals.watch_markers, markers.markers.size, markers.markers.size),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                PlayerMarkersStrip(state = markers, onDark = false)
                            }
                        }
                    }
                    SceneWatchPageSection.SimilarScenes -> {
                        SimilarVideosSection(
                            currentSceneId = sceneId,
                            recommendations = similarRecommendations,
                            isLoading = similarRecommendationsLoading,
                            errorMessage = similarRecommendationsError,
                            onPlayScene = onPlaySimilarScene,
                            onAddToQueue = onAddSimilarSceneToQueue,
                            onRetry = onRetrySimilarRecommendations,
                            recommendationSource = similarRecommendationsSource,
                            layoutContext = SimilarVideosLayoutContext.WatchPage,
                            queuedSceneIds = queuedSceneIds,
                            serverProfile = serverProfile,
                        )
                    }
                }
            }
        }
    }
    if (moreOpen) {
        WatchPageMoreSheet(
            items = moreActions,
            onAction = runAction,
            onDismiss = { moreOpen = false },
            onDelete = if (serverProfile != null) ({ deleteOpen = true }) else null,
        )
    }
    if (deleteOpen && serverProfile != null) {
        StashDeleteDialog(
            kind = StashDeleteKind.Scene,
            count = 1,
            onDismiss = { deleteOpen = false },
            onDelete = { deleteFile ->
                deleteOpen = false
                deleteScope.launch {
                    runCatching {
                        StashGraphQlClient(serverProfile).deleteScenes(listOf(sceneId), StashSceneDeleteOptions(deleteFile = deleteFile, deleteGenerated = true))
                    }.onSuccess { result ->
                        if (sceneId in result.deletedSceneIds) onSceneDeleted() else deleteError = result.failedSceneIds[sceneId] ?: "Delete failed"
                    }.onFailure { deleteError = it.message }
                }
            },
        )
    }
    deleteError?.let { message ->
        AlertDialog(
            onDismissRequest = { deleteError = null },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { deleteError = null }) { Text(stashString(R.string.review_cancel)) } },
        )
    }
    if (identifyOpen && serverProfile != null) {
        QuickIdentifySheet(
            target = IdentifyTarget(EditableKind.Scene, sceneId),
            profile = serverProfile,
            onChanged = { performersReload += 1 },
            onDismiss = { identifyOpen = false },
        )
    }
    if (detailsDialogOpen) {
        PlayerWatchPageDebugInfoDialog(
            state = debugInfoUiState,
            onDismiss = { detailsDialogOpen = false },
        )
    }
}

private fun Modifier.watchPageContentPullToFullscreenGesture(
    contentScrolledToTop: () -> Boolean,
    locked: () -> Boolean,
    blocked: () -> Boolean,
    containerHeightPx: () -> Float,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onHudText: (String?) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        if (blocked()) return@awaitEachGesture
        awaitWatchPageContentPullGesture(
            down = firstDown,
            contentScrolledToTop = contentScrolledToTop,
            locked = locked,
            blocked = blocked,
            containerHeight = containerHeightPx().takeIf { it > 0f } ?: size.height.toFloat(),
            onPresentationDragUpdate = onPresentationDragUpdate,
            onPresentationDragRelease = onPresentationDragRelease,
            onHudText = onHudText,
            width = size.width.toFloat(),
        )
    }
}

private suspend fun AwaitPointerEventScope.awaitWatchPageContentPullGesture(
    down: PointerInputChange,
    contentScrolledToTop: () -> Boolean,
    locked: () -> Boolean,
    blocked: () -> Boolean,
    containerHeight: Float,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onHudText: (String?) -> Unit,
    width: Float,
) {
    var presentationSession: PlayerPresentationDragSession? = startPlayerPresentationDragSession(
        currentMode = PlayerPresentationMode.WatchPage,
        startArea = PlayerPresentationGestureStartArea.WatchPageContent,
        startXPx = down.position.x,
        widthPx = width,
        containerHeightPx = containerHeight,
        uptimeMs = down.uptimeMillis,
    )
    var latestPosition = down.position
    try {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
                ?: event.changes.firstOrNull { it.pressed }
                ?: return
            if (blocked()) {
                return
            }
            if (!change.pressed) {
                val activeSession = presentationSession?.takeIf { it.isPresentationActive }
                if (activeSession != null) {
                    onPresentationDragRelease(activeSession.release())
                    presentationSession = null
                }
                return
            }
            val dragAmount = change.position - latestPosition
            latestPosition = change.position
            if (dragAmount == Offset.Zero) continue
            presentationSession = presentationSession?.dragBy(
                deltaX = dragAmount.x,
                deltaY = dragAmount.y,
                uptimeMs = change.uptimeMillis,
                locked = locked(),
                contentScrolledToTop = contentScrolledToTop(),
            )
            when (val gestureMode = presentationSession?.gestureMode ?: PlayerPresentationGestureMode.None) {
                PlayerPresentationGestureMode.EnterFullscreen -> {
                    presentationSession
                        ?.let(::buildPlayerPresentationDragUpdate)
                        ?.let(onPresentationDragUpdate)
                    change.consume()
                }
                PlayerPresentationGestureMode.Locked -> {
                    onHudText(playerLockedTouchHint())
                    change.consume()
                }
                PlayerPresentationGestureMode.None,
                PlayerPresentationGestureMode.ExitFullscreen,
                PlayerPresentationGestureMode.ReservedPlaybackGesture -> Unit
            }
        }
    } finally {
        presentationSession?.takeIf { it.isPresentationActive }?.let { session ->
            onPresentationDragRelease(session.release())
        }
    }
}

@Composable
private fun PlayerWatchPageHeader(
    title: String,
    metaLine: String?,
    performers: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        (metaLine ?: PlayerWatchPageController.sceneWatchPageHeaderSubtitle())?.let { subtitle ->
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.padding(top = 8.dp)) { performers() }
    }
}

@Composable
private fun PlayerWatchPageActionChip(
    item: PlayerExpandedStashActionRowItem,
    onClick: () -> Unit,
) {
    // One accent: an action only gets color while it is on (favorite, in the queue, …); the rest stays neutral.
    val accentColor = if (item.visualState == PlayerExpandedStashActionVisualState.Active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val shape = RoundedCornerShape(percent = 50)
    val containerColor = when (item.visualState) {
        PlayerExpandedStashActionVisualState.Active -> accentColor.copy(alpha = 0.20f)
        PlayerExpandedStashActionVisualState.Disabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        PlayerExpandedStashActionVisualState.Loading -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        PlayerExpandedStashActionVisualState.Error -> StashColors.Error.copy(alpha = 0.18f)
        // Tonal pills like everywhere else; only an active state gets a colored edge.
        PlayerExpandedStashActionVisualState.Inactive -> MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = when (item.visualState) {
        PlayerExpandedStashActionVisualState.Active -> accentColor.copy(alpha = 0.56f)
        PlayerExpandedStashActionVisualState.Loading -> MaterialTheme.colorScheme.primary.copy(alpha = 0.44f)
        PlayerExpandedStashActionVisualState.Error -> StashColors.Error.copy(alpha = 0.48f)
        else -> Color.Transparent
    }
    val contentAlpha = if (item.enabled) 1f else StashAlpha.DisabledContent
    val haptics = rememberStashHaptics()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .stashPressScale(interaction)
            .clip(shape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .stashClickable(interactionSource = interaction, enabled = item.enabled) {
                haptics.tick()
                onClick()
            }
            .semantics { contentDescription = item.contentDescription }
            .padding(horizontal = 13.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.action.watchPageIcon(item.visualState),
            contentDescription = null,
            tint = accentColor.copy(alpha = contentAlpha),
        )
        Text(
            text = item.label,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        item.valueLabel?.let { value ->
            Text(
                text = value,
                color = accentColor.copy(alpha = contentAlpha),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

internal fun PlayerExpandedStashAction.watchPageIcon(
    visualState: PlayerExpandedStashActionVisualState,
): ImageVector = when (this) {
    PlayerExpandedStashAction.Queue -> Icons.AutoMirrored.Outlined.PlaylistAdd
    PlayerExpandedStashAction.Favorite -> if (visualState == PlayerExpandedStashActionVisualState.Active) {
        Icons.Outlined.Favorite
    } else {
        Icons.Outlined.FavoriteBorder
    }
    PlayerExpandedStashAction.WatchLater -> Icons.Outlined.Bookmarks
    PlayerExpandedStashAction.StashTag -> Icons.Outlined.LocalOffer
    PlayerExpandedStashAction.OCounter -> Icons.Outlined.Whatshot
    PlayerExpandedStashAction.MoreDetails -> Icons.Outlined.Info
    PlayerExpandedStashAction.Rating -> Icons.Outlined.Star
    PlayerExpandedStashAction.Edit -> Icons.Outlined.Edit
    PlayerExpandedStashAction.Identify -> Icons.Outlined.Face
}

@Composable
private fun PlayerWatchPageDebugInfoDialog(
    state: PlayerDebugInfoUiState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = state.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.rows.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = row.value,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = state.dismissLabel)
            }
        },
    )
}
