package gomeng.dev.stashplayer.feature.shorts

import gomeng.dev.stashplayer.feature.edit.QuickIdentifySheet
import gomeng.dev.stashplayer.feature.edit.IdentifyTarget
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.StashSenseAvailability
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.DEFAULT_STASH_SHORTS_PAGE_SIZE
import gomeng.dev.stashplayer.core.model.FOR_YOU_CHAINED_RELATED_PAGE_SIZE
import gomeng.dev.stashplayer.core.model.ForYouChainedFeed
import gomeng.dev.stashplayer.core.model.ForYouMode
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.withStashRandomShuffleSeed
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.ShortsActionRailButton
import gomeng.dev.stashplayer.core.model.STASH_SHORTS_PLAYBACK_FEEDBACK_VISIBLE_MS
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.buildShortsRecommendationSignals
import gomeng.dev.stashplayer.core.model.applyShortsFeedbackToItems
import gomeng.dev.stashplayer.core.model.appendDistinctShortsPage
import gomeng.dev.stashplayer.core.model.mergeLikedAnchorHybridScores
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.rankShortsCandidates
import gomeng.dev.stashplayer.core.model.rerankShortsTail
import gomeng.dev.stashplayer.core.model.resolveShortsLongPressSpeed
import gomeng.dev.stashplayer.core.model.resolveShortsSeekTarget
import gomeng.dev.stashplayer.core.model.resolveShortsCenterPlaybackFeedback
import gomeng.dev.stashplayer.core.model.shortsControllerWindowSceneIds
import gomeng.dev.stashplayer.core.model.shortsActionRailButtons
import gomeng.dev.stashplayer.core.model.shortsPrewarmSceneIds
import gomeng.dev.stashplayer.core.model.shouldLoadMoreShorts
import gomeng.dev.stashplayer.core.model.shouldToggleShortsLikeOnDoubleTap
import gomeng.dev.stashplayer.core.model.shouldToggleShortsPlaybackOnTap
import gomeng.dev.stashplayer.core.model.ShortsGestureTarget
import gomeng.dev.stashplayer.core.model.toggleShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.withoutDeletedShortsScenes
import gomeng.dev.stashplayer.core.network.GraphQlStashStreamResolver
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.player.defaultPlayerFullscreenSeekBarVisualPolicy
import gomeng.dev.stashplayer.core.ui.components.ReusablePlayerSeekRow
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.player.PlayerSurface
import gomeng.dev.stashplayer.core.ui.theme.LocalStashStyleTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Wait for the pager to settle before releasing / pre-creating players. */
private const val SHORTS_POOL_SETTLE_DELAY_MS = 450L

