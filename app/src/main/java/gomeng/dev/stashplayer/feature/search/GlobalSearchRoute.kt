package gomeng.dev.stashplayer.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.components.StashSearchPill
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpace
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashTonalPill
import gomeng.dev.stashplayer.core.ui.designsystem.stashPressable
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.delay

private const val SEARCH_DEBOUNCE_MS = 300L
private const val PER_KIND_OVERVIEW = 12
private const val PER_KIND_SINGLE = 48

/**
 * Explore's search across everything: one field, chips to narrow to one kind, the best matches per kind as rows
 * with "See all" into Explore's own lists, and the last searches while the field is empty.
 */
@Composable
fun GlobalSearchRoute(
    isFoldLikeLayout: Boolean,
    onBack: () -> Unit,
    onOpenScene: (sceneId: String, scenes: List<SceneCardModel>) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenPhoto: (index: Int, images: List<GalleryImageModel>) -> Unit,
    onOpenPerformer: (String) -> Unit,
    onSeeAll: (ExploreHandoff) -> Unit,
) {
    val context = LocalContext.current
    val settings = remember(context) { StashSettingsRepository(context) }
    val profile by settings.serverProfile.collectAsState(initial = null)
    val recent = remember(context) { RecentSearches(context) }
    val recentItems by recent.items.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<SearchKind?>(null) }
    var result by remember { mutableStateOf<GlobalSearchResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val query = input.trim()
    val horizontal = if (isFoldLikeLayout) StashSpacing.ScreenHorizontalExpanded else StashSpacing.ScreenHorizontalCompact

    LaunchedEffect(Unit) { if (input.isEmpty()) runCatching { focus.requestFocus() } }
    LaunchedEffect(query, kind == null, profile) {
        val activeProfile = profile
        if (query.length < RecentSearches.MIN_QUERY || activeProfile == null) {
            result = null
            loading = false
            error = null
            return@LaunchedEffect
        }
        delay(SEARCH_DEBOUNCE_MS)
        loading = true
        runCatching { StashGraphQlClient(activeProfile).globalSearch(query, if (kind == null) PER_KIND_OVERVIEW else PER_KIND_SINGLE) }
            .onSuccess {
                result = it
                error = null
            }
            .onFailure { error = it.message }
        loading = false
    }

    // Opening a result keeps the search in the recent list.
    fun commit(action: () -> Unit) {
        recent.add(query)
        keyboard?.hide()
        action()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = StashSpace.XS, end = horizontal, top = StashSpace.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stashString(R.string.performer_back))
            }
            StashSearchPill(
                value = input,
                onValueChange = { input = it },
                onClear = { input = "" },
                placeholder = stashString(R.string.search_everything_placeholder),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontal, vertical = StashSpace.S),
            horizontalArrangement = Arrangement.spacedBy(StashSpace.S),
        ) {
            item(key = "all") {
                StashTonalPill(onClick = { kind = null }, selected = kind == null) { Text(stashString(R.string.search_kind_all)) }
            }
            items(SearchKind.entries, key = { it.name }) { entry ->
                val count = result?.counts?.get(entry)
                StashTonalPill(onClick = { kind = if (kind == entry) null else entry }, selected = kind == entry) {
                    Text(if (count != null && query.isNotEmpty()) "${stashString(entry.label)} · $count" else stashString(entry.label))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        val current = result
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = StashSpace.S, bottom = StashSpacing.BottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(StashSpace.L),
        ) {
            when {
                query.length < RecentSearches.MIN_QUERY -> recentSection(
                    items = recentItems,
                    horizontal = horizontal,
                    onPick = { input = it },
                    onRemove = recent::remove,
                    onClear = recent::clear,
                )
                error != null && current == null -> item(key = "error") {
                    Text(
                        stashString(R.string.search_error, error.orEmpty()),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = horizontal),
                    )
                }
                current != null && current.isEmpty -> item(key = "empty") {
                    Text(
                        stashString(R.string.search_no_results, query),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = horizontal),
                    )
                }
                current != null -> SearchKind.entries.filter { kind == null || it == kind }.forEach { entry ->
                    val total = current.counts[entry] ?: 0
                    if (total == 0) return@forEach
                    val seeAll: (() -> Unit)? = when (entry) {
                        SearchKind.Videos -> { { commit { onSeeAll(ExploreHandoff.Videos(query = query)) } } }
                        SearchKind.Galleries -> { { commit { onSeeAll(ExploreHandoff.Galleries(query)) } } }
                        SearchKind.Images -> { { commit { onSeeAll(ExploreHandoff.Images(query)) } } }
                        else -> null
                    }
                    item(key = "header-$entry") {
                        SectionHeader(
                            title = stashString(entry.label),
                            count = total,
                            horizontal = horizontal,
                            onSeeAll = seeAll,
                        )
                    }
                    item(key = "body-$entry") {
                        when (entry) {
                            SearchKind.Videos -> MediaRow(
                                items = current.scenes,
                                horizontal = horizontal,
                                aspect = 16f / 9f,
                                width = 200,
                                image = { it.thumbnailUrl },
                                title = { it.title },
                                subtitle = { scene -> listOf(scene.studio, scene.durationText).filter(String::isNotBlank).joinToString(" · ") },
                                profile = profile,
                                onClick = { index -> commit { onOpenScene(current.scenes[index].id, current.scenes) } },
                            )
                            SearchKind.Galleries -> MediaRow(
                                items = current.galleries,
                                horizontal = horizontal,
                                aspect = 3f / 4f,
                                width = 132,
                                image = { it.imageUrl },
                                title = { it.title },
                                subtitle = { gallery -> gallery.subtitle?.let { stashString(R.string.search_photo_count, it) }.orEmpty() },
                                profile = profile,
                                onClick = { index -> commit { onOpenGallery(current.galleries[index].id) } },
                            )
                            SearchKind.Images -> MediaRow(
                                items = current.images,
                                horizontal = horizontal,
                                aspect = 1f,
                                width = 112,
                                image = { it.thumbnailUrl },
                                title = { null },
                                subtitle = { "" },
                                profile = profile,
                                onClick = { index -> commit { onOpenPhoto(index, current.images) } },
                            )
                            SearchKind.Performers -> PeopleRow(
                                items = current.performers,
                                horizontal = horizontal,
                                profile = profile,
                                onClick = { hit -> commit { onOpenPerformer(hit.id) } },
                            )
                            SearchKind.Studios -> NameRow(
                                items = current.studios,
                                horizontal = horizontal,
                                icon = Icons.Outlined.Storefront,
                                onClick = { hit -> commit { onSeeAll(ExploreHandoff.Videos(studio = hit)) } },
                            )
                            SearchKind.Tags -> NameRow(
                                items = current.tags,
                                horizontal = horizontal,
                                icon = Icons.Outlined.Sell,
                                onClick = { hit -> commit { onSeeAll(ExploreHandoff.Videos(tag = hit)) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val SearchKind.label: Int
    get() = when (this) {
        SearchKind.Videos -> R.string.search_kind_videos
        SearchKind.Galleries -> R.string.search_kind_galleries
        SearchKind.Images -> R.string.search_kind_photos
        SearchKind.Performers -> R.string.search_kind_performers
        SearchKind.Studios -> R.string.search_kind_studios
        SearchKind.Tags -> R.string.search_kind_tags
    }

private fun LazyListScope.recentSection(
    items: List<String>,
    horizontal: androidx.compose.ui.unit.Dp,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (items.isEmpty()) {
        item(key = "hint") {
            Text(
                stashString(R.string.search_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
        return
    }
    item(key = "recent-header") {
        Row(Modifier.fillMaxWidth().padding(start = horizontal, end = horizontal - 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stashString(R.string.search_recent), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text(stashString(R.string.search_clear_recent)) }
        }
    }
    items(items, key = { "recent-$it" }) { entry ->
        Row(
            modifier = Modifier.fillMaxWidth().stashPressable { onPick(entry) }.padding(start = horizontal, end = horizontal - 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(entry, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = StashSpace.M))
            IconButton(onClick = { onRemove(entry) }) {
                Icon(Icons.Outlined.Close, contentDescription = stashString(R.string.search_remove_recent), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, horizontal: androidx.compose.ui.unit.Dp, onSeeAll: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = horizontal, end = if (onSeeAll != null) horizontal - 12.dp else horizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            " $count",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text(stashString(R.string.search_see_all)) }
    }
}

@Composable
private fun <T> MediaRow(
    items: List<T>,
    horizontal: androidx.compose.ui.unit.Dp,
    aspect: Float,
    width: Int,
    image: (T) -> String?,
    title: (T) -> String?,
    subtitle: (T) -> String,
    profile: StashServerProfile?,
    onClick: (Int) -> Unit,
) {
    LazyRow(contentPadding = PaddingValues(horizontal = horizontal), horizontalArrangement = Arrangement.spacedBy(StashSpace.S)) {
        items(items.size) { index ->
            val entry = items[index]
            Column(
                modifier = Modifier.stashPressable { onClick(index) }.width(width.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AsyncImage(
                    model = rememberStashThumbnailModel(image(entry), profile),
                    contentDescription = title(entry),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(StashRadius.Tile))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
                title(entry)?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                subtitle(entry).takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PeopleRow(items: List<SearchHit>, horizontal: androidx.compose.ui.unit.Dp, profile: StashServerProfile?, onClick: (SearchHit) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = horizontal), horizontalArrangement = Arrangement.spacedBy(StashSpace.M)) {
        items(items, key = { it.id }) { hit ->
            Column(
                modifier = Modifier.stashPressable { onClick(hit) }.width(76.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AsyncImage(
                    model = rememberStashThumbnailModel(hit.imageUrl, profile),
                    contentDescription = hit.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
                Text(hit.title, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NameRow(items: List<SearchHit>, horizontal: androidx.compose.ui.unit.Dp, icon: ImageVector, onClick: (SearchHit) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = horizontal), horizontalArrangement = Arrangement.spacedBy(StashSpace.S)) {
        items(items, key = { it.id }) { hit ->
            StashTonalPill(onClick = { onClick(hit) }) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    listOfNotNull(hit.title, hit.subtitle?.takeIf { it != "0" }).joinToString("  "),
                    modifier = Modifier.padding(start = 6.dp),
                    maxLines = 1,
                )
            }
        }
    }
}
