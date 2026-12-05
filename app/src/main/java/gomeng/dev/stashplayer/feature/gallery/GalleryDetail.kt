package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.core.ui.components.StashGalleryDeleteDialog
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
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

@Composable
fun GalleryDetailRoute(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    onNavigateBack: () -> Unit,
    onOpenPhoto: (String, Int, List<GalleryImageModel>) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onEditGallery: (String) -> Unit = {},
    onIdentifyGallery: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val profile by settingsRepository.serverProfile.collectAsState(initial = null)
    val routeState: GalleryDetailRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    LaunchedEffect(galleryId) {
        routeState.ensureGallery(galleryId)
    }
    val scope = rememberCoroutineScope()
    var reloadToken by routeState::reloadToken
    var requestSerial by routeState::requestSerial
    var pageState by routeState::pageState
    val detailGridFirstVisibleItemIndex = routeState.detailGridFirstVisibleItemIndex
    val detailGridFirstVisibleItemScrollOffset = routeState.detailGridFirstVisibleItemScrollOffset

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && pageState.isLoading) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        val activePageSize = pageState.pageSize
        pageState = if (reset) {
            StashGalleryImageGridPageState.initial(galleryId)
                .copy(
                    pageSize = activePageSize,
                    gallery = pageState.gallery,
                    galleryDetail = pageState.galleryDetail,
                )
                .loading()
        } else {
            pageState.loading()
        }
        scope.launch {
            runCatching {
                val client = StashGraphQlClient(activeProfile)
                val detail = if (page == 1) client.findGalleryDetail(galleryId) else pageState.galleryDetail
                val imagesPage = client.findGalleryImagesPage(
                    galleryId = galleryId,
                    perPage = activePageSize,
                    page = page,
                    sort = "title",
                    direction = StashSortDirection.Asc,
                )
                detail to imagesPage
            }.onSuccess { (detail, result) ->
                if (requestSerial != requestId || profile != activeProfile) {
                    return@onSuccess
                }
                pageState = if (page == 1) {
                    StashGalleryImageGridPageState.initial(galleryId)
                        .copy(
                            pageSize = activePageSize,
                            gallery = detail?.gallery ?: pageState.gallery,
                            galleryDetail = detail,
                        )
                        .withFirstPage(result.images, result.totalCount, activePageSize)
                } else {
                    pageState.withGalleryDetail(detail).withNextPage(result.images, result.totalCount, activePageSize)
                }
            }.onFailure { throwable ->
                if (requestSerial != requestId || profile != activeProfile) {
                    return@onFailure
                }
                pageState = pageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_detail_load_failed_message)),
                )
            }
        }
    }

    LaunchedEffect(galleryId, profile, reloadToken) {
        if (profile == null) {
            routeState.lastDetailResetLoadKey = null
            pageState = StashGalleryImageGridPageState.initial(galleryId)
                .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
        } else {
            val resetLoadKey = GalleryDetailRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                galleryId = galleryId,
                pageSize = pageState.pageSize,
                reloadToken = reloadToken,
            )
            if (routeState.lastDetailResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastDetailResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    GalleryDetailContent(
        galleryId = galleryId,
        isFoldLikeLayout = isFoldLikeLayout,
        pageState = pageState,
        serverProfile = profile,
        initialGridFirstVisibleItemIndex = detailGridFirstVisibleItemIndex,
        initialGridFirstVisibleItemScrollOffset = detailGridFirstVisibleItemScrollOffset,
        modifier = modifier,
        onGridScrollPositionChange = { index, offset -> routeState.updateDetailGridScroll(index, offset) },
        onNavigateBack = onNavigateBack,
        onRetry = {
            if (pageState.images.isEmpty()) {
                reloadToken++
            } else if (!pageState.isLoading) {
                loadPage(pageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loadPage(pageState.nextPage)
            }
        },
        onOpenPhoto = onOpenPhoto,
        onOpenScene = onOpenScene,
        onOpenGallery = onOpenGallery,
        onOpenSettings = onOpenSettings,
        onEditGallery = { onEditGallery(galleryId) },
        onIdentifyGallery = { onIdentifyGallery(galleryId) },
    )
}

@Composable
internal fun GalleryDetailContent(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    pageState: StashGalleryImageGridPageState,
    serverProfile: StashServerProfile?,
    initialGridFirstVisibleItemIndex: Int,
    initialGridFirstVisibleItemScrollOffset: Int,
    onGridScrollPositionChange: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPhoto: (String, Int, List<GalleryImageModel>) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onEditGallery: () -> Unit,
    onIdentifyGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val identifyAvailable by StashSenseAvailability.installed.collectAsState()
    var galleryDeleteOpen by remember { mutableStateOf(false) }
    var galleryDeleting by remember { mutableStateOf(false) }
    var galleryDeleteError by remember { mutableStateOf<String?>(null) }
    val deleteScope = rememberCoroutineScope()
    val horizontalPadding = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact
    val gridGap = StashSpacing.CardGap
    val bottomContentPadding = 96.dp
    val columns = stashGalleryImageGridColumnCount(isFoldLikeLayout)
    val thumbnailHeight = stashGalleryImageGridThumbnailHeightDp(isFoldLikeLayout).dp
    val images = pageState.images
    val title = pageState.gallery?.title ?: stringResource(R.string.gallery_detail_title_fallback, galleryId)

    key(galleryId) {
        val galleryDetailGridState = rememberLazyStaggeredGridState(
            initialFirstVisibleItemIndex = initialGridFirstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset = initialGridFirstVisibleItemScrollOffset,
        )
        LaunchedEffect(galleryDetailGridState) {
            snapshotFlow {
                galleryDetailGridState.firstVisibleItemIndex to galleryDetailGridState.firstVisibleItemScrollOffset
            }
                .distinctUntilChanged()
                .collect { (index, offset) -> onGridScrollPositionChange(index, offset) }
        }

        Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(StashSpacing.CardGap),
    ) {
        StashTopBar(
            title = title,
            navigation = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back_button))
                }
            },
            actions = {
                if (identifyAvailable == true) {
                    IconButton(onClick = onIdentifyGallery, enabled = serverProfile != null) {
                        Icon(Icons.Outlined.Face, contentDescription = stringResource(R.string.identify_title))
                    }
                }
                IconButton(onClick = onEditGallery, enabled = serverProfile != null) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit_title_gallery))
                }
                IconButton(onClick = { galleryDeleteOpen = true }, enabled = serverProfile != null && !galleryDeleting) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete_gallery_title))
                }
            },
        )
        if (galleryDeleteOpen) {
            StashGalleryDeleteDialog(
                title = title,
                onDismiss = { galleryDeleteOpen = false },
                onDelete = { withContents ->
                    galleryDeleteOpen = false
                    galleryDeleting = true
                    deleteScope.launch {
                        runCatching {
                            gomeng.dev.stashplayer.core.network.StashItemEditing(StashGraphQlClient(serverProfile!!))
                                .deleteGallery(galleryId, withContents)
                        }.onSuccess { onNavigateBack() }
                            .onFailure { galleryDeleting = false; galleryDeleteError = it.message ?: it::class.simpleName }
                    }
                },
            )
        }
        galleryDeleteError?.let { message ->
            AlertDialog(
                onDismissRequest = { galleryDeleteError = null },
                text = { Text(message) },
                confirmButton = { TextButton(onClick = { galleryDeleteError = null }) { Text(stringResource(R.string.review_cancel)) } },
            )
        }

        if (images.isNotEmpty() || pageState.totalCount != null) {
            Text(
                text = stringResource(
                    R.string.gallery_detail_result_count_label,
                    images.size,
                    pageState.totalCount ?: images.size,
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when {
            serverProfile == null -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_requires_server_title),
                    message = stringResource(R.string.gallery_requires_server_message),
                    primaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onPrimaryAction = onOpenSettings,
            )

            pageState.isLoading && images.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                gomeng.dev.stashplayer.core.ui.designsystem.StashLoadingIndicator()
            }

            pageState.error != null && images.isEmpty() -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_detail_load_failed_title),
                    message = pageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onRetry = onRetry,
                onSecondaryAction = onOpenSettings,
            )

            else -> GalleryPhotoGrid(
                images = images,
                serverProfile = serverProfile,
                defaultColumns = columns,
                onOpen = { index -> onOpenPhoto(galleryId, index, images) },
                state = galleryDetailGridState,
                contentPadding = PaddingValues(start = 2.dp, end = 2.dp, bottom = bottomContentPadding),
                header = {
                    pageState.galleryDetail?.let { detail ->
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(Modifier.padding(horizontal = horizontalPadding - 2.dp)) {
                                GalleryDetailReadOnlyPanels(
                                    detail = detail,
                                    imageCount = images.size,
                                    onOpenScene = onOpenScene,
                                    onOpenChapter = { targetIndex -> onOpenPhoto(galleryId, targetIndex, images) },
                                )
                            }
                        }
                    }
                    if (images.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            StashEmptyState(
                                state = StashEmptyStateModel(
                                    title = stringResource(R.string.gallery_detail_no_results_title),
                                    message = stringResource(R.string.gallery_detail_no_results_message),
                                ),
                            )
                        }
                    }
                },
                footer = {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        GalleryImageFooter(
                            pageState = pageState,
                            onRetry = onRetry,
                            onLoadMore = onLoadMore,
                        )
                    }
                },
            )
        }
    }
}

}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun GalleryDetailReadOnlyPanels(
    detail: StashGalleryDetailModel,
    imageCount: Int,
    onOpenScene: (String) -> Unit,
    onOpenChapter: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StashSpacing.CardGap),
    ) {
        GalleryDetailInfoPanel(detail)
        if (detail.linkedScenes.isNotEmpty()) {
            GalleryReadOnlySectionCard(title = stringResource(R.string.gallery_detail_linked_scenes_title)) {
                detail.linkedScenes.forEach { scene ->
                    Text(
                        text = scene.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .stashClickable(role = Role.Button) { onOpenScene(scene.id) }
                            .padding(vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (detail.files.isNotEmpty()) {
            GalleryReadOnlySectionCard(title = stringResource(R.string.gallery_detail_files_title)) {
                detail.files.forEach { file ->
                    GalleryFileInfoRow(file)
                }
            }
        }
        if (detail.chapters.isNotEmpty()) {
            GalleryReadOnlySectionCard(title = stringResource(R.string.gallery_detail_chapters_title)) {
                detail.chapters.forEach { chapter ->
                    val targetIndex = chapter.targetImageIndex(imageCount)
                    Text(
                        text = stringResource(R.string.gallery_detail_chapter_row, chapter.title, chapter.imageIndex + 1),
                        modifier = Modifier
                            .fillMaxWidth()
                            .stashClickable(enabled = targetIndex != null) { targetIndex?.let(onOpenChapter) }
                            .padding(vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (targetIndex != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun GalleryDetailInfoPanel(detail: StashGalleryDetailModel) {
    val resources = LocalContext.current.resources
    val gallery = detail.gallery
    val metadata = gallery.galleryMetadataLabels(
        imageCountLabel = { count -> resources.getString(R.string.gallery_image_count_label, count) },
        ratingLabel = { rating -> resources.getString(R.string.gallery_rating_label, rating) },
        organizedLabel = resources.getString(R.string.stash_sort_organized_label),
        tagCountLabel = { count -> resources.getString(R.string.gallery_tag_count_label, count) },
        performerCountLabel = { count -> resources.getString(R.string.gallery_performer_count_label, count) },
        sceneCountLabel = { count -> resources.getString(R.string.gallery_scene_count_label, count) },
    )
    val extraMetadata = listOfNotNull(
        detail.fileCount?.let { count -> resources.getString(R.string.gallery_file_count_label, count) },
        detail.code?.let { code -> resources.getString(R.string.gallery_code_label, code) },
        detail.photographer?.let { photographer -> resources.getString(R.string.gallery_photographer_label, photographer) },
    )
    GalleryReadOnlySectionCard(title = stringResource(R.string.gallery_detail_metadata_title)) {
        if (metadata.isNotEmpty() || extraMetadata.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (metadata + extraMetadata).forEach { label ->
                    StashMetadataBadge(StashMetadataBadgeModel(label = label))
                }
            }
        }
        gallery.details?.takeIf { it.isNotBlank() }?.let { details ->
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val chips = gallery.galleryRelationshipChipLabels(maxPerGroup = 8)
        if (chips.isNotEmpty()) {
            Text(
                text = chips.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun GalleryFileInfoRow(file: GalleryFileInfoModel) {
    val resources = LocalContext.current.resources
    val labels = file.galleryFileInfoLabels(
        fileNameLabel = { name -> resources.getString(R.string.gallery_file_name_label, name) },
        fileSizeLabel = { size -> resources.getString(R.string.gallery_file_size_label, size) },
    )
    if (labels.isEmpty()) return
    Text(
        text = labels.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun GalleryReadOnlySectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    StashMediaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            content()
        }
    }
}
