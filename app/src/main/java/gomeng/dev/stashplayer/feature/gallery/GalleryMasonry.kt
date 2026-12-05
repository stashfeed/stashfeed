package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.animation.togetherWith

import gomeng.dev.stashplayer.core.ui.components.StashDeleteKind
import gomeng.dev.stashplayer.core.ui.components.StashDeleteDialog
import androidx.compose.material.icons.outlined.Delete
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.stashRating100ForRatingStep
import gomeng.dev.stashplayer.core.ui.components.StashStarRatingSlider
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashHaptic
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable

/** Width / height of a photo for the masonry grid, kept between portrait 3:5 and landscape 9:5 so no tile gets extreme. */
fun galleryTileAspect(width: Int?, height: Int?): Float {
    if (width == null || height == null || width <= 0 || height <= 0) return 1f
    return (width.toFloat() / height).coerceIn(0.6f, 1.8f)
}

/** Next column count after a pinch: spreading fingers (zoom in) shows fewer, bigger photos. */
fun galleryColumnsAfterPinch(columns: Int, zoom: Float, min: Int = 2, max: Int = 6): Int = when {
    zoom > 1.25f -> (columns - 1).coerceAtLeast(min)
    zoom < 0.8f -> (columns + 1).coerceAtMost(max)
    else -> columns
}

/** Two-finger pinch on a grid changes [columns]; one-finger scrolling is left alone. */
fun Modifier.pinchToChangeColumns(columns: Int, onChange: (Int) -> Unit): Modifier = pointerInput(columns) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var zoom = 1f
        var multiTouch = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                multiTouch = true
                zoom *= event.calculateZoom()
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (multiTouch) {
            val next = galleryColumnsAfterPinch(columns, zoom)
            if (next != columns) onChange(next)
        }
    }
}

/** Which photos are picked; empty = not selecting. */
class GalleryPhotoSelection {
    var ids by mutableStateOf(emptySet<String>())
    val active: Boolean get() = ids.isNotEmpty()
    fun toggle(id: String) { ids = if (id in ids) ids - id else ids + id }
    fun clear() { ids = emptySet() }
}

/**
 * Photos in their own proportions (masonry). Long-press starts selecting; while selecting, a tap adds or removes.
 * [header] and [footer] span the full width.
 */
@Composable
internal fun GalleryPhotoMasonry(
    images: List<GalleryImageModel>,
    serverProfile: StashServerProfile,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    selection: GalleryPhotoSelection,
    onOpen: (Int) -> Unit,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: (LazyStaggeredGridScope.() -> Unit)? = null,
    footer: (LazyStaggeredGridScope.() -> Unit)? = null,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columns),
        state = state,
        modifier = modifier.fillMaxSize().pinchToChangeColumns(columns, onColumnsChange),
        contentPadding = contentPadding,
        verticalItemSpacing = 3.dp,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        header?.invoke(this)
        itemsIndexed(images, key = { _, image -> image.id }, contentType = { _, _ -> "photo" }) { index, image ->
            MasonryTile(
                image = image,
                serverProfile = serverProfile,
                selected = image.id in selection.ids,
                selecting = selection.active,
                onClick = { if (selection.active) selection.toggle(image.id) else onOpen(index) },
                onLongClick = { selection.toggle(image.id) },
            )
        }
        footer?.invoke(this)
    }
}

@Composable
private fun MasonryTile(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    selected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(StashRadius.XS)
    Box(
        modifier = Modifier
            .stashPressable(
                role = if (selecting) Role.Checkbox else Role.Button,
                haptic = if (selecting) StashHaptic.Tick else StashHaptic.None,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .fillMaxWidth()
            .aspectRatio(galleryTileAspect(image.width, image.height))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
    ) {
        val model = rememberStashThumbnailModel(image.thumbnailUrl ?: image.previewUrl ?: image.imageUrl, serverProfile)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (selecting) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(if (selected) Color.White else Color.Black.copy(alpha = 0.3f), CircleShape),
            )
        }
    }
}

