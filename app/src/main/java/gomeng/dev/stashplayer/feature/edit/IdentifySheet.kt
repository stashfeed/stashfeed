package gomeng.dev.stashplayer.feature.edit

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.network.EditableItem
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.EditableRef
import gomeng.dev.stashplayer.core.network.SenseImageSize
import gomeng.dev.stashplayer.core.network.SenseMatch
import gomeng.dev.stashplayer.core.network.SensePerson
import gomeng.dev.stashplayer.core.network.SenseResult
import gomeng.dev.stashplayer.core.network.StashBoxLink
import gomeng.dev.stashplayer.core.network.StashSenseClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import gomeng.dev.stashplayer.core.ui.designsystem.rememberStashHaptics
import kotlin.math.roundToInt

/** Confidence from which a match counts as strong, and below which it isn't a confident match at all. */
private const val STRONG_MATCH = 0.8f
private const val LIKELY_MATCH = 0.6f

/** A candidate to add: the performer for the form, and for galleries the images it was found in. */
data class IdentifiedPerformer(val ref: EditableRef, val imageIds: List<String>)

/**
 * Finds the performers in a scene, image or gallery with Stash Sense and lets the user add them to the form. Like
 * scraping, nothing is saved here; matches end up in the editor and are saved with it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IdentifySheet(
    item: EditableItem,
    profile: StashServerProfile,
    onAdd: (IdentifiedPerformer) -> Unit,
    onDismiss: () -> Unit,
) {
    // Performers already on the item count as added, so their button shows that instead of adding twice.
    val onItem = item.performers.mapNotNull { it.id }.toSet() + item.performers.mapNotNull { it.stashBox?.stashId }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).heightIn(max = 680.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IdentifyResults(
                title = stringResource(R.string.identify_title),
                kind = item.kind,
                id = item.id,
                profile = profile,
                onItem = onItem,
                onAdd = onAdd,
                onCancel = onDismiss,
            )
        }
    }
}

/**
 * Runs Stash Sense on one scene, image or gallery and shows who it found: a title row with the count, then a card
 * per person. [onAdd] decides what adding means (into a form, or saved at once); with [onUndo], an added match
 * can be taken back.
 */
