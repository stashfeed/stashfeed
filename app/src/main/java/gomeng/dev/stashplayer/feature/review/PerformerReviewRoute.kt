package gomeng.dev.stashplayer.feature.review

import coil3.request.crossfade
import gomeng.dev.stashplayer.core.ui.components.stashHeaders
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import androidx.compose.foundation.lazy.LazyRow
import gomeng.dev.stashplayer.core.network.ReviewIndexFace
import gomeng.dev.stashplayer.core.network.ReviewMagnetDetail
import gomeng.dev.stashplayer.core.network.ReviewMagnet
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Snackbar
import kotlinx.coroutines.delay
import gomeng.dev.stashplayer.core.network.ReviewPerformerHit
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import gomeng.dev.stashplayer.core.network.reviewBoxName
import gomeng.dev.stashplayer.core.network.ReviewLink
import androidx.compose.material3.AssistChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.PerformerReviewClient
import gomeng.dev.stashplayer.core.network.PerformerReviewSettings
import gomeng.dev.stashplayer.core.network.ReviewAuthException
import gomeng.dev.stashplayer.core.network.ReviewBucket
import gomeng.dev.stashplayer.core.network.ReviewCalibration
import gomeng.dev.stashplayer.core.network.ReviewDecision
import gomeng.dev.stashplayer.core.network.ReviewGroup
import gomeng.dev.stashplayer.core.network.ReviewItem
import gomeng.dev.stashplayer.core.network.ReviewSummary
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.defaultPerformerReviewUrl
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import kotlinx.coroutines.launch

enum class ReviewTab { Open, History, Calibration, Index }