/** How many scenes the chain picks per batch; small so later picks use fresher signals. */
private const val FOR_YOU_CHAINED_BATCH_SIZE = 8

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortsRoute(
    isFoldLikeLayout: Boolean,
    onOpenPerformer: (String) -> Unit = {},
    onOpenSceneInPlayer: (sceneId: String, scenes: List<SceneCardModel>) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localRepository = remember(context) { StashLocalLibraryRepository(context) }
    val profile by settingsRepository.serverProfile.collectAsState(initial = null)
    val persistedShortsMaxDurationSeconds by settingsRepository.shortsMaxDurationSeconds.collectAsState(initial = null)
    val shortsMaxDurationSeconds = persistedShortsMaxDurationSeconds
        ?: StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS
    val shortsInteractions by localRepository.shortsInteractions.collectAsState(initial = emptyList())
    val favoriteSceneIds by localRepository.favoriteSceneIds.collectAsState(initial = emptySet())
    val watchLaterSceneIds by localRepository.watchLaterSceneIds.collectAsState(initial = emptySet())
    val activeProfile = profile
    val scope = rememberCoroutineScope()
    val forYouState: ForYouViewModel = viewModel()
    val config = forYouState.config
    // Wait until the stored profile and setting are loaded: their brief "not loaded yet" values would
    // otherwise look like a change and throw away the feed every time the screen comes back.
    val settingsLoaded = profile != null && persistedShortsMaxDurationSeconds != null
    if (settingsLoaded) forYouState.resetFeedIfChanged(listOf(activeProfile, shortsMaxDurationSeconds, config))
    val seed = forYouState.seed
    val videoFilter = remember(seed, shortsMaxDurationSeconds, config) {
        config.baseVideoFilter(shortsMaxDurationSeconds).withStashRandomShuffleSeed(seed)
    }
    var likedAnchorHybridScores by remember(activeProfile) { mutableStateOf<Map<String, Double>>(emptyMap()) }
    val recommendationSignals = remember(
        shortsInteractions,
        favoriteSceneIds,
        watchLaterSceneIds,
        likedAnchorHybridScores,
    ) {
        buildShortsRecommendationSignals(
            interactions = shortsInteractions,
            favoriteSceneIds = favoriteSceneIds,
            watchLaterSceneIds = watchLaterSceneIds,
            likedAnchorHybridScores = likedAnchorHybridScores,
        )
    }
    var feedState by forYouState::feedState
    var requestSerial by remember(activeProfile, seed, shortsMaxDurationSeconds, config) { mutableLongStateOf(0L) }
    var actionErrorMessage by remember { mutableStateOf<String?>(null) }
    var poolRevision by remember(activeProfile) { mutableIntStateOf(0) }
    var retryToken by remember { mutableIntStateOf(0) }
    var pagerScrollRequests by remember { mutableIntStateOf(-1) }
    var deleteConfirmation by remember { mutableStateOf(SceneBulkDeleteConfirmationState.Hidden) }
    var deleteTargetSceneId by remember { mutableStateOf<String?>(null) }
    var deleteErrorMessage by remember { mutableStateOf<String?>(null) }
    val client = remember(activeProfile) { activeProfile?.let(::StashGraphQlClient) }
    val immersive by ForYouImmersive.active.collectAsState()
    val muted by ForYouSound.muted.collectAsState()
    val senseInstalled by StashSenseAvailability.installed.collectAsState()
    var identifySceneId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { ForYouImmersive.set(false) } }
    if (immersive) ForYouImmersiveSystemBars()
    // Back while everything is hidden first shows the controls again; the next back leaves For You.
    androidx.activity.compose.BackHandler(enabled = immersive) { ForYouImmersive.set(false) }
    // Chained mode: the first page is a normal random page, every later batch comes from the chain.
    val chainedFeed = forYouState.chainedFeedFor(listOf(activeProfile, videoFilter, config.mode)) {
        val activeClient = client
        if (config.mode != ForYouMode.Chained || activeClient == null) {
            null
        } else {
            ForYouChainedFeed(
                fetchRelated = { filter ->
                    activeClient.findSceneCardsPage(
                        perPage = FOR_YOU_CHAINED_RELATED_PAGE_SIZE,
                        sort = "random",
                        videoFilter = filter.copy(randomShuffle = true, randomShuffleSeed = nextStashRandomSortSeed()),
                    ).scenes
                },
                // Same page size as page 1 so the seeded random pages line up.
                fetchRandomPage = { page, _ ->
                    activeClient.findSceneCardsPage(
                        perPage = DEFAULT_STASH_SHORTS_PAGE_SIZE,
                        page = page,
                        sort = "updated_at",
                        videoFilter = videoFilter,
                    ).scenes
                },
                relatedBaseFilter = videoFilter.copy(randomShuffle = false, randomShuffleSeed = null),
                firstRandomPage = 2,
            )
        }
    }

    fun updateFeedScene(sceneId: String, transform: (SceneCardModel) -> SceneCardModel) {
        feedState = feedState.copy(
            items = feedState.items.map { item -> if (item.scene.id == sceneId) item.copy(scene = transform(item.scene)) else item },
        )
    }

    fun runSceneAction(action: suspend (StashGraphQlClient) -> Unit) {
        val activeClient = client ?: return
        scope.launch {
            runCatching { action(activeClient) }.onFailure { throwable ->
                actionErrorMessage = stashString(
                    R.string.for_you_action_failed,
                    redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                )
            }
        }
    }
    val similarScenesRepository = remember(activeProfile) {
        activeProfile?.let { serverProfile ->
            buildSimilarScenesRepository(StashGraphQlClient(serverProfile), serverProfile)
        }
    }
    val pool = remember(activeProfile) {
        activeProfile?.let { serverProfile ->
            val graphQlClient = StashGraphQlClient(serverProfile)
            ShortsPlaybackControllerPool(
                context = context.applicationContext,
                resolver = GraphQlStashStreamResolver(graphQlClient, serverProfile),
                onPlaybackEnded = { sceneId ->
                    scope.launch {
                        val currentIndex = feedState.items.indexOfFirst { it.scene.id == sceneId }
                        feedState.items.getOrNull(currentIndex)?.scene?.let { scene ->
                            localRepository.recordShortsInteraction(
                                scene = scene,
                                outcome = ShortsInteractionOutcome.Completed,
                                watchMs = 0L,
                                progress = 1f,
                            )
                        }
                    }
                },
                onPlaybackError = { _, _ -> poolRevision += 1 },
            )
        }
    }

    fun loadShortsPage(page: Int, reset: Boolean = false) {
        val activeClient = client ?: return
        if (feedState.status == ShortsFeedStatus.Loading && !reset) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        feedState = if (reset) ShortsFeedState().loading() else feedState.loading()
        val chained = chainedFeed
        if (page > 1 && chained != null) {
            scope.launch {
                runCatching { chained.nextBatch(FOR_YOU_CHAINED_BATCH_SIZE) }
                    .onSuccess { batch ->
                        if (requestSerial != requestId) return@onSuccess
                        val appended = appendDistinctShortsPage(feedState.items, batch)
                        feedState = feedState.copy(
                            items = appended,
                            nextPage = page + 1,
                            hasMore = batch.isNotEmpty(),
                            status = if (appended.isEmpty()) ShortsFeedStatus.Empty else ShortsFeedStatus.Ready,
                            errorMessage = null,
                        )
                    }
                    .onFailure { throwable ->
                        if (requestSerial != requestId) return@onFailure
                        feedState = feedState.failed(
                            redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                        )
                    }
            }
            return
        }
        scope.launch {
            runCatching {
                activeClient.findSceneCardsPage(
                    perPage = DEFAULT_STASH_SHORTS_PAGE_SIZE,
                    page = page,
                    sort = "updated_at",
                    videoFilter = videoFilter,
                    )
            }.onSuccess { result ->
                if (requestSerial != requestId) return@onSuccess
                if (page == 1) chained?.markVisited(result.scenes.map { it.id })
                feedState = if (page == 1) {
                    val ranked = rankShortsCandidates(
                        candidates = result.scenes,
                        signals = recommendationSignals,
                        seed = seed,
                    )
                    feedState.withFirstPage(
                        scenes = result.scenes,
                        totalCount = result.totalCount,
                        perPage = DEFAULT_STASH_SHORTS_PAGE_SIZE,
                    ).let { first ->
                        // The chain keeps going as long as it finds scenes, beyond the first page's total.
                        first.copy(items = ranked, hasMore = first.hasMore || (chained != null && ranked.isNotEmpty()))
                    }
                } else {
                    val appended = appendDistinctShortsPage(feedState.items, result.scenes)
                    val appendedState = feedState.copy(
                        items = appended,
                        nextPage = page + 1,
                        hasMore = page * DEFAULT_STASH_SHORTS_PAGE_SIZE < result.totalCount,
                        status = if (appended.isEmpty()) ShortsFeedStatus.Empty else ShortsFeedStatus.Ready,
                        errorMessage = null,
                    )
                    rerankShortsTail(appendedState, recommendationSignals, seed = seed)
                }
            }.onFailure { throwable ->
                if (requestSerial != requestId) return@onFailure
                feedState = feedState.failed(
                    redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                )
            }
        }
    }

    DisposableEffect(pool) {
        onDispose {
            pool?.releaseAll()
        }
    }

    LaunchedEffect(settingsLoaded, activeProfile, seed, shortsMaxDurationSeconds, config) {
        // Coming back to a feed that's already loaded keeps it (and the position) as it was.
        if (settingsLoaded && feedState.items.isEmpty()) {
            loadShortsPage(page = 1, reset = true)
        }
    }

    val likedAnchorSceneIds = remember(shortsInteractions) {
        shortsInteractions
            .filter { it.explicitFeedback == ShortsExplicitFeedback.Liked }
            .sortedByDescending { it.updatedAt }
            .map { it.sceneId }
            .distinct()
            .take(3)
    }

    LaunchedEffect(similarScenesRepository, likedAnchorSceneIds) {
        val repository = similarScenesRepository
        if (repository == null || likedAnchorSceneIds.isEmpty()) {
            likedAnchorHybridScores = emptyMap()
            return@LaunchedEffect
        }
        val recommendations = likedAnchorSceneIds.mapNotNull { sceneId ->
            repository.getSimilarScenes(sceneId = sceneId, limit = 24).getOrNull()
        }
        likedAnchorHybridScores = mergeLikedAnchorHybridScores(
            likedSceneIds = likedAnchorSceneIds.toSet(),
            recommendationsByLikedScene = recommendations,
        )
    }

    LaunchedEffect(recommendationSignals, seed) {
        // In Chained mode the order is the chain itself; re-ranking would break it.
        if (feedState.items.isNotEmpty() && config.mode == ForYouMode.Random) {
            val interactionByScene = shortsInteractions.associateBy { it.sceneId }
            val withFeedback = feedState.items.map { item ->
                item.copy(
                    explicitFeedback = interactionByScene[item.scene.id]?.explicitFeedback
                        ?: ShortsExplicitFeedback.None,
                )
            }
            feedState = rerankShortsTail(
                feedState = feedState.copy(items = withFeedback),
                signals = recommendationSignals,
                seed = seed,
            )
        }
    }

    if (activeProfile == null) {
        ShortsMessageSurface(
            title = stashString(R.string.shorts_requires_server_title),
            message = stashString(R.string.shorts_requires_server_message),
            isFoldLikeLayout = isFoldLikeLayout,
        )
        return
    }

    if (forYouState.isFilterOpen) {
        ForYouFilterSheet(
            config = config,
            shortsMaxDurationSeconds = shortsMaxDurationSeconds,
            client = client,
            onApply = { forYouState.config = it },
            onDismiss = { forYouState.isFilterOpen = false },
        )
    }
    forYouState.ratingTarget?.let { target ->
        ForYouRatingDialog(
            scene = target,
            onRate = { rating100 ->
                forYouState.ratingTarget = null
                updateFeedScene(target.id) { it.copy(rating100 = rating100) }
                runSceneAction { it.updateSceneRating(target.id, rating100) }
            },
            onDismiss = { forYouState.ratingTarget = null },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    when {
        feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Loading -> {
            ShortsMessageSurface(
                title = stashString(R.string.shorts_loading_title),
                message = stashString(R.string.shorts_loading_message),
                isFoldLikeLayout = isFoldLikeLayout,
                loading = true,
            )
        }
        feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Empty -> {
            ShortsMessageSurface(
                title = stashString(R.string.shorts_empty_title),
                message = stashString(R.string.shorts_empty_message),
                isFoldLikeLayout = isFoldLikeLayout,
                actionLabel = stashString(R.string.shorts_retry_action),
                onAction = { loadShortsPage(page = 1, reset = true) },
            )
        }
        feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Error -> {
            ShortsMessageSurface(
                title = stashString(R.string.shorts_error_title),
                message = feedState.errorMessage ?: stashString(R.string.shorts_error_message),
                isFoldLikeLayout = isFoldLikeLayout,
                actionLabel = stashString(R.string.shorts_retry_action),
                onAction = { loadShortsPage(page = 1, reset = true) },
            )
        }
        else -> {
            val pagerState = rememberPagerState(initialPage = feedState.activeIndex.coerceAtLeast(0)) { feedState.items.size }

            LaunchedEffect(pagerState, feedState.items.size, feedState.hasMore, feedState.nextPage) {
                snapshotFlow { pagerState.currentPage }.collect { page ->
                    feedState = feedState.copy(activeIndex = page)
                    if (
                        shouldLoadMoreShorts(
                            activeIndex = page,
                            itemCount = feedState.items.size,
                            hasMore = feedState.hasMore,
                        )
                    ) {
                        loadShortsPage(page = feedState.nextPage)
                    }
                }
            }

            LaunchedEffect(pagerScrollRequests, feedState.items.size) {
                val target = pagerScrollRequests
                if (target in feedState.items.indices) {
                    pagerState.animateScrollToPage(target)
                    pagerScrollRequests = -1
                }
            }

            val activeItem = feedState.items.getOrNull(feedState.activeIndex)
            LaunchedEffect(activeItem?.scene?.id, chainedFeed) {
                activeItem?.scene?.let { scene -> chainedFeed?.onPlay(scene) }
            }
            val windowSceneIds = remember(feedState.items, feedState.activeIndex) {
                shortsControllerWindowSceneIds(feedState.items, feedState.activeIndex)
            }
            LaunchedEffect(activeItem?.scene?.id, windowSceneIds, retryToken, pool) {
                val activePool = pool ?: return@LaunchedEffect
                val activeScene = activeItem?.scene ?: return@LaunchedEffect
                activePool.ensurePrepared(scene = activeScene, active = true)
                activePool.activate(activeScene.id)
                poolRevision += 1
                // Releasing a player blocks the UI thread briefly and creating one costs a few frames, so both
                // wait until the swipe animation has settled. A quick next swipe cancels this and tries again.
                delay(SHORTS_POOL_SETTLE_DELAY_MS)
                activePool.releaseOutside(windowSceneIds.toSet())
                val prewarmIds = shortsPrewarmSceneIds(feedState.items, feedState.activeIndex).toSet()
                val prewarmItems = feedState.items.filter { it.scene.id in prewarmIds }
                prewarmItems.forEach { item ->
                    activePool.ensurePrepared(scene = item.scene, active = false)
                    activePool.activate(activeScene.id)
                    poolRevision += 1
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                VerticalPager(
                    state = pagerState,
                    // Build the next page before it scrolls in, so its video view isn't created mid-swipe.
                    beyondViewportPageCount = 1,
                    key = { page -> feedState.items.getOrNull(page)?.scene?.id ?: page },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = feedState.items[page]
                    val isActive = page == feedState.activeIndex
                    poolRevision
                    // Pre-warmed scenes already own a player: attach its surface early (shows the first frame).
                    val surfaceController = pool?.controllerFor(item.scene.id)
                    val activeController = if (isActive) surfaceController else null
                    val stream = if (isActive) pool?.streamFor(item.scene.id) else null
                    val error = if (isActive) pool?.errorFor(item.scene.id) else null
                    ShortsPage(
                        onIdentify = if (senseInstalled == true) {
                            { identifySceneId = item.scene.id }
                        } else null,
                        muted = muted,
                        nextItem = feedState.items.getOrNull(page + 1),
                        immersive = immersive,
                        onToggleImmersive = ForYouImmersive::toggle,
                        item = item,
                        serverProfile = activeProfile,
                        activeController = activeController,
                        surfaceController = surfaceController,
                        streamTitle = stream?.title,
                        errorMessage = error,
                        isActive = isActive,
                        onLike = {
                            val nextFeedback = toggleShortsExplicitFeedback(
                                current = item.explicitFeedback,
                                requested = ShortsExplicitFeedback.Liked,
                            )
                            feedState = feedState.copy(
                                items = applyShortsFeedbackToItems(
                                    items = feedState.items,
                                    sceneId = item.scene.id,
                                    feedback = nextFeedback,
                                ),
                            )
                            scope.launch {
                                localRepository.setShortsExplicitFeedback(item.scene, nextFeedback)
                                if (nextFeedback == ShortsExplicitFeedback.Liked && config.shortsOnly) {
                                    runCatching {
                                        client?.ensureShortsTagOnScene(item.scene)
                                    }.onFailure {
                                        // The local learning signal should still be saved even if the server tag update fails.
                                    }
                                }
                            }
                        },
                        onNotInterested = {
                            val nextFeedback = toggleShortsExplicitFeedback(
                                current = item.explicitFeedback,
                                requested = ShortsExplicitFeedback.NotInterested,
                            )
                            feedState = feedState.copy(
                                items = applyShortsFeedbackToItems(
                                    items = feedState.items,
                                    sceneId = item.scene.id,
                                    feedback = nextFeedback,
                                ),
                            )
                            scope.launch {
                                localRepository.setShortsExplicitFeedback(item.scene, nextFeedback)
                            }
                        },
                        onDelete = {
                            deleteTargetSceneId = item.scene.id
                            deleteErrorMessage = null
                            deleteConfirmation = SceneBulkDeleteConfirmationState.open(selectedCount = 1)
                        },
                        onSeekTo = { targetMs ->
                            activeController?.player?.seekTo(targetMs)
                        },
                        onRecordSkip = { watchMs, progress ->
                            scope.launch {
                                localRepository.recordShortsInteraction(
                                    scene = item.scene,
                                    outcome = ShortsInteractionOutcome.Skipped,
                                    watchMs = watchMs,
                                    progress = progress,
                                )
                            }
                        },
                        onRetry = {
                            pool?.clear(item.scene.id)
                            retryToken += 1
                            poolRevision += 1
                        },
                        onSkip = {
                            val next = page + 1
                            if (next in feedState.items.indices) {
                                scope.launch { pagerState.animateScrollToPage(next) }
                            }
                        },
                        onIncrementO = {
                            val sceneId = item.scene.id
                            updateFeedScene(sceneId) { it.copy(oCounter = (it.oCounter ?: 0) + 1) }
                            runSceneAction { activeClient ->
                                val count = activeClient.addO(sceneId)
                                updateFeedScene(sceneId) { it.copy(oCounter = count) }
                            }
                        },
                        onDecrementO = {
                            val sceneId = item.scene.id
                            if ((item.scene.oCounter ?: 0) > 0) {
                                updateFeedScene(sceneId) { it.copy(oCounter = ((it.oCounter ?: 0) - 1).coerceAtLeast(0)) }
                                runSceneAction { activeClient ->
                                    val count = activeClient.deleteO(sceneId)
                                    updateFeedScene(sceneId) { it.copy(oCounter = count) }
                                }
                            }
                        },
                        onRate = { forYouState.ratingTarget = item.scene },
                        onOpenPerformer = onOpenPerformer,
                        onOpenFull = {
                            activeController?.player?.pause()
                            onOpenSceneInPlayer(item.scene.id, feedState.items.map { it.scene })
                        },
                    )
                }

                if (feedState.status == ShortsFeedStatus.Loading && feedState.items.isNotEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(24.dp),
                        color = Color.White,
                    )
                }
                if (feedState.status == ShortsFeedStatus.Error && feedState.errorMessage != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = feedState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(onClick = { loadShortsPage(page = feedState.nextPage) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stashString(R.string.shorts_retry_action))
                        }
                    }
                }
                if (deleteErrorMessage != null) {
                    Text(
                        text = deleteErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                            .background(StashColors.Scrim, MaterialTheme.shapes.small)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                SceneBulkDeleteConfirmationDialog(
                    state = deleteConfirmation,
                    onConfirmationChange = { deleteConfirmation = deleteConfirmation.withConfirmation(it) },
                    onDeleteFileChange = { deleteConfirmation = deleteConfirmation.withDeleteFile(it) },
                    onDeleteGeneratedChange = { deleteConfirmation = deleteConfirmation.withDeleteGenerated(it) },
                    onCancel = {
                        deleteConfirmation = deleteConfirmation.dismiss()
                        deleteTargetSceneId = null
                    },
                    onDelete = {
                        val sceneId = deleteTargetSceneId ?: return@SceneBulkDeleteConfirmationDialog
                        val activeClient = client ?: return@SceneBulkDeleteConfirmationDialog
                        val deleteOptions = deleteConfirmation.deleteOptions
                        deleteConfirmation = deleteConfirmation.deleting()
                        scope.launch {
                            val result = runCatching {
                                activeClient.deleteScenes(listOf(sceneId), deleteOptions)
                            }.getOrElse { throwable ->
                                deleteErrorMessage = redactStashCredentialText(
                                    throwable.message ?: stashString(R.string.shorts_delete_failed_message),
                                )
                                deleteConfirmation = deleteConfirmation.dismiss()
                                deleteTargetSceneId = null
                                return@launch
                            }
                            if (result.deletedSceneIds.isNotEmpty()) {
                                pool?.clear(sceneId)
                                localRepository.removeScenesFromLocalSnapshots(result.deletedSceneIds)
                                feedState = feedState.withoutDeletedShortsScenes(result)
                                poolRevision += 1
                            } else {
                                deleteErrorMessage = result.failedSceneIds[sceneId]
                                    ?: stashString(R.string.shorts_delete_failed_message)
                            }
                            deleteConfirmation = deleteConfirmation.dismiss()
                            deleteTargetSceneId = null
                        }
                    },
                )
            }
        }
    }
        identifySceneId?.let { sceneId ->
            activeProfile?.let { p ->
                QuickIdentifySheet(
                    target = IdentifyTarget(EditableKind.Scene, sceneId),
                    profile = p,
                    onChanged = {},
                    onDismiss = { identifySceneId = null },
                )
            }
        }
        AnimatedVisibility(
            visible = !immersive,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ForYouHeader(
                config = config,
                onSelectMode = { mode -> forYouState.config = config.copy(mode = mode) },
                onOpenFilter = { forYouState.isFilterOpen = true },
                onHide = { ForYouImmersive.set(true) },
                muted = muted,
                onToggleMute = ForYouSound::toggle,
            )
        }
        actionErrorMessage?.let { message ->
            LaunchedEffect(message) {
                delay(3_000L)
                actionErrorMessage = null
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp)
                    .background(StashColors.ScrimStrong, MaterialTheme.shapes.small)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun ShortsPage(
    onIdentify: (() -> Unit)?,
    muted: Boolean,
    nextItem: gomeng.dev.stashplayer.core.model.ShortsFeedItem?,
    immersive: Boolean,
    onToggleImmersive: () -> Unit,
    item: gomeng.dev.stashplayer.core.model.ShortsFeedItem,
    serverProfile: gomeng.dev.stashplayer.core.network.StashServerProfile,
    activeController: gomeng.dev.stashplayer.core.player.StashPlayerController?,
    surfaceController: gomeng.dev.stashplayer.core.player.StashPlayerController?,
    streamTitle: String?,
    errorMessage: String?,
    isActive: Boolean,
    onLike: () -> Unit,
    onNotInterested: () -> Unit,
    onDelete: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRecordSkip: (watchMs: Long, progress: Float) -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    onIncrementO: () -> Unit,
    onDecrementO: () -> Unit,
    onRate: () -> Unit,
    onOpenPerformer: (String) -> Unit,
    onOpenFull: () -> Unit,
) {
    var positionMs by remember(activeController) { mutableLongStateOf(0L) }
    var durationMs by remember(activeController) { mutableLongStateOf(0L) }
    var isPlaying by remember(activeController) { mutableStateOf(false) }
    var userPaused by remember(activeController) { mutableStateOf(false) }
    var sliderFraction by remember(activeController) { mutableStateOf(0f) }
    var isSeeking by remember(activeController) { mutableStateOf(false) }
    var speedHudVisible by remember(activeController) { mutableStateOf(false) }
    var heldSpeedRestore by remember(activeController) { mutableStateOf<Float?>(null) }
    var playbackFeedbackRequested by remember(activeController) { mutableStateOf(false) }
    var playbackFeedbackSerial by remember(activeController) { mutableIntStateOf(0) }
    var playbackFeedbackPlaying by remember(activeController) { mutableStateOf(false) }
    val activeStartedAt = remember(activeController) { System.currentTimeMillis() }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestHeldSpeedRestore by rememberUpdatedState(heldSpeedRestore)
    var moreOpen by remember { mutableStateOf(false) }
    var heartSerial by remember { mutableIntStateOf(0) }
    var jumpSerial by remember { mutableIntStateOf(0) }
    var jumpForward by remember { mutableStateOf(true) }
    var jumpVisible by remember { mutableStateOf(false) }
    var swipeX by remember(item.scene.id) { mutableFloatStateOf(0f) }
    val swipePerformer = item.scene.performerChips.firstOrNull()
    LaunchedEffect(activeController, muted) {
        activeController?.player?.volume = if (muted) 0f else 1f
    }
    LaunchedEffect(jumpSerial) {
        if (jumpSerial > 0) {
            jumpVisible = true
            delay(600L)
            jumpVisible = false
        }
    }
    var heartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(heartSerial) {
        if (heartSerial > 0) {
            heartVisible = true
            delay(650L)
            heartVisible = false
        }
    }
    val chromeVisible = !immersive
    val thumbnailModel = rememberStashThumbnailModel(item.scene.thumbnailUrl, serverProfile)
    val centerPlaybackFeedback = resolveShortsCenterPlaybackFeedback(
        active = isActive,
        controllerReady = activeController != null,
        hasError = errorMessage != null,
        feedbackRequested = playbackFeedbackRequested,
        playing = playbackFeedbackPlaying,
    )

    fun togglePlaybackWithFeedback() {
        val player = activeController?.player ?: return
        val targetPlaying = !player.isPlaying
        if (targetPlaying) {
            player.play()
        } else {
            player.pause()
        }
        isPlaying = targetPlaying
        userPaused = !targetPlaying
        playbackFeedbackPlaying = targetPlaying
        playbackFeedbackRequested = true
        playbackFeedbackSerial += 1
    }

    LaunchedEffect(activeController) {
        while (activeController != null) {
            positionMs = activeController.player.currentPosition.coerceAtLeast(0L)
            durationMs = activeController.player.duration.takeIf { it > 0L } ?: 0L
            isPlaying = activeController.player.isPlaying
            // Paused on purpose (not just buffering): keep the play icon visible.
            userPaused = !activeController.player.playWhenReady
            if (!isSeeking) {
                sliderFraction = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
            }
            delay(250L)
        }
    }

    LaunchedEffect(activeController, playbackFeedbackSerial) {
        if (playbackFeedbackSerial > 0) {
            delay(STASH_SHORTS_PLAYBACK_FEEDBACK_VISIBLE_MS)
            playbackFeedbackRequested = false
        }
    }

    DisposableEffect(activeController) {
        onDispose {
            val controller = activeController ?: return@onDispose
            val progress = if (latestDurationMs > 0L) {
                (latestPositionMs.toFloat() / latestDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            if (progress < 0.25f) {
                onRecordSkip(System.currentTimeMillis() - activeStartedAt, progress)
            }
            latestHeldSpeedRestore?.let { controller.setPlaybackSpeed(it) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val renderController = activeController ?: surfaceController
        if (renderController != null) {
            PlayerSurface(
                controller = renderController,
                aspectRatioMode = AspectRatioMode.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Soft scrims only where text sits, so the video itself stays bright.
        AnimatedVisibility(visible = chromeVisible, enter = fadeIn(tween(180)), exit = fadeOut(tween(150)), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(140.dp)
                        .background(Brush.verticalGradient(listOf(StashColors.Scrim, Color.Transparent))),
                )
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(300.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, StashColors.ScrimStrong))),
                )
            }
        }

        if (activeController != null && errorMessage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(swipePerformer?.id, isActive, activeController) {
                        val performer = swipePerformer ?: return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (isForYouPerformerSwipe(swipeX, size.width.toFloat())) {
                                    activeController.player.pause()
                                    onOpenPerformer(performer.id)
                                }
                                swipeX = 0f
                            },
                            onDragCancel = { swipeX = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                swipeX = (swipeX + amount).coerceAtMost(0f)
                            },
                        )
                    }
                    .pointerInput(activeController, isActive) {
                        detectTapGestures(
                            onTap = { offset ->
                                if (!isForYouCenterTap(offset.x, offset.y, size.width.toFloat(), size.height.toFloat())) {
                                    onToggleImmersive()
                                } else if (shouldToggleShortsPlaybackOnTap(isActive, ShortsGestureTarget.Surface)) {
                                    togglePlaybackWithFeedback()
                                }
                            },
                            onDoubleTap = { offset ->
                                if (shouldToggleShortsLikeOnDoubleTap(isActive, ShortsGestureTarget.Surface)) {
                                    when (forYouDoubleTapAction(offset.x, size.width.toFloat())) {
                                        ForYouDoubleTap.Back, ForYouDoubleTap.Forward -> {
                                            val forward = forYouDoubleTapAction(offset.x, size.width.toFloat()) == ForYouDoubleTap.Forward
                                            val player = activeController.player
                                            val target = (player.currentPosition + if (forward) 10_000L else -10_000L)
                                                .coerceIn(0L, player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
                                            onSeekTo(target)
                                            jumpForward = forward
                                            jumpSerial += 1
                                        }
                                        ForYouDoubleTap.Like -> {
                                            if (item.explicitFeedback != ShortsExplicitFeedback.Liked) heartSerial += 1
                                            onLike()
                                        }
                                    }
                                }
                            },
                            onLongPress = {
                                if (isActive) {
                                    val previousSpeed = activeController.player.playbackParameters.speed
                                    val decision = resolveShortsLongPressSpeed(previousSpeed, pressed = true)
                                    heldSpeedRestore = decision.restoreSpeed
                                    speedHudVisible = decision.showHud
                                    activeController.setPlaybackSpeed(decision.playbackSpeed)
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                heldSpeedRestore?.let { restore ->
                                    val decision = resolveShortsLongPressSpeed(restore, pressed = false)
                                    activeController.setPlaybackSpeed(decision.playbackSpeed)
                                    speedHudVisible = decision.showHud
                                    heldSpeedRestore = null
                                }
                            },
                        )
                    },
            )
        }

        if (activeController == null && errorMessage == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White,
            )
        }

        if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stashString(R.string.shorts_stream_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetry) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stashString(R.string.shorts_retry_action))
                    }
                    Button(onClick = onSkip) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stashString(R.string.shorts_skip_action))
                    }
                }
            }
        }

        if (activeController != null && errorMessage == null) {
            AnimatedVisibility(
                visible = centerPlaybackFeedback != null || userPaused,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                IconButton(
                    onClick = { togglePlaybackWithFeedback() },
                    modifier = Modifier
                        .size(72.dp)
                        .background(StashColors.ScrimSubtle, CircleShape),
                ) {
                    Icon(
                        imageVector = if (centerPlaybackFeedback != null && playbackFeedbackPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (playbackFeedbackPlaying) {
                            stashString(R.string.shorts_pause_content_description)
                        } else {
                            stashString(R.string.shorts_play_content_description)
                        },
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 3 },
                exit = fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { it / 3 },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 120.dp),
            ) {
                ForYouActionRail(
                    liked = item.explicitFeedback == ShortsExplicitFeedback.Liked,
                    oCounter = item.scene.oCounter ?: 0,
                    rating100 = item.scene.rating100,
                    onLike = onLike,
                    onIncrementO = onIncrementO,
                    onDecrementO = onDecrementO,
                    onRate = onRate,
                    onOpenFull = onOpenFull,
                    onMore = { moreOpen = true },
                )
            }
            if (moreOpen) {
                ForYouMoreSheet(
                    notInterested = item.explicitFeedback == ShortsExplicitFeedback.NotInterested,
                    onNotInterested = onNotInterested,
                    onDelete = onDelete,
                    onDismiss = { moreOpen = false },
                    onIdentify = onIdentify,
                )
            }
        }

        AnimatedVisibility(
            visible = jumpVisible,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.align(if (jumpForward) Alignment.CenterEnd else Alignment.CenterStart).padding(horizontal = 40.dp),
        ) {
            Row(
                Modifier.background(StashColors.Scrim, CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(if (jumpForward) Icons.Outlined.Forward10 else Icons.Outlined.Replay10, contentDescription = null, tint = Color.White)
                Text(stashString(if (jumpForward) R.string.for_you_jump_forward else R.string.for_you_jump_back), color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Swipe left: the performer's name slides in from the right edge; far enough opens the profile.
        if (swipePerformer != null && swipeX < 0f) {
            val progress = (-swipeX / 300f).coerceIn(0f, 1f)
            Row(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = ((1f - progress) * 120f).dp)
                    .graphicsLayer { alpha = progress }
                    .padding(end = 16.dp)
                    .background(StashColors.Scrim, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(swipePerformer.label, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        // The next video, in the last seconds.
        val nextScene = nextItem?.scene
        AnimatedVisibility(
            visible = isActive && nextScene != null && shouldShowForYouNextPreview(positionMs, durationMs, true),
            enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 2 },
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = if (immersive) 124.dp else 72.dp),
        ) {
            if (nextScene != null) {
                val nextThumb = rememberStashThumbnailModel(nextScene.thumbnailUrl, serverProfile)
                Row(
                    Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(StashRadius.Tile))
                        .background(StashColors.Scrim)
                        .stashClickable(onClick = onSkip)
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = nextThumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(width = 72.dp, height = 44.dp).clip(RoundedCornerShape(StashRadius.Tile)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stashString(R.string.for_you_next), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        Text(nextScene.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = heartVisible,
            enter = fadeIn(tween(120)) + scaleIn(tween(180), initialScale = 0.6f),
            exit = fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 1.2f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(110.dp))
        }

        if (speedHudVisible) {
            Text(
                text = stashString(R.string.shorts_speed_hold_feedback),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
                    .background(StashColors.Scrim, MaterialTheme.shapes.small)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        // Info fades with the controls; the seek bar stays (higher and with a bigger touch strip when immersive).
        Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            AnimatedVisibility(visible = chromeVisible, enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 76.dp, top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = streamTitle ?: item.scene.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.scene.subtitle.ifBlank { item.scene.durationText },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ForYouPerformerLinks(performers = item.scene.performerChips, onOpenPerformer = onOpenPerformer)
                }
            }
            ForYouScrubBar(
                fraction = sliderFraction,
                durationMs = durationMs,
                enabled = activeController != null && durationMs > 0L,
                touchHeight = if (immersive) 96.dp else 44.dp,
                onScrub = { value ->
                    isSeeking = true
                    sliderFraction = value
                },
                onScrubEnd = { value ->
                    sliderFraction = value
                    isSeeking = false
                    onSeekTo(resolveShortsSeekTarget(value, durationMs))
                },
                modifier = Modifier.padding(bottom = if (immersive) 20.dp else 2.dp),
            )
        }
    }
}

@Composable
private fun ShortsMessageSurface(
    title: String,
    message: String,
    isFoldLikeLayout: Boolean,
    loading: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(if (isFoldLikeLayout) 32.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
