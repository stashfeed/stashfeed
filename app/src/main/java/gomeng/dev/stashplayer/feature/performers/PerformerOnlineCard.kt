package gomeng.dev.stashplayer.feature.performers

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.OnlineVideo
import gomeng.dev.stashplayer.core.network.cleanSourceUrl
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashTonalPill
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.downloads.DownloadPhase
import gomeng.dev.stashplayer.feature.downloads.StashDownload

/** What can be done with a video found online. */
internal sealed interface OnlineVideoStatus {
    data class InStash(val sceneId: String) : OnlineVideoStatus
    data object Downloadable : OnlineVideoStatus

    /** [progress] 0..1, or null while it isn't known. */
    data class Downloading(val progress: Float?) : OnlineVideoStatus

    /** Downloaded, but Stash hasn't said which scene it became. */
    data object Downloaded : OnlineVideoStatus
    data object Failed : OnlineVideoStatus

    /** Only the page can be opened: a paid site, or no Stash Downloader. */
    data object PageOnly : OnlineVideoStatus
}

/** The newest download of this video decides, then the library, then what the source offers. */
internal fun onlineVideoStatus(
    video: OnlineVideo,
    librarySceneId: String?,
    downloads: List<StashDownload>,
    canDownload: Boolean,
): OnlineVideoStatus {
    val url = video.downloadUrl?.let(::cleanSourceUrl)
    val download = url?.let { wanted -> downloads.firstOrNull { it.url == wanted } }
    return when {
        librarySceneId != null -> OnlineVideoStatus.InStash(librarySceneId)
        download?.active == true -> OnlineVideoStatus.Downloading(download.progress?.percentage?.let { (it / 100f).coerceIn(0f, 1f) })
        download?.sceneId != null -> OnlineVideoStatus.InStash(download.sceneId)
        download?.phase == DownloadPhase.Done -> OnlineVideoStatus.Downloaded
        url == null || !canDownload -> OnlineVideoStatus.PageOnly
        download?.phase == DownloadPhase.Failed -> OnlineVideoStatus.Failed
        else -> OnlineVideoStatus.Downloadable
    }
}

/** The Online tab: the places she can be found, and the videos of the chosen one. */
internal fun LazyGridScope.onlineItems(
    online: PerformerOnlineState,
    downloads: List<StashDownload>,
    videoSpan: Int,
    onOpenPage: (String) -> Unit,
    onOpenScene: (String) -> Unit,
) {
    val sources = online.sources
    val error = online.sourcesError
    if (sources == null) {
        item(key = "online_sources", span = { GridItemSpan(maxLineSpan) }) {
            PagedFooter(isLoading = error == null, error = error, onRetry = online::retrySources)
        }
        return
    }
    if (sources.isEmpty()) {
        item(key = "online_none", span = { GridItemSpan(maxLineSpan) }) { ProfileEmptyText(stashString(R.string.online_no_sources)) }
        return
    }
    item(key = "online_sources", span = { GridItemSpan(maxLineSpan) }) {
        Column(Modifier.padding(top = StashSpacing.CardGap)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap)) {
                sources.forEach { source ->
                    StashTonalPill(onClick = { online.select(source) }, selected = source == online.selected) {
                        Text(source.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        online.totalCount?.let { stashString(R.string.online_count, it) },
                        stashString(R.string.online_library_unknown).takeIf { !online.libraryChecked },
                    ).joinToString(" · "),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilterChip(
                    selected = online.onlyMissing,
                    onClick = { online.onlyMissing = !online.onlyMissing },
                    label = { Text(stashString(R.string.online_only_missing)) },
                )
            }
        }
    }
    val state = online.videos.state
    val shown = state.items.map { it to onlineVideoStatus(it, online.inLibrary[it.key], downloads, online.downloaderInstalled) }
        .filterNot { (_, status) -> online.onlyMissing && status is OnlineVideoStatus.InStash }
    items(shown, key = { (video, _) -> "online:${video.key}" }, span = { GridItemSpan(videoSpan) }, contentType = { "online" }) { (video, status) ->
        OnlineVideoCard(
            video = video,
            status = status,
            onOpenPage = { onOpenPage(video.pageUrl) },
            onOpenScene = onOpenScene,
            onDownload = { online.download(video) },
        )
    }
    when {
        state.isLoading || state.error != null -> item(key = "online_footer", span = { GridItemSpan(maxLineSpan) }) {
            PagedFooter(isLoading = state.isLoading, error = state.error, onRetry = online.videos::retry)
        }
        state.hasLoadedOnce && !state.hasMore && shown.isEmpty() -> item(key = "online_empty", span = { GridItemSpan(maxLineSpan) }) {
            ProfileEmptyText(stashString(if (state.items.isEmpty()) R.string.online_empty else R.string.online_all_in_stash))
        }
    }
}

@Composable
internal fun OnlineVideoCard(
    video: OnlineVideo,
    status: OnlineVideoStatus,
    onOpenPage: () -> Unit,
    onOpenScene: (String) -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openThumbnail = { if (status is OnlineVideoStatus.InStash) onOpenScene(status.sceneId) else onOpenPage() }
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .stashClickable(onClick = openThumbnail)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(StashRadius.Tile))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            // Straight from the site: the Stash login must not go along with these requests.
            AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (status is OnlineVideoStatus.InStash) {
                ThumbnailLabel(stashString(R.string.online_in_stash), Modifier.align(Alignment.TopStart))
            }
            video.durationText?.let { ThumbnailLabel(it, Modifier.align(Alignment.BottomEnd)) }
        }
        Text(
            video.title,
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(video.date, video.studio).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        when (status) {
            is OnlineVideoStatus.InStash -> CardAction(Icons.Outlined.PlayArrow, stashString(R.string.online_play)) { onOpenScene(status.sceneId) }
            OnlineVideoStatus.Downloadable -> CardAction(Icons.Outlined.Download, stashString(R.string.online_download), selected = true, onClick = onDownload)
            OnlineVideoStatus.Failed -> CardAction(Icons.Outlined.Refresh, stashString(R.string.online_download_failed), onClick = onDownload)
            OnlineVideoStatus.Downloaded -> CardAction(Icons.Outlined.Check, stashString(R.string.online_downloaded), enabled = false) {}
            OnlineVideoStatus.PageOnly -> CardAction(Icons.AutoMirrored.Outlined.OpenInNew, stashString(R.string.online_open_page), onClick = onOpenPage)
            is OnlineVideoStatus.Downloading -> StashTonalPill(onClick = {}, enabled = false) {
                val progress = status.progress
                if (progress == null) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
                Text(stashString(R.string.online_downloading), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CardAction(icon: ImageVector, label: String, selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    StashTonalPill(onClick = onClick, selected = selected, enabled = enabled) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ThumbnailLabel(text: String, modifier: Modifier) {
    Text(
        text,
        modifier = modifier
            .padding(6.dp)
            .background(StashColors.Scrim, RoundedCornerShape(StashRadius.S))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
    )
}
