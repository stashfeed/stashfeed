package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import androidx.compose.ui.semantics.Role
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import gomeng.dev.stashplayer.feature.edit.QuickIdentifySheet
import gomeng.dev.stashplayer.feature.edit.IdentifyTarget
import gomeng.dev.stashplayer.core.network.EditableKind
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.model.StashSavedFilterMode
import gomeng.dev.stashplayer.core.model.StashServerSavedFilter
import gomeng.dev.stashplayer.core.model.withServerSavedFilter
import gomeng.dev.stashplayer.core.ui.components.StashBrowseHeaderScaffold
import gomeng.dev.stashplayer.core.ui.designsystem.StashMediaGridSkeleton
import gomeng.dev.stashplayer.core.ui.components.StashBrowseLayout
import gomeng.dev.stashplayer.core.ui.components.StashHeaderChip
import gomeng.dev.stashplayer.core.ui.components.StashSelectionPill
import gomeng.dev.stashplayer.core.ui.components.rememberStashCollapsingHeaderState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import gomeng.dev.stashplayer.R
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import gomeng.dev.stashplayer.core.ui.designsystem.StashTopBar
import gomeng.dev.stashplayer.core.local.LocalSavedGalleryFilter
import gomeng.dev.stashplayer.core.local.LocalSavedImageFilter
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.local.appliedFilterState
import gomeng.dev.stashplayer.core.model.ContentScalePolicy
import gomeng.dev.stashplayer.core.model.GalleryAppreciationModeState
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryFileInfoModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryImageOCounterAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoDetailLabels
import gomeng.dev.stashplayer.core.model.GalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowTrigger
import gomeng.dev.stashplayer.core.model.GalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoZoomState
import gomeng.dev.stashplayer.core.model.GallerySelectionState
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashImageFilterCategory
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashImagePage
import gomeng.dev.stashplayer.core.model.StashGalleryMediaControl
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.defaultStashDiscoveryPageSizeOptions
import gomeng.dev.stashplayer.core.model.galleryFileInfoLabels
import gomeng.dev.stashplayer.core.model.galleryImageLinkedGalleryLabels
import gomeng.dev.stashplayer.core.model.galleryImageMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryImagePerformerLabels
import gomeng.dev.stashplayer.core.model.galleryPhotoDetailRows
import gomeng.dev.stashplayer.core.model.galleryPhotoPageChangeHudBottomPaddingDp
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerChromePolicy
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerOCounterToolbarActions
import gomeng.dev.stashplayer.core.model.galleryMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerPagePolicy
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerPagerSwipeEnabled
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerPreloadImageUrls
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomOnDoubleTap
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomShouldHandleTransform
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomTransform
import gomeng.dev.stashplayer.core.model.galleryPreviewSnippet
import gomeng.dev.stashplayer.core.model.galleryRelationshipChipLabels
import gomeng.dev.stashplayer.core.model.optimisticGalleryImageOCounter
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoLinkedGalleryNavigation
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.shouldAutoHideGalleryPhotoChrome
import gomeng.dev.stashplayer.core.model.shouldRevealGalleryPhotoChromeAfterTap
import gomeng.dev.stashplayer.core.model.shouldStartGalleryImageMutation
import gomeng.dev.stashplayer.core.model.toContentScalePolicy
import gomeng.dev.stashplayer.core.model.toggleGalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.model.shouldShowGalleryPhotoPageChangeHud
import gomeng.dev.stashplayer.core.model.targetImageIndex
import gomeng.dev.stashplayer.core.model.quickSavedGalleryFilterName
import gomeng.dev.stashplayer.core.model.quickSavedImageFilterName
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentGalleryFilterAfterChange
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentImageFilterAfterChange
import gomeng.dev.stashplayer.core.model.clearStashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.clearStashImageFilterCategory
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities
import gomeng.dev.stashplayer.core.model.stashGalleryGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGalleryMediaToolbarPolicy
import gomeng.dev.stashplayer.core.model.stashGallerySortOptions
import gomeng.dev.stashplayer.core.model.stashGalleryTopLevelHeaderPolicy
import gomeng.dev.stashplayer.core.model.stashGalleryDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryImageDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridColumnCount
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridThumbnailHeightDp
import gomeng.dev.stashplayer.core.model.stashImageSortOptions
import gomeng.dev.stashplayer.core.model.switchStashGalleryBrowseMode
import gomeng.dev.stashplayer.core.network.StashSenseAvailability
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.buildStashThumbnailRequestSpec
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.ImageViewerTransportVisualPolicy
import gomeng.dev.stashplayer.core.player.PlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.PlayerRatingState
import gomeng.dev.stashplayer.core.player.buildImageViewerTransportButtonVisualStyles
import gomeng.dev.stashplayer.core.ui.components.StashEntityFilterSheet
import gomeng.dev.stashplayer.core.ui.components.StashGallerySavedFilterSheet
import gomeng.dev.stashplayer.core.ui.components.StashImageSavedFilterSheet
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashMediaCard
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadge
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadgeModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashScreenHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.stashThumbnailClip
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import gomeng.dev.stashplayer.core.ui.discovery.StashGalleryToolbar
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.player.PlayerOverlayTransportControls
import gomeng.dev.stashplayer.feature.player.PlayerRatingControls
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Compact photo grid: a square, edge-to-edge thumbnail. */
@Composable
internal fun GalleryPhotoTile(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(StashRadius.XS))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .stashClickable(onClick = onClick),
    ) {
        val model = rememberStashThumbnailModel(image.thumbnailUrl ?: image.previewUrl ?: image.imageUrl, serverProfile)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Large photo list: the whole photo in its own aspect ratio, with a short caption. */
@Composable
internal fun GalleryPhotoLargeCard(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    onClick: () -> Unit,
) {
    val ratio = if ((image.width ?: 0) > 0 && (image.height ?: 0) > 0) {
        (image.width!!.toFloat() / image.height!!).coerceIn(0.4f, 2.5f)
    } else {
        1f
    }
    Column(
        modifier = Modifier.fillMaxWidth().stashClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(StashRadius.M))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            // The full image: the thumbnail is too small for a full-width tile. Coil scales it to the tile size.
            val model = rememberStashThumbnailModel(image.imageUrl ?: image.thumbnailUrl, serverProfile)
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        val performers = image.galleryImagePerformerLabels(limit = 3)
        Text(image.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (performers.isNotEmpty()) {
            Text(
                performers.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun GalleryPhotoCard(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    thumbnailHeight: androidx.compose.ui.unit.Dp,
    onOpenLinkedGallery: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val metadata = image.galleryImageMetadataLabels(
        oCounterLabel = { count -> resources.getString(R.string.gallery_image_o_counter_label, count) },
        organizedLabel = stringResource(R.string.stash_sort_organized_label),
    )
    val performerLabels = image.galleryImagePerformerLabels(limit = 3)
    val linkedGalleryLabels = image.galleryImageLinkedGalleryLabels(limit = 3)
    StashMediaCard(
        modifier = modifier
            .fillMaxWidth()
            .stashPressable(onClick = onClick),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(thumbnailHeight)
                    .stashThumbnailClip()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val thumbnailModel = rememberStashThumbnailModel(
                    image.thumbnailUrl ?: image.previewUrl ?: image.imageUrl,
                    serverProfile,
                )
                if (thumbnailModel != null) {
                    AsyncImage(
                        model = thumbnailModel,
                        contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = image.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (performerLabels.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.gallery_image_card_performers_label,
                            performerLabels.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (linkedGalleryLabels.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.gallery_image_card_linked_galleries_label,
                            linkedGalleryLabels.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                    ) {
                        image.linkedGalleries.take(3).forEach { gallery ->
                            StashSecondaryButton(
                                text = gallery.title,
                                onClick = { onOpenLinkedGallery(gallery.id) },
                                enabled = gallery.id.isNotBlank(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GalleryImageFooter(
    pageState: StashGalleryImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> gomeng.dev.stashplayer.core.ui.designsystem.StashLoadingIndicator()
            pageState.error != null -> StashSecondaryButton(
                text = stringResource(R.string.auto_kr_0031),
                onClick = onRetry,
            )
            pageState.hasMore -> StashSecondaryButton(
                text = stringResource(R.string.gallery_detail_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_detail_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun GalleryGlobalImageFooter(
    pageState: StashGalleryGlobalImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> gomeng.dev.stashplayer.core.ui.designsystem.StashLoadingIndicator()
            pageState.error != null -> StashSecondaryButton(
                text = stringResource(R.string.auto_kr_0031),
                onClick = onRetry,
            )
            pageState.hasMore -> StashSecondaryButton(
                text = stringResource(R.string.gallery_global_images_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_global_images_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun GalleryCard(
    gallery: GalleryCardModel,
    serverProfile: StashServerProfile,
    thumbnailHeight: androidx.compose.ui.unit.Dp,
    displayMode: StashGalleryDisplayMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val imageCountText = gallery.imageCount?.let { count -> resources.getString(R.string.gallery_image_count_label, count) }
    val metadata = gallery.galleryMetadataLabels(
        imageCountLabel = { count -> resources.getString(R.string.gallery_image_count_label, count) },
        ratingLabel = { rating -> resources.getString(R.string.gallery_rating_label, rating) },
        organizedLabel = resources.getString(R.string.stash_sort_organized_label),
        tagCountLabel = { count -> resources.getString(R.string.gallery_tag_count_label, count) },
        performerCountLabel = { count -> resources.getString(R.string.gallery_performer_count_label, count) },
        sceneCountLabel = { count -> resources.getString(R.string.gallery_scene_count_label, count) },
    )
    val metadataText = metadata.joinToString(separator = stringResource(R.string.gallery_metadata_separator))
    val snippet = gallery.galleryPreviewSnippet()
    StashMediaCard(
        modifier = modifier
            .fillMaxWidth()
            .stashPressable(onLongClick = onLongClick, onClick = onClick),
    ) {
        when (displayMode) {
            StashGalleryDisplayMode.List -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .width(132.dp)
                        .height(thumbnailHeight),
                )
                GalleryCardTextColumn(
                    gallery = gallery,
                    metadataText = metadataText,
                    snippet = snippet,
                    relationshipChipLabels = gallery.galleryRelationshipChipLabels(maxPerGroup = 2),
                    titleMaxLines = 2,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp, top = 10.dp, bottom = 10.dp),
                )
            }

            StashGalleryDisplayMode.Wall -> Box {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbnailHeight),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(StashColors.Scrim)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = gallery.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (metadataText.isNotBlank()) {
                        Text(
                            text = metadataText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            StashGalleryDisplayMode.Grid -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbnailHeight),
                )
                GalleryCardTextColumn(
                    gallery = gallery,
                    metadataText = metadataText,
                    snippet = snippet,
                    relationshipChipLabels = gallery.galleryRelationshipChipLabels(maxPerGroup = 2),
                    titleMaxLines = 2,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun GalleryThumbnailBox(
    gallery: GalleryCardModel,
    serverProfile: StashServerProfile,
    imageCountText: String?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .stashThumbnailClip()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val thumbnailModel = rememberStashThumbnailModel(gallery.bestThumbnailUrl, serverProfile)
        if (thumbnailModel != null) {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = stringResource(R.string.gallery_card_thumbnail_content_description, gallery.title),
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
        imageCountText?.let { label ->
            StashMetadataBadge(
                badge = StashMetadataBadgeModel(
                    label = label,
                    contentDescription = label,
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            )
            StashMetadataBadge(
                badge = StashMetadataBadgeModel(
                    label = stringResource(R.string.auto_kr_0298),
                    contentDescription = stringResource(R.string.auto_kr_0298),
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
internal fun GalleryCardTextColumn(
    gallery: GalleryCardModel,
    metadataText: String,
    snippet: String?,
    relationshipChipLabels: List<String>,
    titleMaxLines: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = gallery.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (metadataText.isNotBlank()) {
            Text(
                text = metadataText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        snippet?.let { details ->
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (relationshipChipLabels.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                relationshipChipLabels.forEach { label ->
                    StashMetadataBadge(
                        badge = StashMetadataBadgeModel(
                            label = label,
                            contentDescription = label,
                        ),
                    )
                }
            }
        }
    }
}