/**
 * The performer review in the app: the same queue as the web page of the review service
 * (open suggestions per performer, history with undo, calibration of the automatic threshold).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerformerReviewRoute(
    onBack: () -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenPerformer: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val viewModel: PerformerReviewViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    val reviewSettings = viewModel.reviewSettings
    val stashSettings = viewModel.stashSettings
    val profile by stashSettings.serverProfile.collectAsState(initial = null)
    val savedUrl by reviewSettings.url.collectAsState(initial = null)
    val savedToken by reviewSettings.token.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val url = savedUrl ?: profile?.baseUrl?.let(::defaultPerformerReviewUrl)
    val client = remember(url, savedToken) {
        val token = savedToken ?: return@remember null
        url?.let { PerformerReviewClient(it, token) }
    }

    var tab by viewModel::tab
    var reload by viewModel::reload
    var magnetReload by viewModel::magnetReload
    var summary by viewModel::summary
    var error by viewModel::error
    var needsKey by viewModel::needsKey
    var openGroup by viewModel::openGroup
    // Performers finished in this session: drives the progress bar while working through the queue.
    var doneInSession by viewModel::doneInSession
    val advanceToNext: () -> Unit = {
        doneInSession += 1
        openGroup = nextReviewGroup(summary?.groups.orEmpty(), openGroup?.key)
    }
    var openMagnet by viewModel::openMagnet

    LaunchedEffect(client, reload) {
        val active = client ?: return@LaunchedEffect
        error = null
        runCatching { active.summary() }
            .onSuccess { summary = it; needsKey = false }
            .onFailure { failure ->
                if (failure is ReviewAuthException) needsKey = true else error = failure.message ?: failure::class.simpleName
            }
    }

    BackHandler(enabled = openGroup != null) { openGroup = null }
    BackHandler(enabled = openMagnet != null && openGroup == null) { openMagnet = null }

    fun openItem(stashUrl: String, kind: String, itemId: String) {
        if (kind == "scene") {
            onOpenScene(itemId)
        } else if (stashUrl.isNotBlank()) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$stashUrl/images/$itemId"))) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        openGroup?.name ?: openMagnet?.name ?: stringResource(R.string.review_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (openGroup != null) openGroup = null else if (openMagnet != null) openMagnet = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.review_back))
                    }
                },
                actions = {
                    if (client != null && !needsKey && openGroup == null && openMagnet == null) {
                        IconButton(onClick = { reload += 1 }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.review_retry))
                        }
                    }
                },
            )
        },
        snackbarHost = {
            // Swipe sideways to dismiss; in a group it sits above the Save bar so the buttons stay usable.
            SwipeableSnackbarHost(snackbar, Modifier.padding(bottom = if (openGroup != null) 120.dp else if (openMagnet != null) 80.dp else 0.dp))
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val active = client
            when {
                savedToken == null -> CenteredState()
                active == null || needsKey -> ReviewSetup(
                    initialUrl = url.orEmpty(),
                    initialToken = savedToken.orEmpty(),
                    wrongKey = needsKey && !savedToken.isNullOrBlank(),
                    onConnect = { newUrl, newToken ->
                        scope.launch {
                            reviewSettings.save(newUrl, newToken)
                            needsKey = false
                            reload += 1
                        }
                    },
                )
                openMagnet != null && openGroup == null -> ReviewMagnetScreen(
                    client = active,
                    magnet = openMagnet!!,
                    onOpenFace = { face ->
                        when (face.kind) {
                            "performer" -> onOpenPerformer(face.itemId)
                            "folder" -> Unit
                            else -> openItem(summary?.stashUrl.orEmpty(), face.kind, face.itemId)
                        }
                    },
                    onRemoved = { message, faceIds ->
                        scope.launch {
                            val result = snackbar.showSnackbar(message, actionLabel = context.getString(R.string.review_undo), duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) {
                                runCatching { active.restoreFaces(faceIds) }
                                    .onSuccess { magnetReload += 1; snackbar.showSnackbar(context.getString(R.string.review_index_restored)) }
                                    .onFailure { snackbar.showSnackbar(it.message.orEmpty()) }
                            }
                        }
                    },
                    reloadKey = magnetReload,
                    onError = { message -> scope.launch { snackbar.showSnackbar(message) } },
                )
                openGroup != null -> Column(Modifier.fillMaxSize()) {
                    val left = summary?.groups?.count { it.key != openGroup?.key }?.plus(1) ?: 1
                    ReviewProgress(done = doneInSession, left = left)
                    key(openGroup!!.key) { ReviewGroupScreen(
                    client = active,
                    group = openGroup!!,
                    onOpenItem = { item -> openItem(summary?.stashUrl.orEmpty(), item.kind, item.itemId) },
                    onOpenLink = { link ->
                        // The Stash link of a known performer opens their profile in the app.
                        val performerId = openGroup?.performerId
                        if (link.label == "Stash" && performerId != null) {
                            onOpenPerformer(performerId)
                        } else {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url))) }
                        }
                    },
                    onDone = { message, decidedIds ->
                        // Straight on to the next performer; the list only comes back when the queue is empty.
                        advanceToNext()
                        reload += 1
                        scope.launch {
                            if (decidedIds.isEmpty()) {
                                snackbar.showSnackbar(message)
                                return@launch
                            }
                            val result = snackbar.showSnackbar(
                                message,
                                actionLabel = context.getString(R.string.review_undo),
                                duration = SnackbarDuration.Long,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                runCatching { active.undo(decidedIds) }
                                    .onSuccess { reload += 1; snackbar.showSnackbar(context.getString(R.string.review_undone)) }
                                    .onFailure { snackbar.showSnackbar(it.message.orEmpty()) }
                            }
                        }
                    },
                    onReassigned = { message, undoIds, closeGroup ->
                        if (closeGroup) advanceToNext()
                        reload += 1
                        scope.launch {
                            val result = snackbar.showSnackbar(
                                message,
                                actionLabel = context.getString(R.string.review_undo),
                                duration = SnackbarDuration.Long,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                runCatching { active.undo(undoIds) }
                                    .onSuccess { reload += 1; snackbar.showSnackbar(context.getString(R.string.review_undone)) }
                                    .onFailure { snackbar.showSnackbar(it.message.orEmpty()) }
                            }
                        }
                    },
                    onError = { message -> scope.launch { snackbar.showSnackbar(message) } },
                ) }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    PrimaryScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 8.dp) {
                        ReviewTab.entries.forEach { entry ->
                            Tab(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                text = {
                                    Text(
                                        when (entry) {
                                            ReviewTab.Open -> stringResource(R.string.review_tab_open) +
                                                (summary?.counts?.pending?.takeIf { it > 0 }?.let { " ($it)" } ?: "")
                                            ReviewTab.History -> stringResource(R.string.review_tab_history)
                                            ReviewTab.Calibration -> stringResource(R.string.review_tab_calibration)
                                            ReviewTab.Index -> stringResource(R.string.review_tab_index)
                                        },
                                    )
                                },
                            )
                        }
                    }
                    when (tab) {
                        ReviewTab.Open -> ReviewQueue(
                            client = active,
                            summary = summary,
                            error = error,
                            onRetry = { reload += 1 },
                            onOpenGroup = { openGroup = it },
                        )
                        ReviewTab.History -> ReviewHistory(
                            client = active,
                            reloadKey = reload,
                            onOpenItem = { d -> openItem(summary?.stashUrl.orEmpty(), d.kind, d.itemId) },
                            onUndone = {
                                reload += 1
                                scope.launch { snackbar.showSnackbar(context.getString(R.string.review_undone)) }
                            },
                            onError = { message -> scope.launch { snackbar.showSnackbar(message) } },
                        )
                        ReviewTab.Calibration -> ReviewCalibrationTab(
                            client = active,
                            onSaved = { scope.launch { snackbar.showSnackbar(context.getString(R.string.review_config_saved)) } },
                            onError = { message -> scope.launch { snackbar.showSnackbar(message) } },
                        )
                        ReviewTab.Index -> ReviewIndexTab(client = active, reloadKey = magnetReload, onOpen = { openMagnet = it })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val dismissState = rememberSwipeToDismissBoxState()
        LaunchedEffect(dismissState.currentValue) {
            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) data.dismiss()
        }
        SwipeToDismissBox(state = dismissState, backgroundContent = {}) {
            Snackbar(data)
        }
    }
}

@Composable
internal fun rememberReviewImage(url: String?, client: PerformerReviewClient): Any? {
    val context = LocalContext.current
    return remember(url, client) {
        url?.let {
            // Only our own service gets the key; StashDB images are loaded without it.
            ImageRequest.Builder(context).data(it)
                .stashHeaders(if (it.startsWith(client.baseUrl)) client.imageHeaders else emptyMap())
                .crossfade(true)
                .build()
        }
    }
}

@Composable
private fun ReviewSetup(
    initialUrl: String,
    initialToken: String,
    wrongKey: Boolean,
    onConnect: (String, String) -> Unit,
) {
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    var token by rememberSaveable { mutableStateOf(initialToken) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.review_setup_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.review_setup_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text(stringResource(R.string.review_setup_url)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text(stringResource(R.string.review_setup_key)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = wrongKey,
            supportingText = if (wrongKey) ({ Text(stringResource(R.string.review_setup_wrong_key)) }) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onConnect(url, token) },
            enabled = url.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.review_setup_connect)) }
    }
}

@Composable
private fun ReviewQueue(
    client: PerformerReviewClient,
    summary: ReviewSummary?,
    error: String?,
    onRetry: () -> Unit,
    onOpenGroup: (ReviewGroup) -> Unit,
) {
    if (summary == null) {
        CenteredState(error = error?.let { stringResource(R.string.review_setup_unreachable, it) }, onRetry = onRetry)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "stats") {
            val c = summary.counts
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(c.pending, stringResource(R.string.review_stat_open), Modifier.weight(1f))
                Stat(c.approved, stringResource(R.string.review_stat_approved), Modifier.weight(1f))
                Stat(c.rejected, stringResource(R.string.review_stat_rejected), Modifier.weight(1f))
                Stat(c.auto, stringResource(R.string.review_stat_auto), Modifier.weight(1f))
                Stat(c.scanned, stringResource(R.string.review_stat_scanned), Modifier.weight(1f))
            }
        }
        item(key = "phase") {
            Text(
                summary.autoAssignPercent?.let { stringResource(R.string.review_phase_auto, it, summary.reviewMinPercent) }
                    ?: stringResource(R.string.review_phase_learning, summary.reviewMinPercent),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            val w = summary.waiting
            if (w.belowMin > 0 || w.newPeople > 0) {
                val parts = buildList {
                    if (w.belowMin > 0) add(stringResource(R.string.review_hidden_below, w.belowMin, summary.reviewMinPercent))
                    if (w.newPeople > 0) add(pluralStringResource(R.plurals.review_hidden_new, w.newPeople, w.newPeople, summary.newPersonMinItems))
                }
                Text(
                    stringResource(R.string.review_hidden, parts.joinToString(" · ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (summary.groups.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.review_nothing_open),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 32.dp),
                )
            }
        }
        items(summary.groups, key = { it.key }) { group ->
            GroupRow(group, client, watch = group.name.lowercase() in summary.alwaysReview, onClick = { onOpenGroup(group) })
        }
    }
}

@Composable
private fun Stat(value: Int, label: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(StashRadius.Tile))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun GroupRow(group: ReviewGroup, client: PerformerReviewClient, watch: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .stashPressable(role = Role.Button, onClick = onClick)
            .fillMaxWidth()
            .clip(RoundedCornerShape(StashRadius.M))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            AsyncImage(
                model = rememberReviewImage(client.avatarUrl(group), client),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val range = stringResource(R.string.review_group_range, group.best, group.average)
            val videos = if (group.scenes > 0) " · " + pluralStringResource(R.plurals.review_group_videos, group.scenes, group.scenes) else ""
            Text(range + videos, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (group.isNew || group.conflicts > 0 || watch || group.penalty > 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (watch) Pill(stringResource(R.string.review_check_closely), warn = true)
                    if (group.penalty > 0) Pill(stringResource(R.string.review_penalty, group.penalty), warn = true)
                    if (group.isNew) Pill(stringResource(R.string.review_new_from, reviewBoxName(group.stashBox?.domain)), accent = true)
                    if (group.conflicts > 0) Pill(pluralStringResource(R.plurals.review_unsure, group.conflicts, group.conflicts), warn = true)
                }
            }
        }
        Text(
            group.count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Pill(text: String, accent: Boolean = false, warn: Boolean = false, onImage: Boolean = false) {
    val (bg, fg) = when {
        warn -> Color(0x33E0A83A) to Color(0xFFE0A83A)
        accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) to MaterialTheme.colorScheme.primary
        onImage -> StashColors.Scrim to Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(RoundedCornerShape(percent = 50)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReviewGroupScreen(
    client: PerformerReviewClient,
    group: ReviewGroup,
    onOpenItem: (ReviewItem) -> Unit,
    onOpenLink: (ReviewLink) -> Unit,
    onDone: (message: String, decidedIds: List<Long>) -> Unit,
    onReassigned: (message: String, undoIds: List<Long>, closeGroup: Boolean) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberStashHaptics()
    val scope = rememberCoroutineScope()
    var items by remember(group.key) { mutableStateOf<List<ReviewItem>?>(null) }
    var links by remember(group.key) { mutableStateOf<List<ReviewLink>>(emptyList()) }
    var loadError by remember(group.key) { mutableStateOf<String?>(null) }
    var wrong by remember(group.key) { mutableStateOf(emptySet<Long>()) }
    // Everything per performer: moving on to the next one must start clean (not "saving…" from the last one).
    var busy by remember(group.key) { mutableStateOf(false) }
    var confirmAllWrong by remember(group.key) { mutableStateOf(false) }
    var pickOther by remember(group.key) { mutableStateOf(false) }
    var confirmNever by remember(group.key) { mutableStateOf(false) }
    var reassignTo by remember(group.key) { mutableStateOf<ReviewPerformerHit?>(null) }
    var attempt by remember(group.key) { mutableIntStateOf(0) }

    LaunchedEffect(group.key, attempt) {
        loadError = null
        runCatching { client.group(group.key) }
            .onSuccess { items = it.items; links = it.links }
            .onFailure { loadError = it.message }
    }

    fun send(approve: List<Long>, reject: List<Long>) {
        busy = true
        scope.launch {
            runCatching {
                var performerNote: String? = null
                if (approve.isNotEmpty() && group.isNew) {
                    val performer = client.createPerformer(group.key)
                    performerNote = context.getString(
                        if (performer.created) R.string.review_created else R.string.review_already_there,
                        performer.name,
                    )
                }
                val result = client.decide(approve, reject)
                val saved = context.getString(R.string.review_saved, result.approved, result.rejected)
                performerNote?.let { "$it · $saved" } ?: saved
            }.onSuccess { message -> onDone(message, approve + reject) }
                .onFailure { busy = false; onError(it.message ?: it::class.simpleName.orEmpty()) }
        }
    }

    fun reassign(target: ReviewPerformerHit, all: List<ReviewItem>) {
        val ids = wrong.toList()
        busy = true
        scope.launch {
            runCatching { client.reassign(ids, target.id) }
                .onSuccess { r ->
                    busy = false
                    val closeGroup = ids.size >= all.size
                    wrong = emptySet()
                    if (!closeGroup) attempt += 1
                    onReassigned(context.getString(R.string.review_reassigned, r.reassigned, r.name), r.approvedIds + r.rejectedIds, closeGroup)
                }
                .onFailure { busy = false; onError(it.message ?: it::class.simpleName.orEmpty()) }
        }
    }

    fun neverSuggest() {
        busy = true
        scope.launch {
            runCatching { client.neverSuggest(group.key) }
                .onSuccess { r -> onDone(context.getString(R.string.review_never_done, r.name, r.dropped), emptyList()) }
                .onFailure { busy = false; onError(it.message ?: it::class.simpleName.orEmpty()) }
        }
    }

    val list = items
    if (list == null) {
        CenteredState(error = loadError, onRetry = { attempt += 1 })
        return
    }
    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                        AsyncImage(
                            model = rememberReviewImage(client.avatarUrl(group), client),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.review_group_hint), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.review_group_hint_other),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (group.isNew) {
                            Text(
                                stringResource(R.string.review_group_hint_new, reviewBoxName(group.stashBox?.domain)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (links.isNotEmpty()) {
                item(key = "links", span = { GridItemSpan(maxLineSpan) }) {
                    ReviewLinksRow(links = links, onOpenLink = onOpenLink)
                }
            }
            items(list, key = { it.id }) { item ->
                SuggestionTile(
                    item = item,
                    client = client,
                    wrong = item.id in wrong,
                    onToggle = {
                        haptics.tick()
                        wrong = if (item.id in wrong) wrong - item.id else wrong + item.id
                    },
                    onOpen = { onOpenItem(item) },
                )
            }
        }
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.review_right_wrong, list.size - wrong.size, wrong.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (wrong.isNotEmpty()) {
                TextButton(onClick = { pickOther = true }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(pluralStringResource(R.plurals.review_other_person, wrong.size, wrong.size))
                }
            } else {
                TextButton(onClick = { confirmNever = true }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.review_never))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { confirmAllWrong = true }, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.review_all_wrong))
            }
            Button(
                onClick = { send(list.filter { it.id !in wrong }.map { it.id }, wrong.toList()) },
                enabled = !busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(stringResource(if (group.isNew) R.string.review_create_save else R.string.review_save))
                }
            }
        }
    }
    if (pickOther) {
        PerformerPickerSheet(
            client = client,
            excludeKey = group.key,
            onPick = { pickOther = false; reassignTo = it },
            onDismiss = { pickOther = false },
        )
    }
    reassignTo?.let { target ->
        AlertDialog(
            onDismissRequest = { reassignTo = null },
            title = { Text(target.name) },
            text = { Text(pluralStringResource(R.plurals.review_reassign_confirm, wrong.size, wrong.size, target.name, group.name)) },
            confirmButton = {
                TextButton(onClick = { reassignTo = null; reassign(target, list) }) { Text(stringResource(R.string.review_assign)) }
            },
            dismissButton = { TextButton(onClick = { reassignTo = null }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
    if (confirmNever) {
        AlertDialog(
            onDismissRequest = { confirmNever = false },
            title = { Text(stringResource(R.string.review_never_confirm_title, group.name)) },
            text = { Text(stringResource(R.string.review_never_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmNever = false; neverSuggest() }) {
                    Text(stringResource(R.string.review_never), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmNever = false }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
    if (confirmAllWrong) {
        AlertDialog(
            onDismissRequest = { confirmAllWrong = false },
            title = { Text(stringResource(R.string.review_all_wrong_confirm_title)) },
            text = { Text(stringResource(R.string.review_all_wrong_confirm, list.size, group.name)) },
            confirmButton = {
                TextButton(onClick = { confirmAllWrong = false; send(emptyList(), list.map { it.id }) }) {
                    Text(stringResource(R.string.review_reject), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmAllWrong = false }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
}

/** Search Stash performers by name or alias and pick who the marked faces belong to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PerformerPickerSheet(
    client: PerformerReviewClient,
    excludeKey: String,
    onPick: (ReviewPerformerHit) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<ReviewPerformerHit>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { hits = null; error = null; return@LaunchedEffect }
        delay(250)
        runCatching { client.searchPerformers(q) }
            .onSuccess { found -> hits = found.filter { "p:${it.id}" != excludeKey }; error = null }
            .onFailure { error = it.message }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.review_pick_title), style = MaterialTheme.typography.titleMedium)
            val focus = remember { FocusRequester() }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.review_pick_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
            val found = hits
            when {
                error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                query.trim().length < 2 -> Text(
                    stringResource(R.string.review_pick_min),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                found == null -> CircularProgressIndicator(Modifier.size(24.dp))
                found.isEmpty() -> Text(
                    stringResource(R.string.review_pick_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(found, key = { it.id }) { p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(StashRadius.Tile)).stashClickable(role = Role.Button) { onPick(p) }
                                .heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                                AsyncImage(
                                    model = rememberReviewImage("${client.baseUrl}/api/thumb/performer/${p.id}", client),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p.name + (p.disambiguation?.let { " ($it)" } ?: ""),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    stringResource(R.string.review_pick_counts, p.sceneCount, p.imageCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "Check:" and the profile pages of the suggested person; tapping one opens it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewLinksRow(links: List<ReviewLink>, onOpenLink: (ReviewLink) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.review_check),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        links.forEach { link ->
            AssistChip(
                onClick = { onOpenLink(link) },
                label = { Text(link.label) },
                trailingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
        }
    }
}

@Composable
private fun SuggestionTile(
    item: ReviewItem,
    client: PerformerReviewClient,
    wrong: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(StashRadius.Tile)
    val description = if (wrong) {
        stringResource(R.string.review_marked_wrong, item.name, item.percent)
    } else {
        stringResource(R.string.review_marked_right, item.name, item.percent)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                // Tapping toggles both ways: mark as wrong, tap again to un-mark.
                .stashPressable(role = Role.Checkbox, onClick = onToggle)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(if (wrong) Modifier.border(3.dp, MaterialTheme.colorScheme.error, shape) else Modifier)
                .semantics { contentDescription = description },
        ) {
            AsyncImage(
                model = rememberReviewImage(client.pictureUrl(item), client),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (wrong) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                }
            }
            Row(
                Modifier.align(Alignment.BottomStart).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pill("${item.percent} %", onImage = true)
                if (item.isScene) {
                    Icon(
                        Icons.Outlined.Movie,
                        contentDescription = stringResource(R.string.review_video),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp).background(StashColors.Scrim, CircleShape).padding(2.dp),
                    )
                }
            }
            IconButton(onClick = onOpen, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = stringResource(R.string.review_open_item),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp).background(StashColors.Scrim, CircleShape).padding(5.dp),
                )
            }
        }
        val tags = buildList {
            add(sourceLabel(item.source))
            if (item.extraPerson) add(stringResource(R.string.review_extra_person))
            item.folder?.let { add(stringResource(R.string.review_folder, it.same, it.total)) }
        }
        Text(
            tags.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.conflict) Pill(stringResource(R.string.review_also, item.second ?: "?"), warn = true)
    }
}

@Composable
private fun sourceLabel(source: String): String = when (source) {
    "local" -> stringResource(R.string.review_source_local)
    "sense" -> stringResource(R.string.review_source_sense)
    "both" -> stringResource(R.string.review_source_both)
    "manual" -> stringResource(R.string.review_source_manual)
    else -> source
}

@Composable
private fun ReviewHistory(
    client: PerformerReviewClient,
    reloadKey: Int,
    onOpenItem: (ReviewDecision) -> Unit,
    onUndone: () -> Unit,
    onError: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var decisions by remember { mutableStateOf<List<ReviewDecision>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var undoing by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(reloadKey, attempt) {
        error = null
        runCatching { client.recent() }.onSuccess { decisions = it }.onFailure { error = it.message }
    }
    val list = decisions
    if (list == null) {
        CenteredState(error = error, onRetry = { attempt += 1 })
        return
    }
    if (list.isEmpty()) {
        CenteredState(message = stringResource(R.string.review_history_empty))
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(list, key = { it.id }) { d ->
            Row(
                Modifier.fillMaxWidth().stashClickable { onOpenItem(d) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(StashRadius.Tile)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    AsyncImage(
                        model = rememberReviewImage(client.pictureUrl(d), client),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("${d.name}  ${d.percent} %", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val status = when (d.status) {
                        "approved" -> stringResource(R.string.review_status_approved)
                        "rejected" -> stringResource(R.string.review_status_rejected)
                        "auto" -> stringResource(R.string.review_status_auto)
                        else -> d.status
                    }
                    val kind = stringResource(if (d.kind == "scene") R.string.review_video else R.string.review_image)
                    Text(
                        "$status · $kind ${d.itemId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (d.status == "rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    enabled = d.id !in undoing,
                    onClick = {
                        undoing = undoing + d.id
                        scope.launch {
                            runCatching { client.undo(listOf(d.id)) }
                                .onSuccess { onUndone() }
                                .onFailure { onError(it.message.orEmpty()) }
                            undoing = undoing - d.id
                        }
                    },
                ) { Text(stringResource(R.string.review_undo)) }
            }
        }
    }
}

@Composable
private fun ReviewCalibrationTab(
    client: PerformerReviewClient,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<ReviewCalibration?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        error = null
        runCatching { client.calibration() }.onSuccess { data = it }.onFailure { error = it.message }
    }
    val d = data
    if (d == null) {
        CenteredState(error = error, onRetry = { attempt += 1 })
        return
    }
    fun set(percent: Int?) {
        scope.launch {
            runCatching { client.setAutoAssign(percent) }
                .onSuccess { onSaved(); attempt += 1 }
                .onFailure { onError(it.message.orEmpty()) }
        }
    }
    fun setReviewMin(percent: Int) {
        scope.launch {
            runCatching { client.setReviewMin(percent) }
                .onSuccess { onSaved(); attempt += 1 }
                .onFailure { onError(it.message.orEmpty()) }
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.review_calibration_intro, Math.round(d.targetRate * 100).toInt(), d.minDecisions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(R.string.review_calibration_local), style = MaterialTheme.typography.titleSmall)
        BucketTable(d.buckets)
        Text(stringResource(R.string.review_calibration_sense), style = MaterialTheme.typography.titleSmall)
        BucketTable(d.senseOnly)
        Surface(shape = RoundedCornerShape(StashRadius.M), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    d.autoAssignPercent?.let { stringResource(R.string.review_now_auto, it) } ?: stringResource(R.string.review_now_learning),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    d.suggestedAutoPercent?.let { stringResource(R.string.review_suggested, it) } ?: stringResource(R.string.review_too_few),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                d.suggestedAutoPercent?.takeIf { it != d.autoAssignPercent }?.let { suggested ->
                    Button(onClick = { set(suggested) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.review_auto_from, suggested))
                    }
                }
                if (d.autoAssignPercent != null) {
                    OutlinedButton(onClick = { set(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.review_back_to_learning))
                    }
                }
            }
        }
        d.reviewMinPercent?.let { current ->
            Surface(shape = RoundedCornerShape(StashRadius.M), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.review_min_now, current),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        stringResource(R.string.review_min_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        REVIEW_MIN_CHOICES.forEach { value ->
                            if (value == current) {
                                Button(onClick = {}, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.review_min_from, value))
                                }
                            } else {
                                OutlinedButton(onClick = { setReviewMin(value) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.review_min_from, value))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Review thresholds offered in the app, as on the review page. */
