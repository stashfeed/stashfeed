package gomeng.dev.stashplayer.feature.performers

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.PerformerDetailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashListGroup
import gomeng.dev.stashplayer.core.ui.designsystem.StashListRow
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpace
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChip
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChipModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.time.LocalDate
import java.time.Period

/** The Info tab: everything Stash knows about the performer, in quiet groups. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PerformerInfo(detail: PerformerDetailModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val facts = performerFacts(detail)
    Column(modifier.fillMaxWidth().padding(vertical = StashSpace.M), verticalArrangement = Arrangement.spacedBy(StashSpace.XL)) {
        if (facts.isEmpty() && detail.aliases.isEmpty() && detail.details.isNullOrBlank() && detail.tags.isEmpty() && detail.urls.isEmpty()) {
            Text(
                stashString(R.string.performer_info_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        if (facts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(StashSpace.S)) {
                facts.forEach { (label, value) ->
                    Row {
                        Text(
                            stashString(label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(112.dp),
                        )
                        Text(value, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (detail.aliases.isNotEmpty()) {
            InfoBlock(stashString(R.string.performer_info_aliases)) {
                Text(detail.aliases.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
            }
        }
        detail.details?.takeIf(String::isNotBlank)?.let { text ->
            InfoBlock(stashString(R.string.performer_info_about)) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (detail.tags.isNotEmpty()) {
            InfoBlock(stashString(R.string.performer_info_tags)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                    verticalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                ) {
                    detail.tags.forEach { tag -> StashTagChip(tag = StashTagChipModel(label = tag.label)) }
                }
            }
        }
        if (detail.urls.isNotEmpty()) {
            StashListGroup(title = stashString(R.string.performer_info_links)) {
                detail.urls.forEachIndexed { index, url ->
                    StashListRow(
                        title = url.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/'),
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        showChevron = false,
                        showDivider = index != detail.urls.lastIndex,
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBlock(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(StashSpace.XS)) {
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        content()
    }
}

/** Label and value of every fact Stash has, birthdate with the age. */
internal fun performerFacts(detail: PerformerDetailModel, today: LocalDate = LocalDate.now()): List<Pair<Int, String>> = buildList {
    detail.birthdate?.takeIf(String::isNotBlank)?.let { date ->
        val age = runCatching { Period.between(LocalDate.parse(date), today).years }.getOrNull()?.takeIf { it in 0..120 }
        add(R.string.performer_info_born to (if (age != null) "$date · $age" else date))
    }
    detail.country?.takeIf(String::isNotBlank)?.let { add(R.string.performer_info_country to it) }
    detail.ethnicity?.takeIf(String::isNotBlank)?.let { add(R.string.performer_info_ethnicity to it) }
    detail.heightCm?.takeIf { it > 0 }?.let { add(R.string.performer_info_height to "$it cm") }
    detail.hairColor?.takeIf(String::isNotBlank)?.let { add(R.string.performer_info_hair to it) }
    detail.eyeColor?.takeIf(String::isNotBlank)?.let { add(R.string.performer_info_eyes to it) }
}