/** Floating bar while photos are selected: count, rate, add a performer, cancel. */
@Composable
internal fun GalleryPhotoSelectionBar(
    count: Int,
    onRate: (Int?) -> Unit,
    onAddPerformer: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    var rateOpen by remember { mutableStateOf(false) }
    gomeng.dev.stashplayer.core.ui.designsystem.StashFloatingToolbar(modifier = modifier.padding(16.dp)) {
        IconButton(onClick = onClear) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.gallery_selection_clear)) }
        androidx.compose.animation.AnimatedContent(
            targetState = count,
            transitionSpec = {
                val up = targetState > initialState
                (androidx.compose.animation.slideInVertically(gomeng.dev.stashplayer.core.ui.designsystem.stashSpring()) { if (up) it else -it } +
                    androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutVertically(gomeng.dev.stashplayer.core.ui.designsystem.stashSpring()) { if (up) -it else it } +
                        androidx.compose.animation.fadeOut())
            },
            label = "selectionCount",
        ) { shown ->
            Text(
                pluralStringResource(R.plurals.gallery_selection_count, shown, shown),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        IconButton(onClick = { rateOpen = true }) { Icon(Icons.Outlined.StarBorder, contentDescription = stringResource(R.string.gallery_selection_rate)) }
        IconButton(onClick = onAddPerformer) { Icon(Icons.Outlined.PersonAdd, contentDescription = stringResource(R.string.gallery_selection_add_performer)) }
        onDelete?.let { delete ->
            IconButton(onClick = delete) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete_action), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (rateOpen) {
        var step by remember { mutableIntStateOf(0) }
        val haptics = rememberStashHaptics()
        AlertDialog(
            onDismissRequest = { rateOpen = false },
            title = { Text(pluralStringResource(R.plurals.gallery_selection_rate_title, count, count)) },
            text = {
                StashStarRatingSlider(
                    ratingStep = step,
                    contentDescriptionPrefix = stringResource(R.string.gallery_selection_rate),
                    enabled = true,
                    onSelectRatingStep = { step = it },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    rateOpen = false
                    haptics.confirm()
                    onRate(stashRating100ForRatingStep(step))
                }) { Text(stringResource(R.string.gallery_selection_apply)) }
            },
            dismissButton = { TextButton(onClick = { rateOpen = false }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
}

/**
 * Masonry photos with selection: pinch changes columns (kept while the app runs), long-press selects,
 * the bar rates or adds a performer to all selected photos at once.
 */
@Composable
internal fun GalleryPhotoGrid(
    images: List<GalleryImageModel>,
    serverProfile: StashServerProfile,
    defaultColumns: Int,
    onOpen: (Int) -> Unit,
    state: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    header: (LazyStaggeredGridScope.() -> Unit)? = null,
    footer: (LazyStaggeredGridScope.() -> Unit)? = null,
    /** The month to show in the date pill while scrolling; null when the order isn't by time. */
    dateLabel: ((GalleryImageModel) -> String?)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var columns by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(GalleryGridColumns.value ?: defaultColumns) }
    val selection = remember { GalleryPhotoSelection() }
    var pickPerformer by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Deleted here: hidden at once, before the list behind it reloads.
    var deletedIds by remember { mutableStateOf(emptySet<String>()) }
    val shown = remember(images, deletedIds) { if (deletedIds.isEmpty()) images else images.filter { it.id !in deletedIds } }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val editing = remember(serverProfile) {
        gomeng.dev.stashplayer.core.network.StashItemEditing(gomeng.dev.stashplayer.core.network.StashGraphQlClient(serverProfile))
    }
    androidx.activity.compose.BackHandler(enabled = selection.active) { selection.clear() }

    fun runBulk(action: suspend (List<String>) -> Unit) {
        val ids = selection.ids.toList()
        scope.launchCatching(
            block = { action(ids) },
            onDone = { failure ->
                if (failure == null) selection.clear()
                snackbar.showSnackbar(
                    failure?.message ?: context.resources.getQuantityString(R.plurals.gallery_selection_saved, ids.size, ids.size),
                )
            },
        )
    }

    Box(Modifier.fillMaxSize()) {
        GalleryPhotoMasonry(
            images = shown,
            serverProfile = serverProfile,
            columns = columns,
            onColumnsChange = { columns = it; GalleryGridColumns.value = it },
            selection = selection,
            onOpen = { index ->
                val id = shown.getOrNull(index)?.id
                val original = images.indexOfFirst { it.id == id }
                if (original >= 0) onOpen(original)
            },
            state = state,
            contentPadding = contentPadding,
            header = header,
            footer = footer,
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = selection.active,
            enter = gomeng.dev.stashplayer.core.ui.designsystem.StashFloatingToolbarEnter,
            exit = gomeng.dev.stashplayer.core.ui.designsystem.StashFloatingToolbarExit,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        ) {
            GalleryPhotoSelectionBar(
                count = selection.ids.size,
                onRate = { rating -> runBulk { editing.rateImages(it, rating) } },
                onAddPerformer = { pickPerformer = true },
                onClear = { selection.clear() },
                onDelete = { confirmDelete = true },
            )
        }
        if (dateLabel != null) {
            GalleryDatePill(
                images = shown,
                state = state,
                dateLabel = dateLabel,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = contentPadding.calculateTopPadding() + 12.dp),
            )
        }
        androidx.compose.material3.SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
    if (confirmDelete) {
        StashDeleteDialog(
            kind = StashDeleteKind.Image,
            count = selection.ids.size,
            onDismiss = { confirmDelete = false },
            onDelete = { deleteFile ->
                confirmDelete = false
                val ids = selection.ids.toList()
                scope.launchCatching(
                    block = { editing.deleteImages(ids, deleteFile) },
                    onDone = { failure ->
                        if (failure == null) {
                            deletedIds = deletedIds + ids
                            selection.clear()
                        }
                        snackbar.showSnackbar(failure?.message ?: context.resources.getQuantityString(R.plurals.delete_images_done, ids.size, ids.size))
                    },
                )
            },
        )
    }
    if (pickPerformer) {
        gomeng.dev.stashplayer.feature.edit.EntityPickerSheet(
            kind = gomeng.dev.stashplayer.feature.edit.PickerKind.Performer,
            editing = editing,
            selected = emptyList(),
            onPick = { ref ->
                pickPerformer = false
                runBulk { editing.addPerformerToImages(it, ref) }
            },
            onDismiss = { pickPerformer = false },
        )
    }
}

/** The column count you pinched to, shared by all photo grids while the app runs. */
internal object GalleryGridColumns {
    var value: Int? = null
}

private fun kotlinx.coroutines.CoroutineScope.launchCatching(
    block: suspend () -> Unit,
    onDone: suspend (Throwable?) -> Unit,
) {
    launch {
        val failure = runCatching { block() }.exceptionOrNull()
        onDone(failure)
    }
}

/** Shows the month of the topmost visible photo while you scroll; hides a moment after you stop. */
@Composable
private fun GalleryDatePill(
    images: List<GalleryImageModel>,
    state: LazyStaggeredGridState,
    dateLabel: (GalleryImageModel) -> String?,
    modifier: Modifier = Modifier,
) {
    val byId = remember(images) { images.associateBy { it.id } }
    val label by remember(byId, dateLabel) {
        androidx.compose.runtime.derivedStateOf {
            state.layoutInfo.visibleItemsInfo
                .asSequence()
                .mapNotNull { info -> (info.key as? String)?.let(byId::get) }
                .firstNotNullOfOrNull(dateLabel)
        }
    }
    val scrolling = state.isScrollInProgress
    var visible by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(scrolling) {
        if (scrolling) {
            visible = true
        } else {
            kotlinx.coroutines.delay(GALLERY_DATE_PILL_LINGER_MS)
            visible = false
        }
    }
    gomeng.dev.stashplayer.core.ui.designsystem.StashDatePill(label = label, visible = visible, modifier = modifier)
}

internal const val GALLERY_DATE_PILL_LINGER_MS = 1200L

/** "März 2026" from a Stash date ("2026-03-14") or time ("2026-03-14T10:00:00+01:00"); null if unreadable. */
internal fun galleryMonthLabel(raw: String?, locale: java.util.Locale = java.util.Locale.getDefault()): String? {
    val text = raw?.trim()?.takeIf { it.length >= 7 } ?: return null
    val month = runCatching { java.time.YearMonth.parse(text.substring(0, 7)) }.getOrNull() ?: return null
    return month.format(java.time.format.DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
