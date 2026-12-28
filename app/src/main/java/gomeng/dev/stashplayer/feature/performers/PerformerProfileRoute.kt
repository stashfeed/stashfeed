package gomeng.dev.stashplayer.feature.performers

import gomeng.dev.stashplayer.feature.feed.FeedGalleryImages
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import android.content.Intent
import android.net.Uri
import gomeng.dev.stashplayer.feature.downloads.StashDownloads
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.derivedStateOf
import gomeng.dev.stashplayer.feature.edit.QuickIdentifySheet
import gomeng.dev.stashplayer.feature.edit.IdentifyTarget
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.StashSenseAvailability
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpace
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashPrimaryButton
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.blur
import gomeng.dev.stashplayer.core.ui.components.stashSharedElement
import androidx.compose.material3.Surface
import gomeng.dev.stashplayer.core.model.FeedGallery
import gomeng.dev.stashplayer.core.model.FeedScene
import gomeng.dev.stashplayer.core.model.HomeFeedItem
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.clearStashImageFilterCategory
import gomeng.dev.stashplayer.core.model.stashImageSortOptions
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.ui.components.StashBrowseFilterRow
import gomeng.dev.stashplayer.core.ui.components.StashBrowseLayout
import gomeng.dev.stashplayer.core.ui.components.StashHeaderChip
import gomeng.dev.stashplayer.core.ui.discovery.StashVideoFilterDraft
import gomeng.dev.stashplayer.core.ui.discovery.StashVideoFilterScreen
import gomeng.dev.stashplayer.core.ui.discovery.headerChips
import gomeng.dev.stashplayer.core.ui.theme.LocalStashStyleTokens
import gomeng.dev.stashplayer.feature.feed.FeedLightboxRequest
import gomeng.dev.stashplayer.feature.feed.GalleryPost
import gomeng.dev.stashplayer.feature.feed.rememberFeedAutoplay
import gomeng.dev.stashplayer.feature.feed.feedInlineVideoFor
import gomeng.dev.stashplayer.feature.feed.PostCard
import gomeng.dev.stashplayer.feature.feed.ScenePost
import gomeng.dev.stashplayer.feature.gallery.GalleryEntitySectionSpec
import gomeng.dev.stashplayer.feature.gallery.GalleryFilterChipSpec
import gomeng.dev.stashplayer.feature.gallery.GalleryFilterDraft
import gomeng.dev.stashplayer.feature.gallery.GalleryLikeFilterScreen
import gomeng.dev.stashplayer.feature.gallery.GalleryPhotoLargeCard
import gomeng.dev.stashplayer.feature.gallery.GalleryPhotoTile
import gomeng.dev.stashplayer.feature.gallery.ImageEntityFilterKind
import gomeng.dev.stashplayer.feature.gallery.imageSectionKey
import gomeng.dev.stashplayer.feature.gallery.searchLabel
import gomeng.dev.stashplayer.feature.gallery.selectedFrom
import gomeng.dev.stashplayer.feature.gallery.title
import gomeng.dev.stashplayer.feature.gallery.withSelected
import gomeng.dev.stashplayer.feature.shorts.ForYouRatingDialog
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.PerformerDetailModel
import gomeng.dev.stashplayer.core.model.PerformerFeedItem
import gomeng.dev.stashplayer.core.model.PerformerSceneSort
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.components.SceneCard
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.launch

/** The grid has 12 lanes so feed posts, scene cards and photo tiles can use different column counts. */
private const val PROFILE_GRID_LANES = 12
private const val PROFILE_LOAD_MORE_THRESHOLD = 6

