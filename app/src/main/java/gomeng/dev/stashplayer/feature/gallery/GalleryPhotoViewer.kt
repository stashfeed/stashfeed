package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.core.ui.components.stashHeaders
import gomeng.dev.stashplayer.core.ui.components.StashDeleteKind
import gomeng.dev.stashplayer.core.ui.components.StashDeleteDialog
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import gomeng.dev.stashplayer.core.ui.designsystem.StashImmersiveSystemBars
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
@OptIn(ExperimentalFoundationApi::class)
fun GalleryPhotoViewerOverlay(
    images: List<GalleryImageModel>,
    initialIndex: Int,
    serverProfile: StashServerProfile?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLinkedGallery: (String) -> Unit = {},
    onEditImage: (String) -> Unit = {},
    onIdentifyImage: (String) -> Unit = {},
    /** All photos of the source (e.g. a feed gallery that loads page by page); shown as "3 / 24". */
    totalCount: Int? = null,
    /** Asked for the next page a few photos before the end, while fewer than [totalCount] are loaded. */
    onNeedMore: (() -> Unit)? = null,
    /** The photo on screen when the viewer closes, so the caller can show the same one. */
    onClosed: (Int) -> Unit = {},
    /** Up and down move between photos (like the full-screen feed) instead of left and right. */
    vertical: Boolean = false,
) {
    val identifyAvailable by StashSenseAvailability.installed.collectAsState()
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val persistedGalleryPhotoDisplayMode by settingsRepository.galleryPhotoDisplayMode.collectAsState(initial = null)
    var viewerImages by remember(images) { mutableStateOf(images) }
    val safeInitialIndex = remember(viewerImages, initialIndex) {
        galleryPhotoViewerPagePolicy(
            images = viewerImages,
            requestedIndex = initialIndex,
            chromeVisible = true,
        ).currentIndex
    }
    val pagerState = rememberPagerState(initialPage = safeInitialIndex) { viewerImages.size }
    val scope = rememberCoroutineScope()
    val client = remember(serverProfile) { serverProfile?.let(::StashGraphQlClient) }
    var chromeVisible by remember { mutableStateOf(true) }
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var appreciationModeEnabled by remember { mutableStateOf(false) }
    var tapNavigationEnabled by remember { mutableStateOf(true) }
    var bottomToolsExpanded by rememberSaveable { mutableStateOf(false) }
    var slideshowPlaying by remember { mutableStateOf(false) }
    var photoDisplayMode by remember { mutableStateOf(GalleryPhotoDisplayMode.FitToScreen) }
    var photoDisplayModeRestored by remember { mutableStateOf(false) }
    var boundaryFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var transientHudVisible by remember { mutableStateOf(false) }
    var suppressNextPageChangeHud by remember { mutableStateOf(false) }
    var chromeIdleGeneration by remember { mutableLongStateOf(0L) }
    var ratingSaveRequestId by remember { mutableLongStateOf(0L) }
    var ratingStates by remember(images) { mutableStateOf<Map<String, PlayerRatingState>>(emptyMap()) }
    var oCounterUpdatingImageId by remember { mutableStateOf<String?>(null) }
    var viewerViewportSize by remember { mutableStateOf(IntSize.Zero) }
    var identifyImageId by remember { mutableStateOf<String?>(null) }
    var performersReloadKey by remember { mutableIntStateOf(0) }
    var oMenuOpen by remember { mutableStateOf(false) }
    var deleteImageId by remember { mutableStateOf<String?>(null) }
    val zoomStates = remember(viewerImages) { mutableStateMapOf<String, GalleryPhotoZoomState>() }
    val activeImageId = viewerImages.getOrNull(pagerState.currentPage)?.id
    val activeZoomState = activeImageId?.let { zoomStates[it] } ?: GalleryPhotoZoomState()
    val pagerSwipeEnabled = galleryPhotoViewerPagerSwipeEnabled(activeZoomState)
    val policy = galleryPhotoViewerPagePolicy(
        images = viewerImages,
        requestedIndex = pagerState.currentPage,
        chromeVisible = chromeVisible,
    )
    val activeImage = policy.image
    val activeRatingState = activeImage?.let { image -> ratingStates[image.id] ?: PlayerRatingState(image.rating100) }
    val activeOCounter = activeImage?.oCounter ?: 0
    val photoContentScale = when (photoDisplayMode.toContentScalePolicy()) {
        ContentScalePolicy.Fit -> ContentScale.Fit
        ContentScalePolicy.None -> ContentScale.None
    }
    val appreciationState = GalleryAppreciationModeState(
        enabled = appreciationModeEnabled,
        tapNavigationEnabled = tapNavigationEnabled,
        chromeVisible = chromeVisible,
        modalOpen = detailsDialogOpen,
    )
    val viewerChromePolicy = galleryPhotoViewerChromePolicy(appreciationState)
    val firstImageFeedback = stringResource(R.string.gallery_photo_viewer_first_image_feedback)
    val lastImageFeedback = stringResource(R.string.gallery_photo_viewer_last_image_feedback)

    LaunchedEffect(persistedGalleryPhotoDisplayMode) {
        val restoredMode = persistedGalleryPhotoDisplayMode ?: return@LaunchedEffect
        if (!photoDisplayModeRestored) {
            photoDisplayMode = restoredMode
            photoDisplayModeRestored = true
        }
    }

    fun refreshChrome(show: Boolean = true) {
        chromeVisible = show
        chromeIdleGeneration += 1L
    }

    fun showTransientHud() {
        transientHudVisible = true
        chromeIdleGeneration += 1L
    }

    fun updateViewerImage(imageId: String, transform: (GalleryImageModel) -> GalleryImageModel) {
        viewerImages = viewerImages.map { image ->
            if (image.id == imageId) transform(image) else image
        }
    }

    fun pauseSlideshowForManualNavigation() {
        val action = resolveGalleryPhotoSlideshowAction(
            playing = slideshowPlaying,
            currentIndex = policy.currentIndex,
            totalCount = policy.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.ManualNavigation,
        )
        if (action is GalleryPhotoSlideshowAction.PauseForManualNavigation) {
            slideshowPlaying = false
        }
    }

    fun selectImageRatingStep(ratingStep: Int) {
        val image = activeImage ?: return
        val currentState = activeRatingState ?: PlayerRatingState(image.rating100)
        if (image.id.isBlank()) return
        if (ratingStep == currentState.ratingStep && !currentState.isUpdating) return
        val requestId = ratingSaveRequestId + 1L
        ratingSaveRequestId = requestId
        val optimisticState = currentState.optimisticallySelectRatingStep(ratingStep)
        ratingStates = ratingStates + (image.id to optimisticState)
        updateViewerImage(image.id) { it.copy(rating100 = optimisticState.rating100) }
        refreshChrome()
        scope.launch {
            val saved = client?.let { runCatching { it.updateImageRating(image.id, optimisticState.rating100) } }
            if (ratingSaveRequestId == requestId) {
                saved
                    ?.onSuccess { ok ->
                        ratingStates = ratingStates + (image.id to if (ok) optimisticState.completeUpdate() else optimisticState.failUpdate(stashString(R.string.gallery_photo_viewer_rating_save_failed)))
                    }
                    ?.onFailure { throwable ->
                        ratingStates = ratingStates + (image.id to optimisticState.failUpdate(
                            redactStashCredentialText(throwable.message ?: throwable::class.simpleName),
                        ))
                        updateViewerImage(image.id) { it.copy(rating100 = currentState.rating100) }
                    }
                    ?: run {
                        ratingStates = ratingStates + (image.id to optimisticState.failUpdate(stashString(R.string.gallery_photo_viewer_server_missing)))
                        updateViewerImage(image.id) { it.copy(rating100 = currentState.rating100) }
                    }
            }
        }
    }

    fun mutateImageOCounter(action: GalleryImageOCounterAction) {
        val image = activeImage ?: return
        if (!shouldStartGalleryImageMutation(inFlight = oCounterUpdatingImageId != null, imageId = image.id)) return
        val previousCount = image.oCounter
        val optimisticCount = optimisticGalleryImageOCounter(previousCount, action)
        oCounterUpdatingImageId = image.id
        updateViewerImage(image.id) { it.copy(oCounter = optimisticCount) }
        refreshChrome()
        scope.launch {
            val saved = client?.let {
                when (action) {
                    GalleryImageOCounterAction.Increment -> runCatching { it.incrementImageO(image.id) }
                    GalleryImageOCounterAction.Decrement -> runCatching { it.decrementImageO(image.id) }
                    GalleryImageOCounterAction.Reset -> runCatching { it.resetImageO(image.id) }
                }
            }
            saved
                ?.onSuccess { count -> updateViewerImage(image.id) { it.copy(oCounter = count) } }
                ?.onFailure { updateViewerImage(image.id) { it.copy(oCounter = previousCount) } }
                ?: updateViewerImage(image.id) { it.copy(oCounter = previousCount) }
            if (oCounterUpdatingImageId == image.id) {
                oCounterUpdatingImageId = null
            }
        }
    }

    fun navigateToPhotoIndex(targetIndex: Int) {
        if (targetIndex !in viewerImages.indices) return
        pauseSlideshowForManualNavigation()
        boundaryFeedbackMessage = null
        refreshChrome(show = true)
        showTransientHud()
        scope.launch { pagerState.animateScrollToPage(targetIndex) }
    }

    LaunchedEffect(
        appreciationModeEnabled,
        chromeVisible,
        activeZoomState,
        boundaryFeedbackMessage,
        chromeIdleGeneration,
    ) {
        val canAutoHide = shouldAutoHideGalleryPhotoChrome(
            state = appreciationState,
            zoomState = activeZoomState,
            idleElapsedMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            autoHideDelayMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            boundaryFeedbackVisible = boundaryFeedbackMessage != null,
        )
        if (canAutoHide) {
            delay(GALLERY_PHOTO_CHROME_AUTO_HIDE_MS)
            chromeVisible = false
            transientHudVisible = false
        }
    }

    LaunchedEffect(boundaryFeedbackMessage) {
        if (boundaryFeedbackMessage != null) {
            delay(GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS)
            boundaryFeedbackMessage = null
            chromeIdleGeneration += 1L
        }
    }

    LaunchedEffect(transientHudVisible, policy.indexLabel) {
        if (transientHudVisible) {
            delay(GALLERY_PHOTO_TRANSIENT_HUD_MS)
            transientHudVisible = false
        }
    }

    LaunchedEffect(chromeVisible, appreciationModeEnabled, detailsDialogOpen) {
        if (!chromeVisible || appreciationModeEnabled || detailsDialogOpen) {
            bottomToolsExpanded = false
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        bottomToolsExpanded = false
        boundaryFeedbackMessage = null
        if (shouldShowGalleryPhotoPageChangeHud(appreciationState, suppressNextPageChangeHud)) {
            showTransientHud()
        } else {
            transientHudVisible = false
        }
        suppressNextPageChangeHud = false
    }

    LaunchedEffect(slideshowPlaying, policy.currentIndex, policy.totalCount) {
        if (!slideshowPlaying) return@LaunchedEffect
        delay(3_000L)
        when (val action = resolveGalleryPhotoSlideshowAction(
            playing = slideshowPlaying,
            currentIndex = policy.currentIndex,
            totalCount = policy.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.Timer,
        )) {
            is GalleryPhotoSlideshowAction.AdvanceTo -> {
                suppressNextPageChangeHud = true
                pagerState.animateScrollToPage(action.index)
            }
            GalleryPhotoSlideshowAction.PauseAtBoundary -> {
                slideshowPlaying = false
                boundaryFeedbackMessage = lastImageFeedback
            }
            else -> Unit
        }
    }

    LaunchedEffect(slideshowPlaying, policy.viewerImageUrl) {
        if (slideshowPlaying && policy.viewerImageUrl == null) {
            val action = resolveGalleryPhotoSlideshowAction(
                playing = true,
                currentIndex = policy.currentIndex,
                totalCount = policy.totalCount,
                trigger = GalleryPhotoSlideshowTrigger.Error,
            )
            if (action is GalleryPhotoSlideshowAction.PauseForError) {
                slideshowPlaying = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            resolveGalleryPhotoSlideshowAction(
                playing = slideshowPlaying,
                currentIndex = policy.currentIndex,
                totalCount = policy.totalCount,
                trigger = GalleryPhotoSlideshowTrigger.CloseOrDispose,
            )
        }
    }

    val preloadImageUrls = remember(viewerImages, policy.currentIndex) {
        galleryPhotoViewerPreloadImageUrls(
            images = viewerImages,
            currentIndex = policy.currentIndex,
        )
    }

    LaunchedEffect(preloadImageUrls, serverProfile, viewerViewportSize) {
        if (preloadImageUrls.isEmpty() || viewerViewportSize.width <= 0 || viewerViewportSize.height <= 0) {
            return@LaunchedEffect
        }
        preloadImageUrls
            .mapNotNull { url -> buildStashThumbnailRequestSpec(url, serverProfile) }
            .forEach { spec ->
                val request = ImageRequest.Builder(context)
                    .data(spec.url)
                    .size(viewerViewportSize.width, viewerViewportSize.height)
                    .stashHeaders(spec.requestHeaders)
                    .build()
                context.imageLoader.enqueue(request)
            }
    }

    val closeViewer: () -> Unit = {
        onClosed(pagerState.currentPage)
        onDismiss()
    }
    BackHandler(onBack = closeViewer)
    StashImmersiveSystemBars()
    val indexLabel = if (totalCount != null && totalCount > viewerImages.size) {
        "${policy.currentIndex + 1} / $totalCount"
    } else {
        policy.indexLabel
    }
    LaunchedEffect(pagerState, viewerImages.size, totalCount) {
        val total = totalCount ?: return@LaunchedEffect
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (page >= viewerImages.size - 4 && viewerImages.size < total) onNeedMore?.invoke()
        }
    }
    // Swipe up or down (when not zoomed in) drags the photo away and closes the viewer.
    val dismissOffset = remember { Animatable(0f) }
    var viewerHeightPx by remember { mutableFloatStateOf(1f) }
    val dismissFraction = (kotlin.math.abs(dismissOffset.value) / viewerHeightPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewerViewportSize = it; viewerHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .background(Color.Black.copy(alpha = 1f - dismissFraction * 0.8f)),
    ) {
        if (viewerImages.isEmpty()) {
            Text(
                text = stringResource(R.string.gallery_photo_viewer_empty_message),
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        } else {
            val pagerModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dismissOffset.value
                        val scale = 1f - dismissFraction * 0.15f
                        scaleX = scale
                        scaleY = scale
                    }
                    .pointerInput(activeZoomState.scale <= 1.01f, vertical) {
                        // Vertical paging uses up/down for the next photo; close with back or ✕ there.
                        if (vertical || activeZoomState.scale > 1.01f) return@pointerInput
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                scope.launch { dismissOffset.snapTo(dismissOffset.value + amount) }
                            },
                            onDragEnd = {
                                if (kotlin.math.abs(dismissOffset.value) > viewerHeightPx * 0.22f) {
                                    closeViewer()
                                } else {
                                    scope.launch { dismissOffset.animateTo(0f, tween(180)) }
                                }
                            },
                            onDragCancel = { scope.launch { dismissOffset.animateTo(0f, tween(180)) } },
                        )
                    }
            val pageKey: (Int) -> Any = { page -> viewerImages.getOrNull(page)?.id ?: page }
            val pageContent: @Composable androidx.compose.foundation.pager.PagerScope.(Int) -> Unit = { page ->
                val image = viewerImages[page]
                val viewerModel = rememberStashThumbnailModel(image.bestViewerImageUrl, serverProfile)
                var viewportSize by remember(image.id) { mutableStateOf(IntSize.Zero) }
                val zoomState = zoomStates[image.id] ?: GalleryPhotoZoomState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(image.id, viewportSize) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    val currentZoomState = zoomStates[image.id] ?: GalleryPhotoZoomState()
                                    if (galleryPhotoZoomShouldHandleTransform(pointerCount, currentZoomState)) {
                                        val activeChanges = event.changes.filter { it.pressed && it.previousPressed }
                                        val currentCentroid = activeChanges
                                            .map { it.position }
                                            .averageOffset()
                                        val previousCentroid = activeChanges
                                            .map { it.previousPosition }
                                            .averageOffset()
                                        val zoomChange = if (activeChanges.size > 1) {
                                            val currentDistance = activeChanges
                                                .map { (it.position - currentCentroid).getDistance() }
                                                .average()
                                                .toFloat()
                                            val previousDistance = activeChanges
                                                .map { (it.previousPosition - previousCentroid).getDistance() }
                                                .average()
                                                .toFloat()
                                            if (previousDistance > 0f) currentDistance / previousDistance else 1f
                                        } else {
                                            1f
                                        }
                                        val pan = if (activeChanges.isNotEmpty()) {
                                            currentCentroid - previousCentroid
                                        } else {
                                            Offset.Zero
                                        }
                                        val nextZoomState = galleryPhotoZoomTransform(
                                            state = currentZoomState,
                                            zoomChange = zoomChange,
                                            panX = pan.x,
                                            panY = pan.y,
                                            viewportWidth = viewportSize.width.toFloat(),
                                            viewportHeight = viewportSize.height.toFloat(),
                                        )
                                        zoomStates[image.id] = nextZoomState
                                        event.changes.forEach { change ->
                                            if (change.pressed) {
                                                change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .pointerInput(
                            image.id,
                            page,
                            viewportSize,
                            appreciationModeEnabled,
                            tapNavigationEnabled,
                            chromeVisible,
                        ) {
                            detectTapGestures(
                                onTap = { tapOffset ->
                                    val appreciationTapState = GalleryAppreciationModeState(
                                        enabled = appreciationModeEnabled,
                                        tapNavigationEnabled = tapNavigationEnabled,
                                        chromeVisible = chromeVisible,
                                    )
                                    val action = resolveGalleryPhotoTapAction(
                                        state = appreciationTapState,
                                        tapX = tapOffset.x,
                                        viewportWidth = viewportSize.width.toFloat(),
                                        zoomState = zoomStates[image.id] ?: GalleryPhotoZoomState(),
                                        hasPrevious = page > 0,
                                        hasNext = page < viewerImages.lastIndex,
                                    )
                                    val revealChrome = shouldRevealGalleryPhotoChromeAfterTap(
                                        state = appreciationTapState,
                                        action = action,
                                    )
                                    when (action) {
                                        GalleryPhotoTapAction.ToggleChrome -> {
                                            boundaryFeedbackMessage = null
                                            refreshChrome(show = !chromeVisible)
                                        }
                                        GalleryPhotoTapAction.PreviousImage -> {
                                            pauseSlideshowForManualNavigation()
                                            boundaryFeedbackMessage = null
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                showTransientHud()
                                            } else {
                                                suppressNextPageChangeHud = true
                                            }
                                            scope.launch {
                                                try {
                                                    pagerState.animateScrollToPage(page - 1)
                                                } finally {
                                                    if (pagerState.currentPage == page) {
                                                        suppressNextPageChangeHud = false
                                                    }
                                                }
                                            }
                                        }
                                        GalleryPhotoTapAction.NextImage -> {
                                            pauseSlideshowForManualNavigation()
                                            boundaryFeedbackMessage = null
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                showTransientHud()
                                            } else {
                                                suppressNextPageChangeHud = true
                                            }
                                            scope.launch {
                                                try {
                                                    pagerState.animateScrollToPage(page + 1)
                                                } finally {
                                                    if (pagerState.currentPage == page) {
                                                        suppressNextPageChangeHud = false
                                                    }
                                                }
                                            }
                                        }
                                        GalleryPhotoTapAction.PreviousBoundaryNoOp -> {
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                boundaryFeedbackMessage = firstImageFeedback
                                                showTransientHud()
                                            } else {
                                                boundaryFeedbackMessage = null
                                            }
                                        }
                                        GalleryPhotoTapAction.NextBoundaryNoOp -> {
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                boundaryFeedbackMessage = lastImageFeedback
                                                showTransientHud()
                                            } else {
                                                boundaryFeedbackMessage = null
                                            }
                                        }
                                        GalleryPhotoTapAction.Ignore -> Unit
                                    }
                                },
                                onDoubleTap = {
                                    zoomStates[image.id] = galleryPhotoZoomOnDoubleTap(
                                        zoomStates[image.id] ?: GalleryPhotoZoomState(),
                                    )
                                    boundaryFeedbackMessage = null
                                    refreshChrome(show = true)
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (viewerModel != null) {
                        AsyncImage(
                            model = viewerModel,
                            contentDescription = image.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomState.scale
                                    scaleY = zoomState.scale
                                    translationX = zoomState.offsetX
                                    translationY = zoomState.offsetY
                                },
                            contentScale = photoContentScale,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.gallery_photo_viewer_missing_image_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                        )
                    }
                }
            }
            if (vertical) {
                androidx.compose.foundation.pager.VerticalPager(state = pagerState, modifier = pagerModifier, userScrollEnabled = pagerSwipeEnabled, key = pageKey, pageContent = pageContent)
            } else {
                HorizontalPager(state = pagerState, modifier = pagerModifier, userScrollEnabled = pagerSwipeEnabled, key = pageKey, pageContent = pageContent)
            }
        }

        val hudMessage = boundaryFeedbackMessage ?: indexLabel.takeIf { transientHudVisible && !policy.chromeVisible }
        if (hudMessage != null) {
            Text(
                text = hudMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = galleryPhotoPageChangeHudBottomPaddingDp().dp)
                    .background(StashColors.Scrim)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }

        val appreciationLabel = if (appreciationModeEnabled) {
            stringResource(R.string.gallery_photo_viewer_appreciation_mode_on)
        } else {
            stringResource(R.string.gallery_photo_viewer_appreciation_mode_off)
        }
        val slideshowLabel = if (slideshowPlaying) {
            stringResource(R.string.gallery_photo_viewer_slideshow_pause)
        } else {
            stringResource(R.string.gallery_photo_viewer_slideshow_play)
        }
        val toggleSlideshow = {
            if (policy.totalCount > 1) {
                slideshowPlaying = !slideshowPlaying
                refreshChrome(show = true)
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = policy.chromeVisible && viewerChromePolicy.showTopChrome,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.spring(stiffness = 1600f)) +
                androidx.compose.animation.slideInVertically(gomeng.dev.stashplayer.core.ui.designsystem.stashSpring()) { -it / 2 },
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.spring(stiffness = 3800f)) +
                androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.spring(stiffness = 800f)) { -it / 2 },
        ) {
            PhotoViewerTopBar(
                title = policy.image?.title.takeIf { viewerChromePolicy.showPersistentMetadataChrome },
                indexLabel = indexLabel,
                onBack = closeViewer,
                modifier = Modifier.statusBarsPadding(),
            ) { close ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.gallery_photo_viewer_details_content_description)) },
                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    enabled = activeImage != null,
                    onClick = { close(); detailsDialogOpen = true; refreshChrome(show = true) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit_title_image)) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    enabled = activeImage != null,
                    onClick = { close(); activeImage?.id?.let(onEditImage) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    enabled = activeImage != null && serverProfile != null,
                    onClick = { close(); slideshowPlaying = false; deleteImageId = activeImage?.id },
                )
                DropdownMenuItem(
                    text = { Text(slideshowLabel) },
                    enabled = policy.totalCount > 1,
                    onClick = { close(); toggleSlideshow() },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            when (photoDisplayMode) {
                                GalleryPhotoDisplayMode.FitToScreen -> stringResource(R.string.gallery_photo_viewer_fit_mode)
                                GalleryPhotoDisplayMode.OriginalSize -> stringResource(R.string.gallery_photo_viewer_original_mode)
                            },
                        )
                    },
                    onClick = {
                        close()
                        val update = toggleGalleryPhotoDisplayMode(photoDisplayMode, activeZoomState)
                        photoDisplayMode = update.displayMode
                        scope.launch { settingsRepository.setGalleryPhotoDisplayMode(update.displayMode) }
                        activeImageId?.let { zoomStates[it] = update.zoomState }
                        refreshChrome(show = true)
                    },
                )
                DropdownMenuItem(
                    text = { Text(appreciationLabel) },
                    onClick = {
                        close()
                        appreciationModeEnabled = !appreciationModeEnabled
                        refreshChrome(show = true)
                    },
                )
                if (viewerChromePolicy.showLinkedGalleryShortcut) {
                    resolveGalleryPhotoLinkedGalleryNavigation(activeImage, 0)?.let { navigation ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.gallery_photo_viewer_open_linked_gallery, navigation.label)) },
                            onClick = {
                                close()
                                slideshowPlaying = false
                                onOpenLinkedGallery(navigation.galleryId)
                            },
                        )
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = policy.chromeVisible && viewerChromePolicy.showEditingControls,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = gomeng.dev.stashplayer.core.ui.designsystem.StashFloatingToolbarEnter,
            exit = gomeng.dev.stashplayer.core.ui.designsystem.StashFloatingToolbarExit,
        ) {
            Box(modifier = Modifier.navigationBarsPadding().padding(16.dp)) {
                PhotoViewerBottomBar(
                    imageId = activeImage?.id,
                    profile = serverProfile,
                    performersReloadKey = performersReloadKey,
                    identifyAvailable = identifyAvailable == true && serverProfile != null,
                    oCount = activeOCounter,
                    oEnabled = activeImage != null && oCounterUpdatingImageId == null,
                    onIdentify = {
                        slideshowPlaying = false
                        identifyImageId = activeImage?.id
                    },
                    onAddO = { mutateImageOCounter(GalleryImageOCounterAction.Increment) },
                    onOMenu = { oMenuOpen = true },
                ) {
                    activeRatingState?.let { ratingState ->
                        PlayerRatingControls(
                            ratingStep = ratingState.ratingStep,
                            ratingMessage = ratingState.message,
                            ratingUpdating = ratingState.isUpdating,
                            onSelectRatingStep = ::selectImageRatingStep,
                        )
                    }
                }
                DropdownMenu(expanded = oMenuOpen, onDismissRequest = { oMenuOpen = false }) {
                    listOf(GalleryImageOCounterAction.Decrement, GalleryImageOCounterAction.Reset).forEach { action ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    when (action) {
                                        GalleryImageOCounterAction.Decrement -> stringResource(R.string.gallery_photo_viewer_o_decrement)
                                        else -> stringResource(R.string.gallery_photo_viewer_o_reset)
                                    },
                                )
                            },
                            onClick = {
                                oMenuOpen = false
                                mutateImageOCounter(action)
                            },
                        )
                    }
                }
            }
        }
        if (policy.chromeVisible && !viewerChromePolicy.showEditingControls) {
            // Appreciation mode: only the way back out, tap navigation and the slideshow.
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp)
                    .background(StashColors.Scrim, RoundedCornerShape(percent = 50))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StashSecondaryButton(
                    text = appreciationLabel,
                    onClick = {
                        appreciationModeEnabled = !appreciationModeEnabled
                        refreshChrome(show = true)
                    },
                    selected = appreciationModeEnabled,
                    contentDescription = stringResource(R.string.gallery_photo_viewer_appreciation_mode_content_description),
                )
                StashSecondaryButton(
                    text = if (tapNavigationEnabled) {
                        stringResource(R.string.gallery_photo_viewer_tap_navigation_on)
                    } else {
                        stringResource(R.string.gallery_photo_viewer_tap_navigation_off)
                    },
                    onClick = {
                        tapNavigationEnabled = !tapNavigationEnabled
                        refreshChrome(show = true)
                    },
                    selected = tapNavigationEnabled,
                    contentDescription = stringResource(R.string.gallery_photo_viewer_tap_navigation_content_description),
                )
                StashSecondaryButton(
                    text = slideshowLabel,
                    onClick = toggleSlideshow,
                    enabled = policy.totalCount > 1,
                    selected = slideshowPlaying,
                    contentDescription = slideshowLabel,
                )
            }
        }
        deleteImageId?.let { imageId ->
            StashDeleteDialog(
                kind = StashDeleteKind.Image,
                count = 1,
                onDismiss = { deleteImageId = null },
                onDelete = { deleteFile ->
                    deleteImageId = null
                    val activeProfile = serverProfile ?: return@StashDeleteDialog
                    scope.launch {
                        runCatching {
                            gomeng.dev.stashplayer.core.network.StashItemEditing(StashGraphQlClient(activeProfile)).deleteImages(listOf(imageId), deleteFile)
                        }.onSuccess {
                            // Gone from the viewer at once; close it when nothing is left.
                            viewerImages = viewerImages.filterNot { it.id == imageId }
                            if (viewerImages.isEmpty()) closeViewer()
                            boundaryFeedbackMessage = context.resources.getQuantityString(R.plurals.delete_images_done, 1, 1)
                        }.onFailure { boundaryFeedbackMessage = it.message }
                    }
                },
            )
        }
        identifyImageId?.let { imageId ->
            serverProfile?.let { activeProfile ->
                QuickIdentifySheet(
                    target = IdentifyTarget(EditableKind.Image, imageId),
                    profile = activeProfile,
                    onChanged = { performersReloadKey += 1 },
                    onDismiss = { identifyImageId = null },
                )
            }
        }
        if (detailsDialogOpen) {
            activeImage?.let { image ->
                GalleryPhotoDetailDialog(
                    image = image,
                    onDismiss = { detailsDialogOpen = false },
                )
            }
        }
    }
}

