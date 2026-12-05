package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.feature.search.ExploreHandoff
import gomeng.dev.stashplayer.feature.search.ExploreHandoffs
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



internal const val GALLERY_GRID_DEFAULT_PAGE_SIZE = 24
internal const val GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE = 60
internal const val GALLERY_SEARCH_DEBOUNCE_MS = 500L
internal const val GALLERY_PHOTO_CHROME_AUTO_HIDE_MS = 3_000L
internal const val GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS = 1_500L
internal const val GALLERY_PHOTO_TRANSIENT_HUD_MS = 1_300L
internal const val GALLERY_ENTITY_SELECTOR_PAGE_SIZE = 40

internal enum class GalleryEntityFilterKind {
    Tags,
    Studios,
    Performers,
    Scenes,
    ParentFolders,
}

internal enum class ImageEntityFilterKind {
    Tags,
    PerformerTags,
    Studios,
    Performers,
    Galleries,
}

internal fun ImageEntityFilterKind.selectedFrom(filter: StashImageFilterState): List<StashSelectedEntity> = when (this) {
    ImageEntityFilterKind.Tags -> filter.tags
    ImageEntityFilterKind.PerformerTags -> filter.performerTags
    ImageEntityFilterKind.Studios -> filter.studios
    ImageEntityFilterKind.Performers -> filter.performers
    ImageEntityFilterKind.Galleries -> filter.galleries
}

internal fun ImageEntityFilterKind.withSelected(
    filter: StashImageFilterState,
    selected: List<StashSelectedEntity>,
): StashImageFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        ImageEntityFilterKind.Tags -> filter.copy(tags = normalized)
        ImageEntityFilterKind.PerformerTags -> filter.copy(performerTags = normalized)
        ImageEntityFilterKind.Studios -> filter.copy(studios = normalized)
        ImageEntityFilterKind.Performers -> filter.copy(performers = normalized)
        ImageEntityFilterKind.Galleries -> filter.copy(galleries = normalized)
    }
}

internal fun GalleryEntityFilterKind.selectedFrom(filter: StashGalleryFilterState): List<StashSelectedEntity> = when (this) {
    GalleryEntityFilterKind.Tags -> filter.tags
    GalleryEntityFilterKind.Studios -> filter.studios
    GalleryEntityFilterKind.Performers -> filter.performers
    GalleryEntityFilterKind.Scenes -> filter.scenes
    GalleryEntityFilterKind.ParentFolders -> filter.parentFolders
}

internal fun GalleryEntityFilterKind.withSelected(
    filter: StashGalleryFilterState,
    selected: List<StashSelectedEntity>,
): StashGalleryFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        GalleryEntityFilterKind.Tags -> filter.copy(tags = normalized)
        GalleryEntityFilterKind.Studios -> filter.copy(studios = normalized)
        GalleryEntityFilterKind.Performers -> filter.copy(performers = normalized)
        GalleryEntityFilterKind.Scenes -> filter.copy(scenes = normalized)
        GalleryEntityFilterKind.ParentFolders -> filter.copy(parentFolders = normalized)
    }
}

internal fun List<StashSelectedEntity>.toggleGalleryEntity(entity: StashSelectedEntity): List<StashSelectedEntity> {
    val normalizedEntity = listOf(entity).normalizedGalleryEntities().firstOrNull() ?: return this.normalizedGalleryEntities()
    return if (any { it.id == normalizedEntity.id }) {
        filterNot { it.id == normalizedEntity.id }
    } else {
        (this + normalizedEntity).normalizedGalleryEntities()
    }
}

@Composable
internal fun ImageEntityFilterKind.title(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_title)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_title)
}

@Composable
internal fun ImageEntityFilterKind.searchLabel(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_search)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_search)
}

@Composable
internal fun ImageEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_button_performer_tags, count)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_button_galleries, count)
}

@Composable
internal fun GalleryEntityFilterKind.title(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_title)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_title)
}

@Composable
internal fun GalleryEntityFilterKind.searchLabel(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_search)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_search)
}

@Composable
internal fun GalleryEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_button_scenes, count)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_button_parent_folders, count)
}

internal data class GalleryRouteResetLoadKey(
    val profileRevision: Int,
    val browseMode: StashGalleryBrowseMode,
    val query: String,
    val sortOption: Any,
    val sortDirection: Any,
    val displayMode: StashGalleryDisplayMode?,
    val filterIdentity: Any,
    val randomSeed: Int?,
    val pageSize: Int,
    val reloadToken: Long,
)

internal data class GalleryDetailRouteResetLoadKey(
    val profileRevision: Int,
    val galleryId: String,
    val pageSize: Int,
    val reloadToken: Long,
)

internal class GalleryRouteStateViewModel : ViewModel() {
    var galleryInputText by mutableStateOf("")
    var imageInputText by mutableStateOf("")
    var browseMode by mutableStateOf(StashGalleryBrowseMode.Galleries)
    var reloadToken by mutableLongStateOf(0L)
    var imageReloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var imageRequestSerial by mutableLongStateOf(0L)
    var pageState by mutableStateOf(StashGalleryGridPageState.initial().copy(pageSize = GALLERY_GRID_DEFAULT_PAGE_SIZE))
    var imagePageState by mutableStateOf(StashGalleryGlobalImageGridPageState.initial().copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE))
    var galleryToolbarPreferencesRestored by mutableStateOf(false)
    var imageToolbarPreferencesRestored by mutableStateOf(false)
    var galleryBrowseModeRestored by mutableStateOf(false)
    var activeEntityFilter by mutableStateOf<GalleryEntityFilterKind?>(null)
    var activeImageEntityFilter by mutableStateOf<ImageEntityFilterKind?>(null)
    var entitySearchQuery by mutableStateOf("")
    var entityOptions by mutableStateOf(emptyList<StashSelectedEntity>())
    var entityDraft by mutableStateOf(emptyList<StashSelectedEntity>())
    var entityOptionsLoading by mutableStateOf(false)
    var showSavedFilterSheet by mutableStateOf(false)
    var showSavedImageFilterSheet by mutableStateOf(false)
    var savedGalleryFilterName by mutableStateOf("")
    var savedImageFilterName by mutableStateOf("")
    var gallerySelectionState by mutableStateOf(GallerySelectionState())
    var previousVisibleGalleryIds by mutableStateOf(emptyList<String>())
    var lastGalleryResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)
    var lastImageResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)
    /** Filters saved in the Stash web UI, per list. */
    var serverGalleryFilters by mutableStateOf<List<StashServerSavedFilter>>(emptyList())
    var serverImageFilters by mutableStateOf<List<StashServerSavedFilter>>(emptyList())
    var serverFiltersLoadedFor by mutableStateOf<Any?>(null)

    fun clearTransientLoading() {
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
        if (imagePageState.isLoading) imagePageState = imagePageState.copy(isLoading = false)
    }
}