@Composable
fun PerformerProfileRoute(
    performerId: String,
    isFoldLikeLayout: Boolean,
    onNavigateBack: () -> Unit,
    onOpenScene: (sceneId: String, scenes: List<SceneCardModel>, shuffle: Boolean) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenPhoto: (index: Int, images: List<GalleryImageModel>) -> Unit,
    onOpenPerformer: (String) -> Unit = {},
    onOpenLightbox: (FeedLightboxRequest) -> Unit = {},
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val profile by settingsRepository.serverProfile.collectAsState(initial = null)
    val viewModel: PerformerProfileViewModel = viewModel()
    val snackbarHostState = remember { SnackbarHostState() }
    var identifyTarget by remember { mutableStateOf<IdentifyTarget?>(null) }
    val senseInstalled by StashSenseAvailability.installed.collectAsState()
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val tokens = LocalStashStyleTokens.current
    val horizontalPadding = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact
    val isFeed = viewModel.tab == PerformerProfileTab.Feed
    // Feed posts run edge to edge like on Home; everything else keeps the screen padding.
    val itemPadding = if (isFeed) Modifier.padding(horizontal = horizontalPadding) else Modifier
    val feedSpan = if (isFoldLikeLayout) 6 else PROFILE_GRID_LANES
    val sceneLarge = viewModel.sceneLayout == StashBrowseLayout.Large
    val photoLarge = viewModel.photoLayout == StashBrowseLayout.Large
    val sceneSpan = when {
        sceneLarge -> if (isFoldLikeLayout) 6 else PROFILE_GRID_LANES
        isFoldLikeLayout -> 4
        else -> 6
    }
    val photoSpan = when {
        photoLarge -> if (isFoldLikeLayout) 6 else PROFILE_GRID_LANES
        isFoldLikeLayout -> 3
        else -> 4
    }
    val screenWidthDp = gomeng.dev.stashplayer.core.ui.components.stashAvailableWidthDp()
    val largeSceneThumbnailHeight = ((screenWidthDp - horizontalPadding.value * 2) * 9f / 16f).dp
    var ratingTarget by remember { mutableStateOf<SceneCardModel?>(null) }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var filterSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun openFilter(section: String?) {
        filterSection = section
        filterOpen = true
    }

    LaunchedEffect(profile, performerId) {
        profile?.let { viewModel.bind(it, performerId) }
    }

    val feedItems = viewModel.feedState.merge.emitted
    val feedVideos = remember(feedItems) {
        feedItems.filterIsInstance<PerformerFeedItem.Scene>().mapNotNull { item ->
            feedInlineVideoFor(item.scene.id, item.feed?.previewUrl)?.let { item.key to it }
        }.toMap()
    }
    // Only the Feed tab plays inline; its post keys are the only ones the lookup knows.
    val feedVideo = rememberFeedAutoplay(gridState, profile) { key -> if (viewModel.tab == PerformerProfileTab.Feed) feedVideos[key] else null }
    val sceneState = viewModel.scenes.state
    val photoState = viewModel.photos.state
    val activeItemCount = when (viewModel.tab) {
        PerformerProfileTab.Feed -> feedItems.size
        PerformerProfileTab.Scenes -> sceneState.items.size
        PerformerProfileTab.Photos -> photoState.items.size
        PerformerProfileTab.Online -> viewModel.online.videos.state.items.size
        PerformerProfileTab.Info -> 0
    }

    val downloads by StashDownloads.items.collectAsState()
    LaunchedEffect(viewModel.tab, profile, performerId) {
        if (viewModel.tab == PerformerProfileTab.Online && profile != null) {
            StashDownloads.attach(context)
            viewModel.online.ensureLoaded()
        }
    }

    LaunchedEffect(gridState, viewModel.tab, activeItemCount) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - PROFILE_LOAD_MORE_THRESHOLD
        }.collect { nearEnd ->
            if (!nearEnd) return@collect
            when (viewModel.tab) {
                PerformerProfileTab.Feed -> viewModel.loadMoreFeed()
                PerformerProfileTab.Scenes -> viewModel.scenes.loadNext()
                PerformerProfileTab.Photos -> viewModel.photos.loadNext()
                PerformerProfileTab.Online -> viewModel.online.loadMore()
                PerformerProfileTab.Info -> Unit
            }
        }
    }

    identifyTarget?.let { target ->
        profile?.let { activeProfile ->
            QuickIdentifySheet(target = target, profile = activeProfile, onChanged = {}, onDismiss = { identifyTarget = null })
        }
    }
    ratingTarget?.let { target ->
        ForYouRatingDialog(
            scene = target,
            onRate = { rating100 ->
                ratingTarget = null
                viewModel.rateScene(target, rating100)
            },
            onDismiss = { ratingTarget = null },
        )
    }

    if (filterOpen) {
        val client = profile?.let { StashGraphQlClient(it) }
        when (viewModel.tab) {
            PerformerProfileTab.Photos -> GalleryLikeFilterScreen(
                initial = GalleryFilterDraft(viewModel.photoSort, viewModel.photoDirection, 0, viewModel.photoFilter),
                sortOptions = stashImageSortOptions(),
                pageSizeOptions = emptyList(),
                emptyFilter = StashImageFilterState(),
                entitySections = listOf(ImageEntityFilterKind.Tags, ImageEntityFilterKind.Studios, ImageEntityFilterKind.Galleries).map { kind ->
                    GalleryEntitySectionSpec(
                        key = kind.name,
                        title = kind.title(),
                        searchLabel = kind.searchLabel(),
                        selected = { kind.selectedFrom(it) },
                        withSelected = { filter, picked -> kind.withSelected(filter, picked) },
                        search = { query ->
                            when (kind) {
                                ImageEntityFilterKind.Studios -> client?.findStudios(query = query).orEmpty()
                                ImageEntityFilterKind.Galleries -> client?.findGalleryCardsPage(
                                    perPage = 40,
                                    query = query,
                                    sort = "title",
                                    direction = StashSortDirection.Asc,
                                    galleryFilter = StashGalleryFilterState(performers = listOf(StashSelectedEntity(performerId, performerId))),
                                )?.galleries?.map { StashSelectedEntity(it.id, it.title) }.orEmpty()
                                else -> client?.findTags(query = query)?.map { StashSelectedEntity(it.id, it.name) }.orEmpty()
                            }
                        },
                    )
                },
                rating = { it.ratingRange },
                withRating = { filter, range -> filter.copy(ratingRange = range) },
                chips = { filter -> filter.photoChips() },
                localSaved = emptyList(),
                serverFilters = emptyList(),
                savedRefId = { null },
                applyServer = { filter, _ -> filter },
                clearSaved = { it },
                onSaveFilter = { _, _ -> },
                onDeleteSavedFilter = {},
                countResults = viewModel::countPhotos,
                onApply = viewModel::applyPhotoDraft,
                onDismiss = { filterOpen = false },
                initialSection = filterSection,
                allowSaving = false,
            )
            else -> StashVideoFilterScreen(
                initial = StashVideoFilterDraft(viewModel.sceneSort, viewModel.sceneDirection, null, viewModel.sceneFilter),
                sortOptions = PerformerSceneSort.entries,
                sortLabel = { stashString(it.labelRes) },
                pageSizeOptions = null,
                searchTags = { query -> client?.findTags(query = query)?.map { StashSelectedEntity(it.id, it.name) }.orEmpty() },
                searchPerformers = null,
                searchStudios = { query -> client?.findStudios(query = query).orEmpty() },
                countResults = viewModel::countScenes,
                onApply = viewModel::applySceneDraft,
                onDismiss = { filterOpen = false },
                initialSection = filterSection,
                showRandom = false,
                showLocal = false,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(PROFILE_GRID_LANES),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isFeed) 0.dp else horizontalPadding,
                end = if (isFeed) 0.dp else horizontalPadding,
                bottom = StashSpacing.BottomContentPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(StashSpacing.CardGap),
            verticalArrangement = Arrangement.spacedBy(if (isFeed) tokens.feedPostGap else StashSpacing.CardGap),
        ) {
            val fullSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

            // Once the performer loaded, the back button sits on the hero photo instead.
            if (viewModel.detailState !is PerformerDetailState.Ready) item(key = "top_bar", span = fullSpan) {
                Row(modifier = itemPadding, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stashString(R.string.performer_back))
                    }
                }
            }

            when (val detail = viewModel.detailState) {
                PerformerDetailState.Loading -> item(key = "header_loading", span = fullSpan) {
                    PagedFooter(isLoading = true, error = null, onRetry = {})
                }
                is PerformerDetailState.Failed -> item(key = "header_error", span = fullSpan) {
                    StashErrorState(
                        state = StashErrorStateModel(title = stashString(R.string.performer_load_failed), message = detail.message),
                        modifier = itemPadding,
                        onRetry = viewModel::loadDetail,
                    )
                }
                PerformerDetailState.NotFound -> item(key = "header_missing", span = fullSpan) {
                    StashEmptyState(
                        state = StashEmptyStateModel(title = stashString(R.string.performer_not_found), message = ""),
                        modifier = itemPadding,
                    )
                }
                is PerformerDetailState.Ready -> item(key = "header", span = fullSpan) {
                    Box(itemPadding) {
                        PerformerHeader(
                            detail = detail.detail,
                            onNavigateBack = onNavigateBack,
                            // The hero runs edge to edge whatever padding the tab's grid uses.
                            heroBleed = horizontalPadding,
                            serverProfile = profile,
                            onOpenTab = { viewModel.tab = it },
                            isUpdatingFollow = viewModel.isUpdatingFollow,
                            onToggleFollow = {
                                viewModel.toggleFollow { message ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(stashString(R.string.performer_follow_failed, message))
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // The tabs stay at the top while you scroll; once the hero is gone, back and the name join them.
            stickyHeader(key = "tabs") {
                val collapsed by remember { derivedStateOf { gridState.firstVisibleItemIndex > 0 } }
                val name = (viewModel.detailState as? PerformerDetailState.Ready)?.detail?.card?.name
                Column(
                    Modifier
                        .fillMaxWidth()
                        .bleedHorizontally(if (isFeed) 0.dp else horizontalPadding)
                        .background(MaterialTheme.colorScheme.background)
                        .animateContentSize(),
                ) {
                    if (collapsed && name != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(48.dp)) {
                            IconButton(onClick = onNavigateBack) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stashString(R.string.performer_back))
                            }
                            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TabRow(
                        selectedTabIndex = viewModel.tab.ordinal,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        PerformerProfileTab.entries.forEach { entry ->
                            // Without Tab's own side padding five names fit on a phone.
                            Tab(
                                selected = viewModel.tab == entry,
                                onClick = {
                                    viewModel.tab = entry
                                    // From far down another tab, start the new one at its top (tabs pinned).
                                    if (gridState.firstVisibleItemIndex > 1) scope.launch { gridState.scrollToItem(1) }
                                },
                            ) {
                                Text(
                                    when (entry) {
                                        PerformerProfileTab.Feed -> stashString(R.string.performer_tab_feed)
                                        PerformerProfileTab.Scenes -> stashString(R.string.performer_tab_scenes)
                                        PerformerProfileTab.Photos -> stashString(R.string.performer_tab_photos)
                                        PerformerProfileTab.Online -> stashString(R.string.performer_tab_online)
                                        PerformerProfileTab.Info -> stashString(R.string.performer_tab_info)
                                    },
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            when (viewModel.tab) {
                PerformerProfileTab.Feed -> {
                    val feedScenes = feedItems.filterIsInstance<PerformerFeedItem.Scene>().map { viewModel.sceneOverrides[it.scene.id] ?: it.scene }
                    itemsIndexed(
                        feedItems,
                        key = { _, item -> item.key },
                        span = { _, _ -> GridItemSpan(feedSpan) },
                        contentType = { _, item -> if (item is PerformerFeedItem.Scene) "post" else "gallery" },
                    ) { _, item ->
                        PostCard(tokens) {
                            when (item) {
                                is PerformerFeedItem.Scene -> {
                                    val scene = viewModel.sceneOverrides[item.scene.id] ?: item.scene
                                    val feedScene = (item.feed ?: FeedScene(scene = scene, performers = emptyList(), createdAt = item.createdAt, date = item.date))
                                        .copy(scene = scene)
                                    ScenePost(
                                        post = HomeFeedItem.Post(feedScene, isRepost = false),
                                        serverProfile = profile,
                                        tokens = tokens,
                                        onOpen = { onOpenScene(scene.id, feedScenes, false) },
                                        onOpenPerformer = { id -> if (id != performerId) onOpenPerformer(id) },
                                        onRate = { ratingTarget = scene },
                                        onAddO = { viewModel.addO(scene) },
                                        onRemoveO = { viewModel.removeO(scene) },
                                        inlineVideo = feedVideo,
                                        onIdentify = if (senseInstalled == true) {
                                            { identifyTarget = IdentifyTarget(EditableKind.Scene, scene.id) }
                                        } else null,
                                    )
                                }
                                is PerformerFeedItem.Photos -> {
                                    // Shown like a gallery post, with exactly these photos.
                                    val first = item.images.first()
                                    val title = item.galleryTitle ?: stashString(R.string.performer_feed_photos_title, item.createdAt.take(10))
                                    val feedGallery = FeedGallery(
                                        gallery = GalleryCardModel(id = item.key, title = title, coverUrl = first.thumbnailUrl, imageCount = item.images.size),
                                        performers = item.performers,
                                        createdAt = item.createdAt,
                                    )
                                    GalleryPost(
                                        post = HomeFeedItem.GalleryPost(feedGallery, photos = item.images),
                                        images = FeedGalleryImages(images = item.images, hasMore = false),
                                        serverProfile = profile,
                                        tokens = tokens,
                                        onNeedImages = {},
                                        onNeedMoreImages = {},
                                        onOpenPhoto = { index, onClosed ->
                                            onOpenLightbox(
                                                FeedLightboxRequest(
                                                    title = title,
                                                    startIndex = index,
                                                    totalCount = item.images.size,
                                                    images = { item.images },
                                                    onNeedMore = {},
                                                    onClosed = onClosed,
                                                ),
                                            )
                                        },
                                        onOpenGallery = item.galleryId?.let { galleryId -> { onOpenGallery(galleryId) } },
                                        onOpenPerformer = { id -> if (id != performerId) onOpenPerformer(id) },
                                        onIdentify = if (senseInstalled == true) {
                                            { imageId -> identifyTarget = IdentifyTarget(EditableKind.Image, imageId ?: first.id) }
                                        } else null,
                                    )
                                }
                                is PerformerFeedItem.Gallery -> {
                                    val feedGallery = item.feed ?: FeedGallery(gallery = item.gallery, performers = emptyList(), createdAt = item.createdAt)
                                    val galleryId = item.gallery.id
                                    GalleryPost(
                                        post = HomeFeedItem.GalleryPost(feedGallery),
                                        images = viewModel.galleryImages[galleryId],
                                        serverProfile = profile,
                                        tokens = tokens,
                                        onNeedImages = { viewModel.galleryImages.ensure(galleryId) },
                                        onNeedMoreImages = { viewModel.galleryImages.loadMore(galleryId) },
                                        onOpenPhoto = { index, onClosed ->
                                            onOpenLightbox(
                                                FeedLightboxRequest(
                                                    title = item.gallery.title,
                                                    startIndex = index,
                                                    totalCount = item.gallery.imageCount ?: 0,
                                                    images = { viewModel.galleryImages[galleryId]?.images.orEmpty() },
                                                    onNeedMore = { viewModel.galleryImages.loadMore(galleryId) },
                                                    onClosed = onClosed,
                                                ),
                                            )
                                        },
                                        onOpenGallery = { onOpenGallery(galleryId) },
                                        onOpenPerformer = { id -> if (id != performerId) onOpenPerformer(id) },
                                        onIdentify = if (senseInstalled == true) {
                                            { imageId -> identifyTarget = IdentifyTarget(EditableKind.Gallery, galleryId, imageId) }
                                        } else null,
                                    )
                                }
                            }
                        }
                    }
                    val feed = viewModel.feedState
                    when {
                        feed.isLoading || feed.error != null -> item(key = "feed_footer", span = fullSpan) {
                            PagedFooter(isLoading = feed.isLoading, error = feed.error, onRetry = viewModel::retryFeed)
                        }
                        feed.hasLoadedOnce && feedItems.isEmpty() -> item(key = "feed_empty", span = fullSpan) {
                            Box(itemPadding) { ProfileEmptyText(stashString(R.string.performer_feed_empty)) }
                        }
                    }
                }

                PerformerProfileTab.Scenes -> {
                    item(key = "scene_controls", span = fullSpan) {
                        StashBrowseFilterRow(
                            filterCount = viewModel.sceneFilter.activeFilterCount,
                            onOpenFilter = { openFilter(null) },
                            layout = viewModel.sceneLayout,
                            onToggleLayout = { viewModel.sceneLayout = if (sceneLarge) StashBrowseLayout.Compact else StashBrowseLayout.Large },
                            horizontalPadding = 0.dp,
                            enabled = profile != null,
                            leadingControls = {
                                PlayAllButton(enabled = sceneState.items.isNotEmpty()) {
                                    sceneState.items.firstOrNull()?.let { onOpenScene(it.id, sceneState.items, false) }
                                }
                            },
                            chips = listOf(
                                StashHeaderChip(
                                    key = "sort",
                                    label = stashString(viewModel.sceneSort.labelRes) + if (viewModel.sceneDirection == StashSortDirection.Asc) " ↑" else " ↓",
                                    onClick = { openFilter(null) },
                                    onClear = null,
                                ),
                            ) + viewModel.sceneFilter.headerChips(onOpenSection = ::openFilter, onApply = viewModel::clearSceneFilter),
                        )
                    }
                    itemsIndexed(
                        sceneState.items,
                        key = { _, scene -> scene.id },
                        span = { _, _ -> GridItemSpan(sceneSpan) },
                        contentType = { _, _ -> "scene" },
                    ) { _, scene ->
                        SceneCard(
                            scene = scene,
                            thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, profile),
                            thumbnailHeight = if (sceneLarge) largeSceneThumbnailHeight else if (isFoldLikeLayout) 150.dp else 110.dp,
                            showQuickActions = false,
                            onClick = { onOpenScene(scene.id, sceneState.items, false) },
                        )
                    }
                    pagedFooterItems(
                        key = "scenes",
                        isLoading = sceneState.isLoading,
                        error = sceneState.error,
                        isEmpty = sceneState.hasLoadedOnce && sceneState.items.isEmpty(),
                        emptyText = stashString(R.string.performer_scenes_empty),
                        onRetry = viewModel.scenes::retry,
                    )
                }

                PerformerProfileTab.Online -> onlineItems(
                    online = viewModel.online,
                    downloads = downloads,
                    videoSpan = sceneSpan,
                    onOpenPage = { url ->
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                    onOpenScene = { sceneId -> onOpenScene(sceneId, emptyList(), false) },
                )

                PerformerProfileTab.Info -> item(key = "info", span = fullSpan) {
                    when (val detail = viewModel.detailState) {
                        is PerformerDetailState.Ready -> PerformerInfo(detail = detail.detail)
                        else -> Unit
                    }
                }

                PerformerProfileTab.Photos -> {
                    item(key = "photo_controls", span = fullSpan) {
                        StashBrowseFilterRow(
                            filterCount = viewModel.photoFilter.activeFilterCount,
                            onOpenFilter = { openFilter(null) },
                            layout = viewModel.photoLayout,
                            onToggleLayout = { viewModel.photoLayout = if (photoLarge) StashBrowseLayout.Compact else StashBrowseLayout.Large },
                            horizontalPadding = 0.dp,
                            enabled = profile != null,
                            leadingControls = null,
                            chips = listOf(
                                StashHeaderChip(
                                    key = "sort",
                                    label = viewModel.photoSort.label + if (viewModel.photoDirection == StashSortDirection.Asc) " ↑" else " ↓",
                                    onClick = { openFilter(null) },
                                    onClear = null,
                                ),
                            ) + viewModel.photoFilter.photoChips().map { chip ->
                                StashHeaderChip(
                                    key = chip.key,
                                    label = chip.label,
                                    onClick = { openFilter(chip.sectionKey) },
                                    onClear = { viewModel.clearPhotoFilter(chip.clear(viewModel.photoFilter)) },
                                )
                            },
                        )
                    }
                    itemsIndexed(
                        photoState.items,
                        key = { _, image -> image.id },
                        span = { _, _ -> GridItemSpan(photoSpan) },
                        contentType = { _, _ -> "photo" },
                    ) { index, image ->
                        val serverProfile = profile
                        // Full screen, the photos page up and down like the feed and keep loading.
                        val openStream = {
                            onOpenLightbox(
                                FeedLightboxRequest(
                                    title = "",
                                    startIndex = index,
                                    totalCount = viewModel.photos.state.totalCount,
                                    images = { viewModel.photos.state.items },
                                    onNeedMore = viewModel.photos::loadNext,
                                    vertical = true,
                                ),
                            )
                        }
                        if (serverProfile != null) {
                            if (photoLarge) {
                                GalleryPhotoLargeCard(image = image, serverProfile = serverProfile, onClick = openStream)
                            } else {
                                GalleryPhotoTile(image = image, serverProfile = serverProfile, onClick = openStream)
                            }
                        }
                    }
                    pagedFooterItems(
                        key = "photos",
                        isLoading = photoState.isLoading,
                        error = photoState.error,
                        isEmpty = photoState.hasLoadedOnce && photoState.items.isEmpty(),
                        emptyText = stashString(R.string.performer_photos_empty),
                        onRetry = viewModel.photos::retry,
                    )
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Active photo criteria (except the performer itself, which the tab always adds). */
private fun StashImageFilterState.photoChips(): List<GalleryFilterChipSpec<StashImageFilterState>> =
    activeFilterChips().map { chip ->
        GalleryFilterChipSpec(chip.category.name, chip.label, chip.category.imageSectionKey()) {
            clearStashImageFilterCategory(it, chip.category)
        }
    }

@Composable
private fun PlayAllButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.height(36.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stashString(R.string.performer_play_all), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun androidx.compose.foundation.lazy.grid.LazyGridScope.pagedFooterItems(
    key: String,
    isLoading: Boolean,
    error: String?,
    isEmpty: Boolean,
    emptyText: String,
    onRetry: () -> Unit,
) {
    when {
        isLoading || error != null -> item(key = "${key}_footer", span = { GridItemSpan(maxLineSpan) }) {
            PagedFooter(isLoading = isLoading, error = error, onRetry = onRetry)
        }
        isEmpty -> item(key = "${key}_empty", span = { GridItemSpan(maxLineSpan) }) {
            ProfileEmptyText(emptyText)
        }
    }
}

@Composable
internal fun ProfileEmptyText(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = StashSpacing.SectionGap),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerformerHeader(
    detail: PerformerDetailModel,
    onNavigateBack: () -> Unit,
    heroBleed: Dp,
    serverProfile: StashServerProfile?,
    onOpenTab: (PerformerProfileTab) -> Unit,
    isUpdatingFollow: Boolean,
    onToggleFollow: () -> Unit,
) {
    val card = detail.card
    val heroModel = rememberStashThumbnailModel(card.imageUrl, serverProfile)
    val background = MaterialTheme.colorScheme.background
    Column(verticalArrangement = Arrangement.spacedBy(StashSpacing.CardGap)) {
        // Hero: the performer's photo, blurred and fading into the page, with the sharp photo card on top.
        Box(
            modifier = Modifier
                .bleedHorizontally(heroBleed)
                .fillMaxWidth()
                .height(260.dp),
        ) {
            if (heroModel != null) {
                AsyncImage(
                    model = heroModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.7f }
                        .blur(28.dp),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.15f), background.copy(alpha = 0.55f), background))),
            )
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .padding(StashSpace.XS)
                    .align(Alignment.TopStart),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stashString(R.string.performer_back))
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = heroBleed),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(StashSpace.L),
            ) {
                PerformerImage(
                    name = card.name,
                    imageUrl = card.imageUrl,
                    serverProfile = serverProfile,
                    shape = RoundedCornerShape(StashRadius.M),
                    modifier = Modifier
                        .stashSharedElement(performerImageSharedKey(card.id))
                        .width(104.dp)
                        .aspectRatio(3f / 4f),
                )
                Column(modifier = Modifier.weight(1f).padding(bottom = StashSpace.XS), verticalArrangement = Arrangement.spacedBy(StashSpace.XS)) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val facts = listOfNotNull(
                        detail.birthdate,
                        detail.country,
                        detail.heightCm?.let { "$it cm" },
                        detail.hairColor,
                    ).joinToString(" · ")
                    if (facts.isNotBlank()) {
                        Text(facts, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (card.favorite) {
                        StashSecondaryButton(
                            text = stashString(R.string.performer_following),
                            onClick = onToggleFollow,
                            enabled = !isUpdatingFollow,
                            icon = { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) },
                        )
                    } else {
                        StashSecondaryButton(
                            text = stashString(R.string.performer_follow),
                            onClick = onToggleFollow,
                            enabled = !isUpdatingFollow,
                            icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                }
            }
        }
        // Aliases, details, tags and links live on the Info tab; the numbers jump to their tab.
        Row(horizontalArrangement = Arrangement.spacedBy(StashSpacing.CardGap)) {
            PerformerStat(card.sceneCount, stashString(R.string.performer_stat_scenes), Modifier.weight(1f)) { onOpenTab(PerformerProfileTab.Scenes) }
            PerformerStat(card.galleryCount, stashString(R.string.performer_stat_galleries), Modifier.weight(1f)) { onOpenTab(PerformerProfileTab.Feed) }
            PerformerStat(card.imageCount, stashString(R.string.performer_stat_images), Modifier.weight(1f)) { onOpenTab(PerformerProfileTab.Photos) }
            PerformerStat(card.oCounter ?: 0, stashString(R.string.performer_stat_o), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PerformerStat(value: Int, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.stashPressable(onClick = onClick) else Modifier)
            .padding(vertical = StashSpace.XS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Lets a list item draw [horizontal] past the list's side padding on both sides (full-bleed headers). */
private fun Modifier.bleedHorizontally(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}
