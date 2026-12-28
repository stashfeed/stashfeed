package gomeng.dev.stashplayer.feature.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.AgentSiteCheck
import gomeng.dev.stashplayer.core.network.EditableRef

/** What a checked Erome or RedGIFs link holds, and which performer its files will belong to. */
@Composable
internal fun SiteDownloadSection(
    site: AgentSiteCheck,
    isProfile: Boolean,
    performer: EditableRef?,
    onChoosePerformer: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isProfile) {
            Text(site.user.orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    pluralStringResource(R.plurals.downloads_site_posts, site.posts, site.posts),
                    site.videos?.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.downloads_site_videos, it, it) },
                    site.images?.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.downloads_image_count, it, it) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (site.newPosts == 0) stringResource(R.string.downloads_site_all_known)
                else pluralStringResource(R.plurals.downloads_site_new, site.newPosts, site.newPosts),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        DownloadPerformerRow(performer, required = isProfile, onChoosePerformer)
    }
}

/** The performer a download will belong to, with a button to choose one. */
@Composable
internal fun DownloadPerformerRow(performer: EditableRef?, required: Boolean, onChoosePerformer: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            when {
                performer?.id != null -> stringResource(R.string.downloads_site_performer, performer.name)
                performer != null -> stringResource(R.string.downloads_site_performer_new, performer.name)
                required -> stringResource(R.string.downloads_site_performer_needed)
                else -> stringResource(R.string.downloads_site_performer_none)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onChoosePerformer) {
            Text(stringResource(if (performer == null) R.string.downloads_site_choose else R.string.downloads_site_change))
        }
    }
}