@Composable
internal fun IdentifyResults(
    title: String,
    kind: EditableKind,
    id: String,
    profile: StashServerProfile,
    onItem: Set<String>,
    onAdd: (IdentifiedPerformer) -> Unit,
    onCancel: () -> Unit,
    onUndo: ((IdentifiedPerformer) -> Unit)? = null,
) {
    val sense = remember(profile) { StashSenseClient(profile) }
    var result by remember(kind, id) { mutableStateOf<SenseResult?>(null) }
    var imageSize by remember(kind, id) { mutableStateOf<SenseImageSize?>(null) }
    var error by remember(kind, id) { mutableStateOf<String?>(null) }
    var added by remember(kind, id) { mutableStateOf(emptyMap<String, IdentifiedPerformer>()) }

    LaunchedEffect(kind, id) {
        runCatching { sense.identify(kind, id) }
            .onSuccess { result = it }
            .onFailure {
                StashDebugLogBuffer.record("Identify", "Stash Sense on $kind $id failed", it)
                error = it.message ?: "Stash Sense could not look at this."
            }
        if (kind == EditableKind.Image) imageSize = sense.imageSize(id)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        val current = result
        when {
            current != null -> Text(summaryLine(kind, current), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            error == null -> TextButton(onClick = onCancel) { Text(stringResource(R.string.identify_cancel)) }
        }
    }
    val current = result
    when {
        error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        current == null -> IdentifyLoading(kind)
        current.people.isEmpty() -> Text(stringResource(R.string.identify_nobody), style = MaterialTheme.typography.bodyMedium)
        else -> {
            if (kind == EditableKind.Image) FaceBoxes(id, profile, imageSize, current.people)
            current.people.forEach { person ->
                PersonCard(
                    kind = kind,
                    person = person,
                    isAdded = { match ->
                        match.stashId in added || match.localPerformerId?.let { it in onItem } == true || match.stashId in onItem || match.alreadyTagged
                    },
                    onAdd = { match, withImages ->
                        val identified = match.toIdentified(person, withImages)
                        added = added + (match.stashId to identified)
                        onAdd(identified)
                    },
                    onUndo = onUndo?.let { undo ->
                        { match: SenseMatch ->
                            added[match.stashId]?.let { identified ->
                                added = added - match.stashId
                                undo(identified)
                            }
                        }
                    },
                    canUndo = { match -> match.stashId in added },
                )
            }
            current.errors.takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString("\n"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The performer for the form: the library's one when Stash has it, otherwise a new one tied to its stash-box entry. */
private fun SenseMatch.toIdentified(person: SensePerson, withImages: Boolean): IdentifiedPerformer {
    val ref = EditableRef(
        id = localPerformerId,
        name = name,
        stashBox = StashBoxLink(endpoint = "https://${endpoint ?: "stashdb.org"}/graphql", stashId = stashId, imageUrl = imageUrl),
    )
    return IdentifiedPerformer(ref = ref, imageIds = if (withImages) person.imageIds else emptyList())
}

@Composable
private fun summaryLine(kind: EditableKind, result: SenseResult): String = when (kind) {
    EditableKind.Scene -> pluralStringResource(R.plurals.identify_people_frames, result.people.size, result.people.size, result.analyzed)
    EditableKind.Image -> pluralStringResource(R.plurals.identify_faces, result.people.size, result.people.size)
    EditableKind.Gallery -> pluralStringResource(R.plurals.identify_people_images, result.people.size, result.people.size, result.analyzed)
}

/** Stash Sense answers only at the end; this says what runs and how long it may take, so the wait isn't a mystery. */
@Composable
private fun IdentifyLoading(kind: EditableKind) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            stringResource(
                when (kind) {
                    EditableKind.Scene -> R.string.identify_loading_scene
                    EditableKind.Image -> R.string.identify_loading_image
                    EditableKind.Gallery -> R.string.identify_loading_gallery
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        repeat(2) { index ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(StashRadius.M))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (index == 0) 1f else 0.6f)),
            )
        }
    }
}

/** The image with each face outlined and numbered like its card below; the first face in the accent. */
@Composable
private fun FaceBoxes(imageId: String, profile: StashServerProfile, size: SenseImageSize?, people: List<SensePerson>) {
    size ?: return
    val model = rememberStashThumbnailModel("${profile.baseUrl.trimEnd('/')}/image/$imageId/image", profile)
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(size.width.toFloat() / size.height)
            .clip(RoundedCornerShape(StashRadius.M)),
    ) {
        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize()) {
            val scale = this.size.width / size.width
            people.forEachIndexed { index, person ->
                val box = person.box ?: return@forEachIndexed
                drawRoundRect(
                    color = if (index == 0) accent else ink,
                    topLeft = Offset(box.x * scale, box.y * scale),
                    size = Size(box.width * scale, box.height * scale),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonCard(
    kind: EditableKind,
    person: SensePerson,
    isAdded: (SenseMatch) -> Boolean,
    onAdd: (SenseMatch, withImages: Boolean) -> Unit,
    onUndo: ((SenseMatch) -> Unit)? = null,
    canUndo: (SenseMatch) -> Boolean = { false },
) {
    val context = LocalContext.current
    val haptics = rememberStashHaptics()
    // The best match is shown first; tapping another candidate brings it to the top.
    var chosen by remember(person) { mutableStateOf(person.matches.firstOrNull()) }
    var withImages by remember(person) { mutableStateOf(true) }
    val match = chosen ?: return
    val confident = match.confidence >= LIKELY_MATCH
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StashRadius.M),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage(
                    model = match.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (kind == EditableKind.Image) "${person.label} · ${match.name}" else match.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(
                            when (kind) {
                                EditableKind.Scene -> stringResource(R.string.identify_in_frames, person.appearances, person.of)
                                EditableKind.Gallery -> stringResource(R.string.identify_in_images, person.appearances, person.of)
                                EditableKind.Image -> null
                            },
                            match.country,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(if (match.localPerformerId != null) R.string.identify_in_library else R.string.identify_new),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (match.localPerformerId != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (match.localPerformerId != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            ConfidenceMeter(match.confidence)
            if (kind == EditableKind.Gallery && person.imageIds.isNotEmpty() && !isAdded(match)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = withImages, onCheckedChange = { withImages = it })
                    Text(
                        pluralStringResource(R.plurals.identify_also_images, person.imageIds.size, person.imageIds.size),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    isAdded(match) -> {
                        FilledTonalButton(onClick = {}, enabled = false) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.identify_added), modifier = Modifier.padding(start = 6.dp))
                        }
                        if (onUndo != null && canUndo(match)) {
                            TextButton(onClick = { haptics.tick(); onUndo(match) }) { Text(stringResource(R.string.identify_undo)) }
                        }
                    }
                    // Adding a confident match from the library is the main action; a new or weak one asks more care.
                    confident && match.localPerformerId != null -> Button(onClick = { haptics.tick(); onAdd(match, withImages) }) {
                        Text(stringResource(R.string.identify_add))
                    }
                    else -> OutlinedButton(onClick = { haptics.tick(); onAdd(match, withImages) }) {
                        Text(stringResource(if (match.localPerformerId == null) R.string.identify_add_new else R.string.identify_add))
                    }
                }
                match.pageUrl?.let { url ->
                    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(match.endpoint.orEmpty(), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
            val others = person.matches.filter { it != match }
            if (others.isNotEmpty()) {
                Text(stringResource(R.string.identify_other_candidates), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    others.forEach { other ->
                        AssistChip(
                            onClick = { chosen = other },
                            label = { Text("${other.name} · ${(other.confidence * 100).roundToInt()} %") },
                        )
                    }
                }
            }
        }
    }
}

/** Confidence as a bar, a number and a word, so it doesn't rely on color alone. */
@Composable
private fun ConfidenceMeter(confidence: Float) {
    val percent = (confidence * 100).roundToInt()
    val word = stringResource(
        when {
            confidence >= STRONG_MATCH -> R.string.identify_strong
            confidence >= LIKELY_MATCH -> R.string.identify_likely
            else -> R.string.identify_weak
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$percent %, $word" }) {
        LinearProgressIndicator(
            progress = { confidence },
            modifier = Modifier.fillMaxWidth(),
            color = if (confidence >= LIKELY_MATCH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            drawStopIndicator = {},
        )
        Text("$percent % · $word", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