internal class GalleryDetailRouteStateViewModel : ViewModel() {
    private var activeGalleryId: String? = null
    var reloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var detailGridFirstVisibleItemIndex by mutableStateOf(0)
    var detailGridFirstVisibleItemScrollOffset by mutableStateOf(0)
    var pageState by mutableStateOf(
        StashGalleryImageGridPageState.initial("").copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE),
    )
    var lastDetailResetLoadKey by mutableStateOf<GalleryDetailRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
    }

    fun ensureGallery(galleryId: String) {
        if (activeGalleryId == galleryId) return
        activeGalleryId = galleryId
        reloadToken = 0L
        requestSerial += 1L
        detailGridFirstVisibleItemIndex = 0
        detailGridFirstVisibleItemScrollOffset = 0
        lastDetailResetLoadKey = null
        pageState = StashGalleryImageGridPageState.initial(galleryId)
            .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
    }

    fun updateDetailGridScroll(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int) {
        detailGridFirstVisibleItemIndex = firstVisibleItemIndex
        detailGridFirstVisibleItemScrollOffset = firstVisibleItemScrollOffset
    }
}

@Composable
fun GalleryRoute(
    isFoldLikeLayout: Boolean,
    onOpenGallery: (String) -> Unit,
    onOpenPhoto: (Int, List<GalleryImageModel>) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Pins the screen to galleries or images (Explore's own tabs choose); null keeps the in-screen switch. */
    forcedBrowseMode: StashGalleryBrowseMode? = null,
) {
    val routeState: GalleryRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localLibraryRepository = remember(context) { StashLocalLibraryRepository(context) }
    val profile by settingsRepository.serverProfile.collectAsState(initial = null)
    val galleryToolbarPreferences by settingsRepository.galleryToolbarPreferences.collectAsState(initial = null)
    val imageToolbarPreferences by settingsRepository.imageToolbarPreferences.collectAsState(initial = null)
    val persistedGalleryBrowseMode by settingsRepository.galleryBrowseMode.collectAsState(initial = null)
    val savedGalleryFilters by localLibraryRepository.savedGalleryFilters.collectAsState(initial = emptyList())
    val recentGalleryFilters by localLibraryRepository.recentGalleryFilters.collectAsState(initial = emptyList())
    val savedImageFilters by localLibraryRepository.savedImageFilters.collectAsState(initial = emptyList())
    val recentImageFilters by localLibraryRepository.recentImageFilters.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var galleryInputText by routeState::galleryInputText
    var imageInputText by routeState::imageInputText
    var browseMode by routeState::browseMode
    var reloadToken by routeState::reloadToken
    var imageReloadToken by routeState::imageReloadToken
    var requestSerial by routeState::requestSerial
    var imageRequestSerial by routeState::imageRequestSerial
    var pageState by routeState::pageState
    var imagePageState by routeState::imagePageState
    var galleryToolbarPreferencesRestored by routeState::galleryToolbarPreferencesRestored
    var imageToolbarPreferencesRestored by routeState::imageToolbarPreferencesRestored
    var galleryBrowseModeRestored by routeState::galleryBrowseModeRestored
    var activeEntityFilter by routeState::activeEntityFilter
    var activeImageEntityFilter by routeState::activeImageEntityFilter
    var entitySearchQuery by routeState::entitySearchQuery
    var entityOptions by routeState::entityOptions
    var entityDraft by routeState::entityDraft
    var entityOptionsLoading by routeState::entityOptionsLoading
    var showSavedFilterSheet by routeState::showSavedFilterSheet
    var showSavedImageFilterSheet by routeState::showSavedImageFilterSheet
    var savedGalleryFilterName by routeState::savedGalleryFilterName
    var savedImageFilterName by routeState::savedImageFilterName
    var gallerySelectionState by routeState::gallerySelectionState
    var previousVisibleGalleryIds by routeState::previousVisibleGalleryIds
    val visibleGalleryIds = pageState.galleries.map { it.id }

    fun openGallerySelectionRequest(galleryId: String, nextSelectionState: GallerySelectionState) {
        gallerySelectionState = nextSelectionState
        onOpenGallery(galleryId)
    }

    fun selectBrowseMode(targetMode: StashGalleryBrowseMode, persistSelection: Boolean = true) {
        val result = switchStashGalleryBrowseMode(
            currentMode = browseMode,
            targetMode = targetMode,
            galleryState = pageState,
            imageState = imagePageState,
            gallerySelectionState = gallerySelectionState,
        )
        browseMode = result.mode
        pageState = result.galleryState
        imagePageState = result.imageState
        gallerySelectionState = result.gallerySelectionState
        if (persistSelection) {
            scope.launch { settingsRepository.setGalleryBrowseMode(result.mode) }
        }
    }

    BackHandler(enabled = gallerySelectionState.isActive) {
        gallerySelectionState = gallerySelectionState.clear()
    }

    fun applyGalleryFilter(updatedFilter: StashGalleryFilterState) {
        val previousFilter = pageState.galleryFilter
        if (shouldPromoteRecentGalleryFilterAfterChange(previousFilter, updatedFilter)) {
            scope.launch { localLibraryRepository.saveRecentGalleryFilter(updatedFilter) }
        }
        gallerySelectionState = gallerySelectionState.clear()
        requestSerial += 1L
        pageState = pageState.withGalleryFilter(updatedFilter)
    }

    fun applySavedGalleryFilter(savedFilter: LocalSavedGalleryFilter) {
        applyGalleryFilter(savedFilter.appliedFilterState())
        savedGalleryFilterName = savedFilter.name
    }

    fun applyImageFilter(updatedFilter: StashImageFilterState) {
        val previousFilter = imagePageState.imageFilter
        if (shouldPromoteRecentImageFilterAfterChange(previousFilter, updatedFilter)) {
            scope.launch { localLibraryRepository.saveRecentImageFilter(updatedFilter) }
        }
        imageRequestSerial += 1L
        imagePageState = imagePageState.withImageFilter(updatedFilter)
    }

    fun applySavedImageFilter(savedFilter: LocalSavedImageFilter) {
        applyImageFilter(savedFilter.appliedFilterState())
        savedImageFilterName = savedFilter.name
    }

    fun openImageEntityFilter(kind: ImageEntityFilterKind) {
        activeEntityFilter = null
        entityDraft = kind.selectedFrom(imagePageState.imageFilter).normalizedGalleryEntities()
        entityOptions = entityDraft
        entitySearchQuery = ""
        activeImageEntityFilter = kind
    }

    fun applyImageEntityFilter(kind: ImageEntityFilterKind, selected: List<StashSelectedEntity>) {
        applyImageFilter(kind.withSelected(imagePageState.imageFilter, selected))
        activeImageEntityFilter = null
    }

    fun persistGalleryToolbarPreferences(updatedPageState: StashGalleryGridPageState) {
        scope.launch { settingsRepository.setGalleryToolbarPreferences(updatedPageState.toolbarPreferences) }
    }

    fun applyGalleryToolbarPageState(updatedPageState: StashGalleryGridPageState) {
        pageState = updatedPageState
        persistGalleryToolbarPreferences(updatedPageState)
    }

    fun applyImageToolbarPageState(updatedPageState: StashGalleryGlobalImageGridPageState) {
        imagePageState = updatedPageState
        scope.launch { settingsRepository.setImageToolbarPreferences(updatedPageState.toolbarPreferences) }
    }

    fun saveCurrentGalleryFilter(name: String, filterState: StashGalleryFilterState, overwriteExisting: Boolean = true) {
        scope.launch {
            val saved = localLibraryRepository.saveGalleryFilter(
                name = name,
                filterState = filterState,
                overwriteExisting = overwriteExisting,
            )
            savedGalleryFilterName = saved.name
            applyGalleryFilter(saved.appliedFilterState())
        }
    }

    fun saveCurrentImageFilter(name: String, filterState: StashImageFilterState, overwriteExisting: Boolean = true) {
        scope.launch {
            val saved = localLibraryRepository.saveImageFilter(
                name = name,
                filterState = filterState,
                overwriteExisting = overwriteExisting,
            )
            savedImageFilterName = saved.name
            applyImageFilter(saved.appliedFilterState())
        }
    }

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && pageState.isLoading) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        val activeQuery = pageState.query
        val activePageSize = pageState.pageSize
        val activeSortOption = pageState.sortOption
        val activeSort = pageState.serverSort
        val activeDirection = pageState.sortDirection
        val activeRandomSeed = pageState.randomSeed
        val activeGalleryFilter = pageState.galleryFilter
        pageState = if (reset) {
            pageState.copy(
                galleries = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            ).loading()
        } else {
            pageState.loading()
        }
        scope.launch {
            runCatching {
                StashGraphQlClient(activeProfile).findGalleryCardsPage(
                    perPage = activePageSize,
                    page = page,
                    query = activeQuery.ifBlank { null },
                    sort = activeSort,
                    direction = activeDirection,
                    galleryFilter = activeGalleryFilter,
                )
            }.onSuccess { result ->
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.query != activeQuery ||
                    pageState.pageSize != activePageSize ||
                    pageState.sortOption != activeSortOption ||
                    pageState.sortDirection != activeDirection ||
                    pageState.randomSeed != activeRandomSeed ||
                    pageState.galleryFilter != activeGalleryFilter
                ) {
                    return@onSuccess
                }
                pageState = if (page == 1) {
                    pageState.withFirstPage(result.galleries, result.totalCount, activePageSize)
                } else {
                    pageState.withNextPage(result.galleries, result.totalCount, activePageSize)
                }
            }.onFailure { throwable ->
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.query != activeQuery ||
                    pageState.pageSize != activePageSize ||
                    pageState.sortOption != activeSortOption ||
                    pageState.sortDirection != activeDirection ||
                    pageState.randomSeed != activeRandomSeed ||
                    pageState.galleryFilter != activeGalleryFilter
                ) {
                    return@onFailure
                }
                pageState = pageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_load_failed_message)),
                )
            }
        }
    }

    fun loadGlobalImagesPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && imagePageState.isLoading) return
        val requestId = imageRequestSerial + 1L
        imageRequestSerial = requestId
        val activeQuery = imagePageState.query
        val activePageSize = imagePageState.pageSize
        val activeSortOption = imagePageState.sortOption
        val activeDisplayMode = imagePageState.displayMode
        val activeSort = imagePageState.serverSort
        val activeDirection = imagePageState.serverDirection
        val activeSortDirection = imagePageState.sortDirection
        val activeImageFilter = imagePageState.imageFilter
        val activeImageFilterIdentity = activeImageFilter.identityKey
        val activeRandomSeed = imagePageState.randomSeed
        imagePageState = if (reset) {
            imagePageState.copy(
                images = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            ).loading()
        } else {
            imagePageState.loading()
        }
        scope.launch {
            runCatching {
                StashGraphQlClient(activeProfile).findImagesPage(
                    perPage = activePageSize,
                    page = page,
                    query = activeQuery.ifBlank { null },
                    sort = activeSort,
                    direction = activeDirection,
                    imageFilter = activeImageFilter,
                )
            }.onSuccess { result ->
                if (
                    imageRequestSerial != requestId ||
                    profile != activeProfile ||
                    imagePageState.query != activeQuery ||
                    imagePageState.pageSize != activePageSize ||
                    imagePageState.sortOption != activeSortOption ||
                    imagePageState.displayMode != activeDisplayMode ||
                    imagePageState.sortDirection != activeSortDirection ||
                    imagePageState.serverSort != activeSort ||
                    imagePageState.serverDirection != activeDirection ||
                    imagePageState.imageFilter.identityKey != activeImageFilterIdentity ||
                    imagePageState.randomSeed != activeRandomSeed
                ) {
                    return@onSuccess
                }
                imagePageState = if (page == 1) {
                    imagePageState.withFirstPage(result.images, result.totalCount, activePageSize)
                } else {
                    imagePageState.withNextPage(result.images, result.totalCount, activePageSize)
                }
            }.onFailure { throwable ->
                if (
                    imageRequestSerial != requestId ||
                    profile != activeProfile ||
                    imagePageState.query != activeQuery ||
                    imagePageState.pageSize != activePageSize ||
                    imagePageState.sortOption != activeSortOption ||
                    imagePageState.displayMode != activeDisplayMode ||
                    imagePageState.sortDirection != activeSortDirection ||
                    imagePageState.serverSort != activeSort ||
                    imagePageState.serverDirection != activeDirection ||
                    imagePageState.imageFilter.identityKey != activeImageFilterIdentity ||
                    imagePageState.randomSeed != activeRandomSeed
                ) {
                    return@onFailure
                }
                imagePageState = imagePageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_global_images_load_failed_message)),
                )
            }
        }
    }

    // "See all" from the search fills this list's search field.
    val handoff by ExploreHandoffs.pending.collectAsState()
    LaunchedEffect(handoff) {
        ExploreHandoffs.take<ExploreHandoff.Galleries>()?.let { galleryInputText = it.query }
        ExploreHandoffs.take<ExploreHandoff.Images>()?.let { imageInputText = it.query }
    }

    LaunchedEffect(galleryInputText) {
        delay(GALLERY_SEARCH_DEBOUNCE_MS)
        val normalizedQuery = normalizeStashDiscoveryQuery(galleryInputText)
        if (normalizedQuery != pageState.query) {
            requestSerial += 1L
            gallerySelectionState = gallerySelectionState.clear()
            pageState = pageState.withQuery(normalizedQuery)
        }
    }

    LaunchedEffect(imageInputText) {
        delay(GALLERY_SEARCH_DEBOUNCE_MS)
        val normalizedQuery = normalizeStashDiscoveryQuery(imageInputText)
        if (normalizedQuery != imagePageState.query) {
            imageRequestSerial += 1L
            imagePageState = imagePageState.withQuery(normalizedQuery)
        }
    }

    LaunchedEffect(visibleGalleryIds) {
        gallerySelectionState = gallerySelectionState.clearIfResultIdentityChanged(
            previousGalleryIds = previousVisibleGalleryIds,
            currentGalleryIds = visibleGalleryIds,
        )
        previousVisibleGalleryIds = visibleGalleryIds
    }

    LaunchedEffect(galleryToolbarPreferences) {
        val preferences = galleryToolbarPreferences ?: return@LaunchedEffect
        if (!galleryToolbarPreferencesRestored) {
            pageState = pageState.withToolbarPreferences(preferences)
            galleryToolbarPreferencesRestored = true
        }
    }

    LaunchedEffect(imageToolbarPreferences) {
        val preferences = imageToolbarPreferences ?: return@LaunchedEffect
        if (!imageToolbarPreferencesRestored) {
            imagePageState = imagePageState.withToolbarPreferences(preferences)
            imageToolbarPreferencesRestored = true
        }
    }

    LaunchedEffect(forcedBrowseMode) {
        val forced = forcedBrowseMode ?: return@LaunchedEffect
        if (browseMode != forced) selectBrowseMode(forced, persistSelection = false)
        galleryBrowseModeRestored = true
    }

    LaunchedEffect(persistedGalleryBrowseMode) {
        val restoredMode = persistedGalleryBrowseMode ?: return@LaunchedEffect
        if (forcedBrowseMode == null && !galleryBrowseModeRestored) {
            selectBrowseMode(restoredMode, persistSelection = false)
            galleryBrowseModeRestored = true
        }
    }

    LaunchedEffect(profile, browseMode, galleryBrowseModeRestored, pageState.query, pageState.sortOption, pageState.sortDirection, pageState.randomSeed, pageState.galleryFilter, pageState.pageSize, reloadToken, galleryToolbarPreferencesRestored) {
        if (profile == null) {
            pageState = pageState.copy(
                galleries = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            )
        } else if (!galleryToolbarPreferencesRestored || !galleryBrowseModeRestored) {
            return@LaunchedEffect
        } else if (browseMode != StashGalleryBrowseMode.Galleries) {
            return@LaunchedEffect
        } else {
            val resetLoadKey = GalleryRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                browseMode = browseMode,
                query = pageState.query,
                sortOption = pageState.sortOption,
                sortDirection = pageState.sortDirection,
                displayMode = null,
                filterIdentity = pageState.galleryFilter,
                randomSeed = pageState.randomSeed,
                pageSize = pageState.pageSize,
                reloadToken = reloadToken,
            )
            if (routeState.lastGalleryResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastGalleryResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    LaunchedEffect(profile, browseMode, galleryBrowseModeRestored, imageToolbarPreferencesRestored, imagePageState.query, imagePageState.sortOption, imagePageState.sortDirection, imagePageState.displayMode, imagePageState.imageFilter.identityKey, imagePageState.randomSeed, imagePageState.pageSize, imageReloadToken) {
        if (profile == null) {
            imagePageState = imagePageState.copy(
                images = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            )
        } else if (!galleryBrowseModeRestored || !imageToolbarPreferencesRestored) {
            return@LaunchedEffect
        } else if (browseMode == StashGalleryBrowseMode.Images) {
            val resetLoadKey = GalleryRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                browseMode = browseMode,
                query = imagePageState.query,
                sortOption = imagePageState.sortOption,
                sortDirection = imagePageState.sortDirection,
                displayMode = imagePageState.displayMode,
                filterIdentity = imagePageState.imageFilter.identityKey,
                randomSeed = imagePageState.randomSeed,
                pageSize = imagePageState.pageSize,
                reloadToken = imageReloadToken,
            )
            if (routeState.lastImageResetLoadKey != resetLoadKey || imagePageState.totalCount == null) {
                routeState.lastImageResetLoadKey = resetLoadKey
                loadGlobalImagesPage(page = 1, reset = true)
            }
        }
    }

    LaunchedEffect(profile, activeEntityFilter, entitySearchQuery) {
        val kind = activeEntityFilter ?: return@LaunchedEffect
        val activeProfile = profile ?: return@LaunchedEffect
        val activeQuery = entitySearchQuery
        if (kind == GalleryEntityFilterKind.ParentFolders) {
            entityOptionsLoading = false
            entityOptions = emptyList()
            return@LaunchedEffect
        }
        entityOptionsLoading = true
        runCatching {
            val client = StashGraphQlClient(activeProfile)
            when (kind) {
                GalleryEntityFilterKind.Tags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                GalleryEntityFilterKind.Studios -> client.findStudios(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.Performers -> client.findPerformers(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.Scenes -> client.findSceneEntities(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.ParentFolders -> emptyList()
            }
        }.onSuccess { options ->
            if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = (entityDraft + options).normalizedGalleryEntities()
            }
        }.onFailure {
            if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = entityDraft.normalizedGalleryEntities()
            }
        }
        if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
            entityOptionsLoading = false
        }
    }

    LaunchedEffect(profile, activeImageEntityFilter, entitySearchQuery) {
        val kind = activeImageEntityFilter ?: return@LaunchedEffect
        val activeProfile = profile ?: return@LaunchedEffect
        val activeQuery = entitySearchQuery
        entityOptionsLoading = true
        runCatching {
            val client = StashGraphQlClient(activeProfile)
            when (kind) {
                ImageEntityFilterKind.Tags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                ImageEntityFilterKind.PerformerTags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                ImageEntityFilterKind.Studios -> client.findStudios(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                ImageEntityFilterKind.Performers -> client.findPerformers(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                ImageEntityFilterKind.Galleries -> client.findGalleryCardsPage(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                    sort = "title",
                    direction = StashSortDirection.Asc,
                ).galleries.map { gallery -> StashSelectedEntity(id = gallery.id, name = gallery.title) }
            }
        }.onSuccess { options ->
            if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = (entityDraft + options).normalizedGalleryEntities()
            }
        }.onFailure {
            if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = entityDraft.normalizedGalleryEntities()
            }
        }
        if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
            entityOptionsLoading = false
        }
    }

    fun openEntityFilter(kind: GalleryEntityFilterKind) {
        activeImageEntityFilter = null
        entityDraft = kind.selectedFrom(pageState.galleryFilter).normalizedGalleryEntities()
        entityOptions = entityDraft
        entitySearchQuery = ""
        activeEntityFilter = kind
    }

    fun applyEntityFilter(kind: GalleryEntityFilterKind, selected: List<StashSelectedEntity>) {
        applyGalleryFilter(kind.withSelected(pageState.galleryFilter, selected))
        activeEntityFilter = null
    }

    LaunchedEffect(profile) {
        val activeProfile = profile ?: return@LaunchedEffect
        if (routeState.serverFiltersLoadedFor == activeProfile) return@LaunchedEffect
        val client = StashGraphQlClient(activeProfile)
        runCatching { client.findServerSavedFilters(StashSavedFilterMode.Galleries) }.onSuccess { routeState.serverGalleryFilters = it }
        runCatching { client.findServerSavedFilters(StashSavedFilterMode.Images) }.onSuccess { routeState.serverImageFilters = it }
        routeState.serverFiltersLoadedFor = activeProfile
    }

    suspend fun searchEntities(kind: Any, query: String): List<StashSelectedEntity> {
        val client = profile?.let { StashGraphQlClient(it) } ?: return emptyList()
        val tags: suspend () -> List<StashSelectedEntity> = {
            client.findTags(perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE, query = query).map { StashSelectedEntity(it.id, it.name) }
        }
        return when (kind) {
            GalleryEntityFilterKind.Tags, ImageEntityFilterKind.Tags, ImageEntityFilterKind.PerformerTags -> tags()
            GalleryEntityFilterKind.Studios, ImageEntityFilterKind.Studios ->
                client.findStudios(perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE, query = query)
            GalleryEntityFilterKind.Performers, ImageEntityFilterKind.Performers ->
                client.findPerformers(perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE, query = query)
            GalleryEntityFilterKind.Scenes -> client.findSceneEntities(perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE, query = query)
            ImageEntityFilterKind.Galleries -> client.findGalleryCardsPage(
                perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                query = query,
                sort = "title",
                direction = StashSortDirection.Asc,
            ).galleries.map { StashSelectedEntity(id = it.id, name = it.title) }
            else -> emptyList()
        }
    }

    fun applyGalleryDraft(draft: GalleryFilterDraft<StashGalleryFilterState>) {
        var next = pageState
        if (draft.sort != next.sortOption) next = next.forSort(draft.sort)
        if (draft.direction != next.sortDirection) next = next.withSortDirection(draft.direction)
        if (draft.pageSize != next.pageSize) next = next.withPageSize(draft.pageSize)
        if (draft.reshuffle) next = next.withRandomSeed()
        if (next != pageState) {
            requestSerial += 1L
            gallerySelectionState = gallerySelectionState.clear()
            applyGalleryToolbarPageState(next)
        }
        if (draft.filter != pageState.galleryFilter) applyGalleryFilter(draft.filter)
    }

    fun applyImageDraft(draft: GalleryFilterDraft<StashImageFilterState>) {
        var next = imagePageState
        if (draft.sort != next.sortOption) next = next.forSort(draft.sort)
        if (draft.direction != next.sortDirection) next = next.withSortDirection(draft.direction)
        if (draft.pageSize != next.pageSize) next = next.withPageSize(draft.pageSize)
        if (draft.reshuffle) next = next.withRandomSeed()
        if (next != imagePageState) {
            imageRequestSerial += 1L
            applyImageToolbarPageState(next)
        }
        if (draft.filter != imagePageState.imageFilter) applyImageFilter(draft.filter)
    }

    val filterScreen: @Composable (String?, () -> Unit) -> Unit = { section, onDismiss ->
        val client = profile?.let { StashGraphQlClient(it) }
        if (browseMode == StashGalleryBrowseMode.Images) {
            GalleryLikeFilterScreen(
                initial = GalleryFilterDraft(imagePageState.sortOption, imagePageState.sortDirection, imagePageState.pageSize, imagePageState.imageFilter),
                sortOptions = stashImageSortOptions(),
                pageSizeOptions = defaultStashDiscoveryPageSizeOptions(),
                emptyFilter = StashImageFilterState(),
                entitySections = ImageEntityFilterKind.entries.map { kind ->
                    GalleryEntitySectionSpec(
                        key = kind.name,
                        title = kind.title(),
                        searchLabel = kind.searchLabel(),
                        selected = { kind.selectedFrom(it) },
                        withSelected = { filter, picked -> kind.withSelected(filter, picked) },
                        search = { query -> searchEntities(kind, query) },
                    )
                },
                rating = { it.ratingRange },
                withRating = { filter, range -> filter.copy(ratingRange = range) },
                chips = { filter ->
                    filter.activeFilterChips().map { chip ->
                        GalleryFilterChipSpec(chip.category.name, chip.label, chip.category.imageSectionKey()) {
                            clearStashImageFilterCategory(it, chip.category)
                        }
                    }
                },
                localSaved = savedImageFilters.map { GallerySavedFilterOption(it.id, it.name, it.filterState) },
                serverFilters = routeState.serverImageFilters,
                savedRefId = { it.savedFilter?.id },
                applyServer = { filter, server -> filter.withServerSavedFilter(server) },
                clearSaved = { it.copy(savedFilter = null) },
                onSaveFilter = { name, filter ->
                    scope.launch { localLibraryRepository.saveImageFilter(name = name, filterState = filter, overwriteExisting = true) }
                },
                onDeleteSavedFilter = { id -> scope.launch { localLibraryRepository.deleteSavedImageFilter(id) } },
                countResults = { draft ->
                    client?.findImagesPage(
                        perPage = 1,
                        query = imagePageState.query.ifBlank { null },
                        sort = draft.sort.serverValue,
                        direction = draft.direction,
                        imageFilter = draft.filter,
                    )?.totalCount
                },
                onApply = ::applyImageDraft,
                onDismiss = onDismiss,
                initialSection = section,
            )
        } else {
            GalleryLikeFilterScreen(
                initial = GalleryFilterDraft(pageState.sortOption, pageState.sortDirection, pageState.pageSize, pageState.galleryFilter),
                sortOptions = stashGallerySortOptions(),
                pageSizeOptions = defaultStashDiscoveryPageSizeOptions(),
                emptyFilter = StashGalleryFilterState(),
                entitySections = GalleryEntityFilterKind.entries.map { kind ->
                    GalleryEntitySectionSpec(
                        key = kind.name,
                        title = kind.title(),
                        searchLabel = kind.searchLabel(),
                        selected = { kind.selectedFrom(it) },
                        withSelected = { filter, picked -> kind.withSelected(filter, picked) },
                        search = { query -> searchEntities(kind, query) },
                        allowTyped = kind == GalleryEntityFilterKind.ParentFolders,
                    )
                },
                rating = { it.ratingRange },
                withRating = { filter, range -> filter.copy(ratingRange = range) },
                chips = { filter ->
                    filter.activeFilterChips().map { chip ->
                        GalleryFilterChipSpec(chip.category.name, chip.label, chip.category.gallerySectionKey()) {
                            clearStashGalleryFilterCategory(it, chip.category)
                        }
                    }
                },
                localSaved = savedGalleryFilters.map { GallerySavedFilterOption(it.id, it.name, it.filterState) },
                serverFilters = routeState.serverGalleryFilters,
                savedRefId = { it.savedFilter?.id },
                applyServer = { filter, server -> filter.withServerSavedFilter(server) },
                clearSaved = { it.copy(savedFilter = null) },
                onSaveFilter = { name, filter ->
                    scope.launch { localLibraryRepository.saveGalleryFilter(name = name, filterState = filter, overwriteExisting = true) }
                },
                onDeleteSavedFilter = { id -> scope.launch { localLibraryRepository.deleteSavedGalleryFilter(id) } },
                countResults = { draft ->
                    client?.findGalleryCardsPage(
                        perPage = 1,
                        query = pageState.query.ifBlank { null },
                        sort = draft.sort.serverValue,
                        direction = draft.direction,
                        galleryFilter = draft.filter,
                    )?.totalCount
                },
                onApply = ::applyGalleryDraft,
                onDismiss = onDismiss,
                initialSection = section,
                actions = GallerySelectionActions(
                    selectionCount = gallerySelectionState.selectedCount,
                    visibleCount = pageState.galleries.size,
                    onSelectAll = { gallerySelectionState = gallerySelectionState.selectVisibleGalleries(visibleGalleryIds) },
                    onInvert = { gallerySelectionState = gallerySelectionState.invertVisibleSelection(visibleGalleryIds) },
                    onOpenSelection = {
                        gallerySelectionState.selectedOpenRequest(pageState.galleries)?.let { request ->
                            openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
                        }
                    },
                    onOpenRandom = {
                        gallerySelectionState.randomOpenRequest(pageState.galleries, Random.nextInt())?.let { request ->
                            openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
                        }
                    },
                    onClear = { gallerySelectionState = gallerySelectionState.clear() },
                ),
            )
        }
    }

    GalleryContent(
        isFoldLikeLayout = isFoldLikeLayout,
        browseMode = browseMode,
        onSelectBrowseMode = { mode -> selectBrowseMode(mode) },
        showBrowseModeSwitch = forcedBrowseMode == null,
        inputText = if (browseMode == StashGalleryBrowseMode.Images) imageInputText else galleryInputText,
        onInputTextChange = { text ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageInputText = text
            } else {
                galleryInputText = text
            }
        },
        onClearInput = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageInputText = ""
                imageRequestSerial += 1L
                imagePageState = imagePageState.withQuery("")
            } else {
                galleryInputText = ""
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                pageState = pageState.withQuery("")
            }
        },
        pageState = pageState,
        imagePageState = imagePageState,
        gallerySelectionState = gallerySelectionState,
        serverProfile = profile,
        modifier = modifier,
        onRetry = {
            if (pageState.galleries.isEmpty()) {
                reloadToken++
            } else if (!pageState.isLoading) {
                loadPage(pageState.nextPage)
            }
        },
        onRetryImages = {
            if (imagePageState.images.isEmpty()) {
                imageReloadToken++
            } else if (!imagePageState.isLoading) {
                loadGlobalImagesPage(imagePageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loadPage(pageState.nextPage)
            }
        },
        onLoadMoreImages = {
            if (!imagePageState.isLoading && imagePageState.hasMore) {
                loadGlobalImagesPage(imagePageState.nextPage)
            }
        },
        onOpenGallery = { gallery ->
            val tapResult = gallerySelectionState.handleCardTap(gallery.id)
            gallerySelectionState = tapResult.state
            if (tapResult.shouldOpenGallery) {
                onOpenGallery(gallery.id)
            }
        },
        onOpenImage = { index, images -> onOpenPhoto(index, images) },
        onLongPressGallery = { gallery ->
            gallerySelectionState = gallerySelectionState.selectFromLongPress(gallery.id)
        },
        onOpenSettings = onOpenSettings,
        onSelectSort = { sortOption ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.forSort(sortOption))
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.forSort(sortOption))
            }
        },
        onToggleSortDirection = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(
                    imagePageState.withSortDirection(
                        if (imagePageState.sortDirection == StashSortDirection.Desc) {
                            StashSortDirection.Asc
                        } else {
                            StashSortDirection.Desc
                        },
                    ),
                )
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(
                    pageState.withSortDirection(
                        if (pageState.sortDirection == StashSortDirection.Desc) {
                            StashSortDirection.Asc
                        } else {
                            StashSortDirection.Desc
                        },
                    ),
                )
            }
        },
        onRandomAction = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.withRandomSeed())
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.withRandomSeed())
            }
        },
        onSelectPageSize = { pageSize ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.withPageSize(pageSize))
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.withPageSize(pageSize))
            }
        },
        onSelectDisplayMode = { displayMode ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                applyImageToolbarPageState(imagePageState.withDisplayMode(displayMode))
            } else {
                applyGalleryToolbarPageState(pageState.withDisplayMode(displayMode))
            }
        },
        onClearSelection = { gallerySelectionState = gallerySelectionState.clear() },
        onSelectVisibleGalleries = {
            gallerySelectionState = gallerySelectionState.selectVisibleGalleries(visibleGalleryIds)
        },
        onInvertVisibleSelection = {
            gallerySelectionState = gallerySelectionState.invertVisibleSelection(visibleGalleryIds)
        },
        onOpenSelectedGallery = {
            gallerySelectionState.selectedOpenRequest(pageState.galleries)?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenFirstVisibleGallery = {
            gallerySelectionState.toolbarOpenFirstRequest(pageState.galleries)?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenRandomVisibleGallery = {
            gallerySelectionState.randomOpenRequest(pageState.galleries, Random.nextInt())?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenEntityFilter = ::openEntityFilter,
        onOpenImageEntityFilter = ::openImageEntityFilter,
        onOpenSavedFilters = {
            savedGalleryFilterName = pageState.galleryFilter.quickSavedGalleryFilterName()
            showSavedFilterSheet = true
        },
        onOpenSavedImageFilters = {
            savedImageFilterName = imagePageState.imageFilter.quickSavedImageFilterName()
            showSavedImageFilterSheet = true
        },
        onClearFilterCategory = { category ->
            applyGalleryFilter(clearStashGalleryFilterCategory(pageState.galleryFilter, category))
        },
        onClearImageFilterCategory = { category ->
            applyImageFilter(clearStashImageFilterCategory(imagePageState.imageFilter, category))
        },
        onOpenLinkedGallery = onOpenGallery,
        filterScreen = filterScreen,
    )

    activeEntityFilter?.let { kind ->
        StashEntityFilterSheet(
            title = kind.title(),
            searchLabel = kind.searchLabel(),
            selectedEntities = entityDraft,
            availableEntities = entityOptions,
            searchQuery = entitySearchQuery,
            isLoading = entityOptionsLoading,
            onSearchQueryChange = { entitySearchQuery = it },
            onToggleEntity = { entity -> entityDraft = entityDraft.toggleGalleryEntity(entity) },
            onReset = { entityDraft = emptyList() },
            onApply = { applyEntityFilter(kind, entityDraft) },
            onDismiss = { activeEntityFilter = null },
            allowTypedOption = kind == GalleryEntityFilterKind.ParentFolders,
        )
    }

    activeImageEntityFilter?.let { kind ->
        StashEntityFilterSheet(
            title = kind.title(),
            searchLabel = kind.searchLabel(),
            selectedEntities = entityDraft,
            availableEntities = entityOptions,
            searchQuery = entitySearchQuery,
            isLoading = entityOptionsLoading,
            onSearchQueryChange = { entitySearchQuery = it },
            onToggleEntity = { entity -> entityDraft = entityDraft.toggleGalleryEntity(entity) },
            onReset = { entityDraft = emptyList() },
            onApply = { applyImageEntityFilter(kind, entityDraft) },
            onDismiss = { activeImageEntityFilter = null },
            allowTypedOption = false,
        )
    }

    if (showSavedFilterSheet) {
        StashGallerySavedFilterSheet(
            savedFilters = savedGalleryFilters,
            recentFilters = recentGalleryFilters,
            currentFilter = pageState.galleryFilter,
            savedFilterName = savedGalleryFilterName,
            onSavedFilterNameChange = { savedGalleryFilterName = it },
            onApplyRecentFilter = { filter -> applyGalleryFilter(filter) },
            onApplySavedFilter = ::applySavedGalleryFilter,
            onSaveCurrentFilter = { name, filter -> saveCurrentGalleryFilter(name, filter, overwriteExisting = true) },
            onQuickSaveCurrentFilter = { name, filter -> saveCurrentGalleryFilter(name, filter, overwriteExisting = false) },
            onDeleteSavedFilter = { savedFilter -> scope.launch { localLibraryRepository.deleteSavedGalleryFilter(savedFilter.id) } },
            onDismiss = { showSavedFilterSheet = false },
        )
    }

    if (showSavedImageFilterSheet) {
        StashImageSavedFilterSheet(
            savedFilters = savedImageFilters,
            recentFilters = recentImageFilters,
            currentFilter = imagePageState.imageFilter,
            savedFilterName = savedImageFilterName,
            onSavedFilterNameChange = { savedImageFilterName = it },
            onApplyRecentFilter = { filter -> applyImageFilter(filter) },
            onApplySavedFilter = ::applySavedImageFilter,
            onSaveCurrentFilter = { name, filter -> saveCurrentImageFilter(name, filter, overwriteExisting = true) },
            onQuickSaveCurrentFilter = { name, filter -> saveCurrentImageFilter(name, filter, overwriteExisting = false) },
            onDeleteSavedFilter = { savedFilter -> scope.launch { localLibraryRepository.deleteSavedImageFilter(savedFilter.id) } },
            onDismiss = { showSavedImageFilterSheet = false },
        )
    }
}

@Composable
internal fun GalleryContent(
    isFoldLikeLayout: Boolean,
    browseMode: StashGalleryBrowseMode,
    onSelectBrowseMode: (StashGalleryBrowseMode) -> Unit,
    showBrowseModeSwitch: Boolean = true,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    onClearInput: () -> Unit,
    pageState: StashGalleryGridPageState,
    imagePageState: StashGalleryGlobalImageGridPageState,
    gallerySelectionState: GallerySelectionState,
    serverProfile: StashServerProfile?,
    onRetry: () -> Unit,
    onRetryImages: () -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreImages: () -> Unit,
    onOpenGallery: (GalleryCardModel) -> Unit,
    onOpenImage: (Int, List<GalleryImageModel>) -> Unit,
    onLongPressGallery: (GalleryCardModel) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSort: (StashGallerySortOption) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRandomAction: () -> Unit,
    onSelectPageSize: (Int) -> Unit,
    onSelectDisplayMode: (StashGalleryDisplayMode) -> Unit,
    onClearSelection: () -> Unit,
    onSelectVisibleGalleries: () -> Unit,
    onInvertVisibleSelection: () -> Unit,
    onOpenSelectedGallery: () -> Unit,
    onOpenFirstVisibleGallery: () -> Unit,
    onOpenRandomVisibleGallery: () -> Unit,
    onOpenEntityFilter: (GalleryEntityFilterKind) -> Unit,
    onOpenImageEntityFilter: (ImageEntityFilterKind) -> Unit,
    onOpenSavedFilters: () -> Unit,
    onOpenSavedImageFilters: () -> Unit,
    onClearFilterCategory: (StashGalleryFilterCategory) -> Unit,
    onClearImageFilterCategory: (StashImageFilterCategory) -> Unit,
    onOpenLinkedGallery: (String) -> Unit,
    filterScreen: @Composable (section: String?, onDismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact
    val gridGap = StashSpacing.CardGap
    val bottomContentPadding = 96.dp
    val layoutPolicy = stashGalleryGridLayoutPolicy(pageState.displayMode, isFoldLikeLayout)
    val columns = layoutPolicy.columns
    val thumbnailHeight = layoutPolicy.thumbnailHeightDp.dp
    val galleries = pageState.galleries
    val images = imagePageState.images
    val imageLayoutPolicy = stashGalleryImageGridLayoutPolicy(imagePageState.displayMode, isFoldLikeLayout)
    val imageColumns = imageLayoutPolicy.columns
    val imageThumbnailHeight = imageLayoutPolicy.thumbnailHeightDp.dp
    val headerPolicy = stashGalleryTopLevelHeaderPolicy()
    val toolbarPolicy = stashGalleryMediaToolbarPolicy(browseMode)
    val galleryGridState = rememberLazyGridState()
    val imageGridState = rememberLazyGridState()
    val imageStaggeredState = rememberLazyStaggeredGridState()
    val isImageMode = browseMode == StashGalleryBrowseMode.Images
    val headerState = rememberStashCollapsingHeaderState()
    var filterScreenOpen by rememberSaveable { mutableStateOf(false) }
    var filterScreenSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun openFilter(section: String?) {
        filterScreenSection = section
        filterScreenOpen = true
    }
    if (filterScreenOpen) filterScreen(filterScreenSection) { filterScreenOpen = false }

    val displayMode = if (isImageMode) imagePageState.displayMode else pageState.displayMode
    val isLarge = displayMode == StashGalleryDisplayMode.List
    val screenWidthDp = gomeng.dev.stashplayer.core.ui.components.stashAvailableWidthDp()
    val visibleCount = if (isImageMode) images.size else galleries.size
    val totalCount = if (isImageMode) imagePageState.totalCount else pageState.totalCount
    val chips = if (isImageMode) {
        imagePageState.imageFilter.activeFilterChips().map { chip ->
            StashHeaderChip(
                key = chip.category.name,
                label = chip.label,
                onClick = { openFilter(chip.category.imageSectionKey()) },
                onClear = { onClearImageFilterCategory(chip.category) },
            )
        }
    } else {
        pageState.galleryFilter.activeFilterChips().map { chip ->
            StashHeaderChip(
                key = chip.category.name,
                label = chip.label,
                onClick = { openFilter(chip.category.gallerySectionKey()) },
                onClear = { onClearFilterCategory(chip.category) },
            )
        }
    }

    StashBrowseHeaderScaffold(
        state = headerState,
        searchValue = inputText,
        onSearchChange = onInputTextChange,
        onClearSearch = onClearInput,
        filterCount = if (isImageMode) imagePageState.imageFilter.activeFilterCount else pageState.galleryFilter.activeFilterCount,
        onOpenFilter = { openFilter(null) },
        layout = if (isLarge) StashBrowseLayout.Large else StashBrowseLayout.Compact,
        onToggleLayout = { onSelectDisplayMode(if (isLarge) StashGalleryDisplayMode.Grid else StashGalleryDisplayMode.List) },
        horizontalPadding = horizontalPadding,
        enabled = serverProfile != null,
        leadingControls = if (!isImageMode && gallerySelectionState.selectedCount > 0) {
            {
                StashSelectionPill(
                    count = gallerySelectionState.selectedCount,
                    onClick = { openFilter(GALLERY_SECTION_ACTIONS) },
                    onClear = onClearSelection,
                )
            }
        } else {
            null
        },
        chips = chips,
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        val top = padding.calculateTopPadding()
        val countLabel: @Composable () -> Unit = {
            if (visibleCount > 0 || totalCount != null) {
                Text(
                    text = stringResource(
                        if (isImageMode) R.string.gallery_global_images_result_count_label else R.string.gallery_result_count_label,
                        visibleCount,
                        totalCount ?: visibleCount,
                    ),
                    modifier = Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when {
            serverProfile == null -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_requires_server_title),
                    message = stringResource(R.string.gallery_requires_server_message),
                    primaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(top = top).padding(horizontal = horizontalPadding),
                onPrimaryAction = onOpenSettings,
            )

            isImageMode && imagePageState.isLoading && visibleCount == 0 -> StashMediaGridSkeleton(
                columns = if (isLarge) 1 else if (isFoldLikeLayout) 4 else 3,
                mediaAspectRatio = if (isLarge) 4f / 5f else 1f,
                horizontalPadding = if (isLarge) horizontalPadding else 2.dp,
                gap = if (isLarge) StashSpacing.CardGap else 3.dp,
                rows = 6,
                textLines = if (isLarge) 1 else 0,
                modifier = Modifier.padding(top = top + StashSpacing.CardGap),
            )

            isImageMode && imagePageState.error != null && visibleCount == 0 -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_global_images_load_failed_title),
                    message = imagePageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(top = top).padding(horizontal = horizontalPadding),
                onRetry = onRetryImages,
                onSecondaryAction = onOpenSettings,
            )

            isImageMode && visibleCount == 0 -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_global_images_no_results_title),
                    message = stringResource(R.string.gallery_global_images_no_results_message),
                ),
                modifier = Modifier.padding(top = top).padding(horizontal = horizontalPadding),
            )

            isImageMode -> {
                val photoGap = if (isLarge) StashSpacing.CardGap else 3.dp
                if (!isLarge) {
                    GalleryPhotoGrid(
                        images = images,
                        serverProfile = serverProfile,
                        defaultColumns = if (isFoldLikeLayout) 4 else 3,
                        onOpen = { index -> onOpenImage(index, images) },
                        state = imageStaggeredState,
                        dateLabel = when (imagePageState.sortOption.serverValue) {
                            "date" -> { image -> galleryMonthLabel(image.date) }
                            "created_at" -> { image -> galleryMonthLabel(image.createdAt) }
                            else -> null
                        },
                        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = top, bottom = bottomContentPadding),
                        header = {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Box(Modifier.padding(horizontal = horizontalPadding - 2.dp)) { countLabel() }
                            }
                        },
                        footer = {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                GalleryGlobalImageFooter(
                                    pageState = imagePageState,
                                    onRetry = onRetryImages,
                                    onLoadMore = onLoadMoreImages,
                                )
                            }
                        },
                    )
                } else LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isLarge) 1 else if (isFoldLikeLayout) 4 else 3),
                    state = imageGridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isLarge) horizontalPadding else 2.dp,
                        end = if (isLarge) horizontalPadding else 2.dp,
                        top = top,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(photoGap),
                    horizontalArrangement = Arrangement.spacedBy(photoGap),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "count") {
                        Box(Modifier.padding(horizontal = if (isLarge) 0.dp else horizontalPadding - 2.dp)) { countLabel() }
                    }
                    itemsIndexed(images, key = { _, image -> image.id }, contentType = { _, _ -> "photo" }) { index, image ->
                        if (isLarge) {
                            GalleryPhotoLargeCard(
                                image = image,
                                serverProfile = serverProfile,
                                onClick = { onOpenImage(index, images) },
                            )
                        } else {
                            GalleryPhotoTile(
                                image = image,
                                serverProfile = serverProfile,
                                onClick = { onOpenImage(index, images) },
                            )
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GalleryGlobalImageFooter(
                            pageState = imagePageState,
                            onRetry = onRetryImages,
                            onLoadMore = onLoadMoreImages,
                        )
                    }
                }
            }

            pageState.isLoading && galleries.isEmpty() -> StashMediaGridSkeleton(
                columns = if (isLarge) 1 else columns,
                mediaAspectRatio = 4f / 3f,
                horizontalPadding = horizontalPadding,
                rows = 4,
                modifier = Modifier.padding(top = top + StashSpacing.CardGap),
            )

            pageState.error != null && galleries.isEmpty() -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_load_failed_title),
                    message = pageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(top = top).padding(horizontal = horizontalPadding),
                onRetry = onRetry,
                onSecondaryAction = onOpenSettings,
            )

            galleries.isEmpty() -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_no_results_title),
                    message = stringResource(R.string.gallery_no_results_message),
                ),
                modifier = Modifier.padding(top = top).padding(horizontal = horizontalPadding),
            )

            else -> {
                val largeCoverHeight = ((screenWidthDp - horizontalPadding.value * 2) * 3f / 4f).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isLarge) 1 else columns),
                    state = galleryGridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = top,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(StashSpacing.CardGap),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "count") { countLabel() }
                    items(galleries, key = { it.id }, contentType = { "gallery" }) { gallery ->
                        GalleryCard(
                            gallery = gallery,
                            serverProfile = serverProfile,
                            thumbnailHeight = if (isLarge) largeCoverHeight else thumbnailHeight,
                            // Both layouts use the cover-on-top card; Large just makes it one big column.
                            displayMode = StashGalleryDisplayMode.Grid,
                            isSelected = gallery.id in gallerySelectionState.selectedGalleryIds,
                            onClick = { onOpenGallery(gallery) },
                            onLongClick = { onLongPressGallery(gallery) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GalleryFooter(
                            pageState = pageState,
                            onRetry = onRetry,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GalleryFooter(
    pageState: StashGalleryGridPageState,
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
                text = stringResource(R.string.gallery_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