internal val REVIEW_MIN_CHOICES = listOf(65, 70, 75)

@Composable
private fun BucketTable(buckets: List<ReviewBucket>) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(StashRadius.Tile)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TableRow(
            stringResource(R.string.review_col_confidence),
            stringResource(R.string.review_col_approved),
            stringResource(R.string.review_col_rejected),
            stringResource(R.string.review_col_rate),
            header = true,
        )
        if (buckets.isEmpty()) {
            Text(stringResource(R.string.review_no_decisions), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        buckets.forEach { b ->
            TableRow("${b.from}–${b.to} %", b.approved.toString(), b.rejected.toString(), b.rate?.let { "${Math.round(it * 100)} %" } ?: "–")
        }
    }
}

@Composable
private fun TableRow(a: String, b: String, c: String, d: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth()) {
        Text(a, style = style, color = color, modifier = Modifier.weight(1.3f))
        Text(b, style = style, color = color, modifier = Modifier.weight(1f))
        Text(c, style = style, color = color, modifier = Modifier.weight(1f))
        Text(d, style = style, color = color, modifier = Modifier.weight(0.8f))
    }
}

@Composable
private fun CenteredState(error: String? = null, message: String? = null, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when {
            error != null -> {
                Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.size(12.dp))
                onRetry?.let { OutlinedButton(onClick = it) { Text(stringResource(R.string.review_retry)) } }
            }
            message != null -> Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> gomeng.dev.stashplayer.core.ui.designsystem.StashLoadingIndicator()
        }
    }
}

