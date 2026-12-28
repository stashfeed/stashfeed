package gomeng.dev.stashplayer.feature.feed

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.FeedPerformer
import gomeng.dev.stashplayer.core.model.HomeFeedItem
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.ratingStepForStashRating100
import gomeng.dev.stashplayer.core.ui.components.ScenePreviewController
import gomeng.dev.stashplayer.core.ui.components.ScenePreviewSurface
import gomeng.dev.stashplayer.core.ui.components.StashFeedSound
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashHaptic
import gomeng.dev.stashplayer.core.ui.designsystem.StashImmersiveSystemBars
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.performers.PerformerImage
import gomeng.dev.stashplayer.feature.shorts.isForYouCenterTap

/** Which post is open full screen (null = the normal feed). Read by the navigation host to hide the bottom bar. */
object FeedFullscreenState {
    var openKey by mutableStateOf<String?>(null)
    var startPhoto by mutableStateOf(0)
    /** The photo each gallery post was left on full screen, so the feed's carousel shows the same one. */
    val photoByKey = androidx.compose.runtime.mutableStateMapOf<String, Int>()
}

/**
 * Home's posts full screen: swipe up/down for the next or previous post, sideways through a gallery's photos.
 * Videos keep playing where the feed preview was (looping); "Open" goes to the full player or the gallery.
 * Leaving returns the post you were on through [onClose].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FeedFullscreen(
    items: List<HomeFeedItem>,
    startKey: String,
    startPhoto: Int,
    viewModel: HomeFeedViewModel,
    profile: StashServerProfile?,
    video: ScenePreviewController,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenPerformer: (String) -> Unit,
    onRate: (SceneCardModel) -> Unit,
    onIdentifyScene: ((String) -> Unit)?,
    onIdentifyGallery: ((post: HomeFeedItem.GalleryPost, imageId: String?) -> Unit)?,
    onClose: (key: String) -> Unit,
) {
    val startIndex = items.indexOfFirst { it.key == startKey }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = startIndex) { items.size }
    var chromeVisible by remember { mutableStateOf(true) }
    val currentKey = { items.getOrNull(pager.currentPage)?.key ?: startKey }
    StashImmersiveSystemBars()
    BackHandler { onClose(currentKey()) }

    // The post on screen plays; galleries stop the video.
    LaunchedEffect(pager, items) {
        snapshotFlow { pager.currentPage }.collect { page ->
            when (val item = items.getOrNull(page)) {
                is HomeFeedItem.Post -> feedInlineVideoFor(item.scene.scene.id, item.scene.previewUrl)
                    ?.let { video.playVideo(it.sceneId, it.streamUrl) } ?: video.stop()
                is HomeFeedItem.GalleryPost -> {
                    video.stop()
                    viewModel.ensureGalleryImages(item.gallery.gallery.id)
                }
                null -> video.stop()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(state = pager, beyondViewportPageCount = 1, key = { items.getOrNull(it)?.key ?: it }) { page ->
            when (val item = items[page]) {
                is HomeFeedItem.Post -> ScenePage(
                    post = item,
                    active = page == pager.currentPage,
                    profile = profile,
                    video = video,
                    chromeVisible = chromeVisible,
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    onOpenPerformer = onOpenPerformer,
                    onRate = { onRate(item.scene.scene) },
                    onAddO = { viewModel.addO(item.scene.scene.id) },
                    onRemoveO = { viewModel.removeO(item.scene.scene.id) },
                    onIdentify = onIdentifyScene?.let { identify -> { identify(item.scene.scene.id) } },
                    onOpen = { onOpenScene(item.scene.scene.id) },
                )
                is HomeFeedItem.GalleryPost -> GalleryPage(
                    post = item,
                    startPhoto = if (item.key == startKey) startPhoto else FeedFullscreenState.photoByKey[item.key] ?: 0,
                    viewModel = viewModel,
                    profile = profile,
                    chromeVisible = chromeVisible,
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    onOpenPerformer = onOpenPerformer,
                    onIdentify = onIdentifyGallery?.let { identify -> { imageId -> identify(item, imageId) } },
                    onOpen = if (item.photos == null) ({ onOpenGallery(item.gallery.gallery.id) }) else null,
                )
            }
        }
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Row(Modifier.statusBarsPadding().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, stashString(R.string.feed_fullscreen_close)) { onClose(currentKey()) }
                if (items.getOrNull(pager.currentPage) is HomeFeedItem.Post) {
                    val soundOn = StashFeedSound.enabled
                    RoundButton(
                        if (soundOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                        stashString(if (soundOn) R.string.feed_sound_off else R.string.feed_sound_on),
                        haptic = StashHaptic.Tick,
                    ) { StashFeedSound.enabled = !soundOn }
                }
            }
        }
    }
}

@Composable
private fun ScenePage(
    post: HomeFeedItem.Post,
    active: Boolean,
    profile: StashServerProfile?,
    video: ScenePreviewController,
    chromeVisible: Boolean,
    onToggleChrome: () -> Unit,
    onOpenPerformer: (String) -> Unit,
    onRate: () -> Unit,
    onAddO: () -> Unit,
    onRemoveO: () -> Unit,
    onIdentify: (() -> Unit)?,
    onOpen: () -> Unit,
) {
    val scene = post.scene.scene
    val thumb = rememberStashThumbnailModel(scene.thumbnailUrl, profile)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(active) {
                detectTapGestures { offset ->
                    // Same as For You: the middle plays and pauses, the rest shows or hides the controls.
                    if (active && isForYouCenterTap(offset.x, offset.y, size.width.toFloat(), size.height.toFloat())) {
                        video.togglePause()
                    } else {
                        onToggleChrome()
                    }
                }
            },
    ) {
        if (!(active && video.activeSceneId == scene.id && video.firstFrameShown)) {
            AsyncImage(model = thumb, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        if (active) ScenePreviewSurface(video, scene.id, fit = true)
        if (active && video.paused) {
            Box(
                Modifier.align(Alignment.Center).size(72.dp).background(StashColors.Scrim, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp)) }
        }
        PostChrome(
            visible = chromeVisible,
            performers = post.scene.performers,
            title = scene.title,
            meta = listOfNotNull(scene.studio.takeIf { it.isNotBlank() && it != "Stash" }, post.scene.date).joinToString(" · "),
            profile = profile,
            onOpenPerformer = onOpenPerformer,
        ) {
            val stars = ratingStepForStashRating100(scene.rating100) / 2f
            RailButton(
                icon = if (stars > 0f) Icons.Filled.Star else Icons.Outlined.StarBorder,
                label = if (stars > 0f) (if (stars % 1f == 0f) stars.toInt().toString() else stars.toString()) else null,
                description = stashString(R.string.for_you_rate),
                tint = if (stars > 0f) MaterialTheme.colorScheme.primary else Color.White,
                onClick = onRate,
            )
            RailButton(
                icon = Icons.Outlined.WaterDrop,
                label = (scene.oCounter ?: 0).toString(),
                description = stashString(R.string.for_you_o_counter, scene.oCounter ?: 0),
                haptic = StashHaptic.Tick,
                onLongClick = onRemoveO,
                onClick = onAddO,
            )
            onIdentify?.let { RailButton(Icons.Outlined.Face, null, stashString(R.string.identify_title_scene), onClick = it) }
            RailButton(Icons.AutoMirrored.Outlined.OpenInNew, stashString(R.string.feed_fullscreen_video), stashString(R.string.for_you_open_full), onClick = onOpen)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryPage(
    post: HomeFeedItem.GalleryPost,
    startPhoto: Int,
    viewModel: HomeFeedViewModel,
    profile: StashServerProfile?,
    chromeVisible: Boolean,
    onToggleChrome: () -> Unit,
    onOpenPerformer: (String) -> Unit,
    onIdentify: ((String?) -> Unit)?,
    onOpen: (() -> Unit)?,
) {
    val gallery = post.gallery.gallery
    val loaded = viewModel.galleryImages[gallery.id]?.images.orEmpty()
    val total = maxOf(gallery.imageCount ?: 0, loaded.size)
    val photos = rememberPagerState(initialPage = startPhoto) { maxOf(loaded.size, 1) }
    LaunchedEffect(gallery.id) { viewModel.ensureGalleryImages(gallery.id) }
    LaunchedEffect(photos, loaded.size, total) {
        snapshotFlow { photos.currentPage }.collect { page ->
            FeedFullscreenState.photoByKey[post.key] = page
            if (page >= loaded.size - 3 && loaded.size < total) viewModel.loadMoreGalleryImages(gallery.id)
        }
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onToggleChrome() } }) {
        HorizontalPager(state = photos, beyondViewportPageCount = 1, modifier = Modifier.fillMaxSize()) { page ->
            val image = loaded.getOrNull(page)
            val model = rememberStashThumbnailModel(image?.bestViewerImageUrl ?: gallery.bestThumbnailUrl, profile)
            AsyncImage(model = model, contentDescription = image?.title ?: gallery.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        if (total > 1) {
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Text(
                    "${photos.currentPage + 1} / $total",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(16.dp)
                        .background(StashColors.Scrim, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        PostChrome(
            visible = chromeVisible,
            performers = post.gallery.performers,
            title = post.displayTitle(),
            meta = listOfNotNull(gallery.studio, gallery.date).joinToString(" · "),
            profile = profile,
            onOpenPerformer = onOpenPerformer,
        ) {
            onIdentify?.let { identify ->
                RailButton(Icons.Outlined.Face, null, stashString(R.string.identify_title_gallery)) {
                    identify(loaded.getOrNull(photos.currentPage)?.id)
                }
            }
            onOpen?.let { open ->
                RailButton(Icons.AutoMirrored.Outlined.OpenInNew, stashString(R.string.feed_fullscreen_gallery), stashString(R.string.home_feed_open_gallery), onClick = open)
            }
        }
    }
}

/** Bottom info (performers, title, meta) on a soft scrim and the action rail on the right. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PostChrome(
    visible: Boolean,
    performers: List<FeedPerformer>,
    title: String,
    meta: String,
    profile: StashServerProfile?,
    onOpenPerformer: (String) -> Unit,
    rail: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, StashColors.ScrimStrong)))
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 48.dp, bottom = 20.dp),
        ) {
            Column(Modifier.align(Alignment.BottomStart).padding(end = 72.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                performers.firstOrNull()?.let { lead ->
                    Row(
                        Modifier.stashPressable { onOpenPerformer(lead.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PerformerImage(name = lead.name, imageUrl = lead.imageUrl, serverProfile = profile, shape = CircleShape, modifier = Modifier.size(32.dp))
                        Text(
                            performers.take(3).joinToString(", ") { it.name } + if (performers.size > 3) " +${performers.size - 3}" else "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (title.isNotBlank()) {
                    Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                }
            }
            Column(
                Modifier.align(Alignment.BottomEnd),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { rail() }
        }
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String?,
    description: String,
    tint: Color = Color.White,
    haptic: StashHaptic = StashHaptic.None,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(56.dp)
            .stashPressable(haptic = haptic, onLongClick = onLongClick, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(46.dp).background(StashColors.ScrimSubtle, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
        label?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = Color.White, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, description: String, haptic: StashHaptic = StashHaptic.None, onClick: () -> Unit) {
    Box(
        Modifier
            .stashPressable(haptic = haptic, onClick = onClick)
            .size(44.dp)
            .background(StashColors.Scrim, CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)) }
}