@Composable
internal fun GalleryPhotoDetailDialog(
    image: GalleryImageModel,
    onDismiss: () -> Unit,
) {
    val resources = LocalContext.current.resources
    val labels = GalleryPhotoDetailLabels(
        title = stringResource(R.string.gallery_photo_detail_title_label),
        id = stringResource(R.string.gallery_photo_detail_id_label),
        dimensions = stringResource(R.string.gallery_photo_detail_dimensions_label),
        fileSize = stringResource(R.string.gallery_photo_detail_file_size_label),
        fileName = stringResource(R.string.gallery_photo_detail_file_name_label),
        path = stringResource(R.string.gallery_photo_detail_path_label),
        date = stringResource(R.string.gallery_photo_detail_date_label),
        studio = stringResource(R.string.gallery_photo_detail_studio_label),
        rating = stringResource(R.string.gallery_photo_detail_rating_label),
        oCounter = stringResource(R.string.gallery_photo_detail_o_counter_label),
        organized = stringResource(R.string.gallery_photo_detail_organized_label),
        photographer = stringResource(R.string.gallery_photo_detail_photographer_label),
        performers = stringResource(R.string.gallery_photo_detail_performers_label),
        tags = stringResource(R.string.gallery_photo_detail_tags_label),
        linkedGalleries = stringResource(R.string.gallery_photo_detail_linked_galleries_label),
        details = stringResource(R.string.gallery_photo_detail_details_label),
    )
    val rows = image.galleryPhotoDetailRows(
        labels = labels,
        oCounterLabel = { count -> resources.getString(R.string.gallery_image_o_counter_label, count) },
        organizedLabel = stringResource(R.string.gallery_image_organized_label),
        unorganizedLabel = stringResource(R.string.gallery_image_unorganized_label),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.gallery_photo_viewer_details_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEach { row ->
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
                Text(text = stringResource(R.string.gallery_photo_viewer_details_dismiss))
            }
        },
    )
}

internal fun List<Offset>.averageOffset(): Offset {
    if (isEmpty()) return Offset.Zero
    val x = sumOf { it.x.toDouble() }.toFloat() / size
    val y = sumOf { it.y.toDouble() }.toFloat() / size
    return Offset(x, y)
}