/** Open faces in the review: null when the service isn't reachable, -1 when it needs its key. */
@Composable
fun rememberPerformerReviewPending(stashBaseUrl: String?): Int? {
    val context = LocalContext.current
    val reviewSettings = remember(context) { PerformerReviewSettings(context) }
    val savedUrl by reviewSettings.url.collectAsState(initial = null)
    val token by reviewSettings.token.collectAsState(initial = null)
    val url = savedUrl ?: stashBaseUrl?.let(::defaultPerformerReviewUrl)
    var pending by remember(url, token) { mutableStateOf<Int?>(null) }
    LaunchedEffect(url, token) {
        val address = url ?: return@LaunchedEffect
        val key = token ?: return@LaunchedEffect
        pending = runCatching { PerformerReviewClient(address, key).summary().counts.pending }
            .getOrElse { if (it is ReviewAuthException) -1 else null }
    }
    return pending
}

/** Entry on the performer list: open count, or a prompt to connect when the service answers without a key. */
@Composable
fun PerformerReviewBanner(stashBaseUrl: String?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val count = rememberPerformerReviewPending(stashBaseUrl) ?: return
    Row(
        modifier = modifier
            .stashPressable(role = Role.Button, onClick = onOpen)
            .fillMaxWidth()
            .clip(RoundedCornerShape(StashRadius.M))
            .background(if (count > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.review_banner_open), style = MaterialTheme.typography.titleSmall)
            Text(
                when {
                    count < 0 -> stringResource(R.string.review_banner_connect)
                    count == 0 -> stringResource(R.string.review_banner_none)
                    else -> pluralStringResource(R.plurals.review_banner_count, count, count)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (count > 0) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.clip(RoundedCornerShape(percent = 50)).background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** Who is often recognized wrongly, and whose stored faces don't fit her other ones. */
@Composable
private fun ReviewIndexTab(client: PerformerReviewClient, reloadKey: Int, onOpen: (ReviewMagnet) -> Unit) {
    var magnets by remember { mutableStateOf<List<ReviewMagnet>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(reloadKey, attempt) {
        error = null
        runCatching { client.magnets() }.onSuccess { magnets = it }.onFailure { error = it.message }
    }
    val list = magnets
    if (list == null) {
        CenteredState(error = error, onRetry = { attempt += 1 })
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "intro") {
            Text(
                stringResource(R.string.review_index_intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        if (list.isEmpty()) {
            item(key = "empty") {
                Text(stringResource(R.string.review_index_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(list, key = { it.performerId }) { m ->
            Row(
                modifier = Modifier
                    .stashPressable { onOpen(m) }
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StashRadius.M))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    AsyncImage(
                        model = rememberReviewImage("${client.baseUrl}/api/thumb/performer/${m.performerId}", client),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(m.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(R.string.review_index_counts, m.rejected, m.approved, m.faces),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (m.deviating > 0 || m.suspects > 0 || m.removed > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (m.deviating > 0) Pill(pluralStringResource(R.plurals.review_index_deviating, m.deviating, m.deviating), warn = true)
                            if (m.suspects > 0) Pill(pluralStringResource(R.plurals.review_index_suspects, m.suspects, m.suspects))
                            if (m.removed > 0) Pill(stringResource(R.string.review_index_removed_count, m.removed))
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${m.wrongPercent} %", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                    Text(stringResource(R.string.review_index_wrong), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * One performer's stored faces. Pick the ones that don't belong: "Not her" also takes her off those
 * images/videos in Stash, "Only from index" leaves Stash alone (mask, filter, blurry). Both can be restored below.
 */
@Composable
private fun ReviewMagnetScreen(
    client: PerformerReviewClient,
    magnet: ReviewMagnet,
    reloadKey: Int,
    onOpenFace: (ReviewIndexFace) -> Unit,
    onRemoved: (message: String, faceIds: List<Long>) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberStashHaptics()
    val scope = rememberCoroutineScope()
    var detail by remember(magnet.performerId) { mutableStateOf<ReviewMagnetDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var selected by remember(magnet.performerId) { mutableStateOf(emptySet<Long>()) }
    var busy by remember { mutableStateOf(false) }
    var confirmNotHer by remember { mutableStateOf<Boolean?>(null) }
    var confirmRestoreAll by remember { mutableStateOf(false) }
    LaunchedEffect(magnet.performerId, attempt, reloadKey) {
        error = null
        runCatching { client.magnet(magnet.performerId) }
            .onSuccess { d -> detail = d; selected = selected.filter { id -> d.faces.any { it.faceId == id } }.toSet() }
            .onFailure { error = it.message }
    }
    fun restore(ids: List<Long>) {
        busy = true
        scope.launch {
            runCatching { client.restoreFaces(ids) }
                .onSuccess { n -> busy = false; attempt += 1; onError(context.getString(R.string.review_index_restored_count, n)) }
                .onFailure { busy = false; onError(it.message.orEmpty()) }
        }
    }
    val d = detail
    if (d == null) {
        CenteredState(error = error, onRetry = { attempt += 1 })
        return
    }
    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(R.string.review_index_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (d.rejectedCrops.isNotEmpty()) {
                item(key = "wrong", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.review_index_wrongly_as, magnet.name), style = MaterialTheme.typography.bodyMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(d.rejectedCrops) { crop ->
                                AsyncImage(
                                    model = rememberReviewImage(client.cropUrl(crop), client),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(StashRadius.S)),
                                )
                            }
                        }
                    }
                }
            }
            items(d.faces, key = { it.faceId }) { face ->
                IndexFaceTile(
                    face = face,
                    client = client,
                    selected = face.faceId in selected,
                    onToggle = {
                        haptics.tick()
                        selected = if (face.faceId in selected) selected - face.faceId else selected + face.faceId
                    },
                    onOpen = { onOpenFace(face) },
                )
            }
            if (d.removed.isNotEmpty()) {
                item(key = "removed_head", span = { GridItemSpan(maxLineSpan) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                        Text(
                            stringResource(R.string.review_index_removed_title, d.removed.size),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { confirmRestoreAll = true }, enabled = !busy) { Text(stringResource(R.string.review_index_restore_all)) }
                    }
                }
                items(d.removed, key = { "r${it.faceId}" }) { face ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(StashRadius.Tile))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        ) {
                            AsyncImage(
                                model = rememberReviewImage(client.facePictureUrl(face), client),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.55f },
                            )
                            Row(Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                                Pill(stringResource(if (face.notHer) R.string.review_index_not_her_short else R.string.review_index_only_index_short), onImage = true)
                            }
                        }
                        TextButton(onClick = { restore(listOf(face.faceId)) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.review_index_restore))
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (selected.isEmpty()) stringResource(R.string.review_index_tap_to_select)
                else stringResource(R.string.review_index_selected, selected.size, d.faces.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { confirmNotHer = false },
                enabled = selected.isNotEmpty() && !busy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.review_index_only_index)) }
            Button(
                onClick = { confirmNotHer = true },
                enabled = selected.isNotEmpty() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.review_index_not_her)) }
        }
    }
    confirmNotHer?.let { notHer ->
        AlertDialog(
            onDismissRequest = { confirmNotHer = null },
            title = { Text(stringResource(if (notHer) R.string.review_index_not_her else R.string.review_index_only_index)) },
            text = {
                Text(
                    if (notHer) pluralStringResource(R.plurals.review_index_not_her_confirm, selected.size, selected.size, magnet.name)
                    else pluralStringResource(R.plurals.review_index_only_index_confirm, selected.size, selected.size),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmNotHer = null
                    val ids = selected.toList()
                    busy = true
                    scope.launch {
                        runCatching { client.removeFaces(ids, notHer) }
                            .onSuccess { r ->
                                busy = false
                                selected = emptySet()
                                attempt += 1
                                onRemoved(
                                    if (notHer) context.getString(R.string.review_index_removed_not_her, r.removed, r.unassigned)
                                    else context.getString(R.string.review_index_removed, r.removed),
                                    ids,
                                )
                            }
                            .onFailure { busy = false; onError(it.message.orEmpty()) }
                    }
                }) { Text(stringResource(R.string.review_index_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmNotHer = null }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
    if (confirmRestoreAll) {
        AlertDialog(
            onDismissRequest = { confirmRestoreAll = false },
            title = { Text(stringResource(R.string.review_index_restore_all)) },
            text = { Text(pluralStringResource(R.plurals.review_index_restore_all_confirm, d.removed.size, d.removed.size, magnet.name)) },
            confirmButton = {
                TextButton(onClick = { confirmRestoreAll = false; restore(d.removed.map { it.faceId }) }) {
                    Text(stringResource(R.string.review_index_restore))
                }
            },
            dismissButton = { TextButton(onClick = { confirmRestoreAll = false }) { Text(stringResource(R.string.review_cancel)) } },
        )
    }
}

@Composable
private fun IndexFaceTile(
    face: ReviewIndexFace,
    client: PerformerReviewClient,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(StashRadius.Tile)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .stashPressable(role = Role.Checkbox, onClick = onToggle)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(
                    when {
                        selected -> Modifier.border(3.dp, MaterialTheme.colorScheme.error, shape)
                        face.deviates -> Modifier.border(2.dp, Color(0xFFE0A83A), shape)
                        else -> Modifier
                    },
                ),
        ) {
            AsyncImage(
                model = rememberReviewImage(client.facePictureUrl(face), client),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
            if (face.bad > 0 || face.good > 0) {
                Row(Modifier.align(Alignment.BottomStart).padding(6.dp)) { Pill("${face.bad} / ${face.good}", onImage = true) }
            }
            if (face.kind != "folder") {
                IconButton(onClick = onOpen, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = stringResource(R.string.review_open_item),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp).background(StashColors.Scrim, CircleShape).padding(5.dp),
                    )
                }
            }
        }
        val tags = buildList {
            if (face.deviates) add(stringResource(R.string.review_index_deviates))
            if (face.suspect) add(stringResource(R.string.review_index_attracts))
            add(indexSourceLabel(face.source))
        }
        Text(
            tags.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = if (face.deviates) Color(0xFFE0A83A) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        face.like?.let { Pill(stringResource(R.string.review_index_like, it)) }
    }
}

@Composable
private fun indexSourceLabel(source: String): String = when (source) {
    "review" -> stringResource(R.string.review_index_src_review)
    "image" -> stringResource(R.string.review_image)
    "scene" -> stringResource(R.string.review_video)
    "profile" -> stringResource(R.string.review_index_src_profile)
    "folder" -> stringResource(R.string.review_index_src_folder)
    else -> source
}

/** The performer after [currentKey] in the queue (or the first other one), null when nothing is left. */
internal fun nextReviewGroup(groups: List<ReviewGroup>, currentKey: String?): ReviewGroup? {
    val index = groups.indexOfFirst { it.key == currentKey }
    return groups.drop(index + 1).firstOrNull { it.key != currentKey }
        ?: groups.firstOrNull { it.key != currentKey }
}

/** Thin bar while working through the queue: how many performers are done in this session and how many are left. */
@Composable
private fun ReviewProgress(done: Int, left: Int) {
    val total = (done + left).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        androidx.compose.material3.LinearProgressIndicator(
            progress = { done.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            pluralStringResource(R.plurals.review_progress, left, done, left),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
