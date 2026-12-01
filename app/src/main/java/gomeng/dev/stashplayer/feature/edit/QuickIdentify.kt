package gomeng.dev.stashplayer.feature.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.network.EditableKind
import gomeng.dev.stashplayer.core.network.ImagePerformerLink
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashItemEditing
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.launch

/** What to identify from a feed post or a viewer: the item itself, and for a gallery post the photo on screen. */
data class IdentifyTarget(val kind: EditableKind, val id: String, val currentImageId: String? = null)

/**
 * Identify from outside the editor: in the feed, the player and the image viewer. Adding a match saves it to Stash
 * at once and can be undone from the same card. A gallery can be looked at photo by photo (quick) or as a whole.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickIdentifySheet(
    target: IdentifyTarget,
    profile: StashServerProfile,
    onChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val editing = remember(profile) { StashItemEditing(StashGraphQlClient(profile)) }
    // A gallery post starts with the photo on screen: seconds instead of minutes.
    var wholeGallery by remember { mutableStateOf(target.kind == EditableKind.Gallery && target.currentImageId == null) }
    val kind = if (target.kind == EditableKind.Gallery && !wholeGallery) EditableKind.Image else target.kind
    val id = if (kind == EditableKind.Image && target.kind == EditableKind.Gallery) target.currentImageId.orEmpty() else target.id
    var onItem by remember(kind, id) { mutableStateOf(emptySet<String>()) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(kind, id) {
        onItem = runCatching { editing.performers(kind, id).map { it.id }.toSet() }.getOrDefault(emptySet())
    }

    fun change(action: suspend () -> Unit) {
        saveError = null
        scope.launch {
            runCatching { action() }
                .onSuccess { onChanged() }
                .onFailure {
                    StashDebugLogBuffer.record("Identify", "Saving a match on $kind $id failed", it)
                    saveError = it.message
                }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).heightIn(max = 680.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (target.kind == EditableKind.Gallery && target.currentImageId != null) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !wholeGallery,
                        onClick = { wholeGallery = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text(stringResource(R.string.identify_this_photo)) }
                    SegmentedButton(
                        selected = wholeGallery,
                        onClick = { wholeGallery = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text(stringResource(R.string.identify_whole_gallery)) }
                }
            }
            IdentifyResults(
                title = stringResource(
                    when (kind) {
                        EditableKind.Scene -> R.string.identify_title_scene
                        EditableKind.Image -> R.string.identify_title_image
                        EditableKind.Gallery -> R.string.identify_title_gallery
                    },
                ),
                kind = kind,
                id = id,
                profile = profile,
                onItem = onItem,
                onAdd = { found -> change { addToItem(editing, kind, id, found) } },
                onUndo = { found -> change { removeFromItem(editing, kind, id, found) } },
                onCancel = onDismiss,
            )
            saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** Saves [found] on the item right away; a gallery match can go on the images it was found in too. */
internal suspend fun addToItem(editing: StashItemEditing, kind: EditableKind, id: String, found: IdentifiedPerformer) {
    val item = editing.load(kind, id)
    val already = item.performers.any { it.id != null && it.id == found.ref.id }
    editing.save(
        item.copy(
            performers = if (already) item.performers else item.performers + found.ref,
            imagePerformerLinks = if (found.imageIds.isEmpty()) emptyList() else listOf(ImagePerformerLink(found.ref, found.imageIds)),
        ),
    )
}

/** Takes an added match off the item again (the performer stays in the library). */
internal suspend fun removeFromItem(editing: StashItemEditing, kind: EditableKind, id: String, found: IdentifiedPerformer) {
    val item = editing.load(kind, id)
    editing.save(
        item.copy(
            performers = item.performers.filterNot { performer ->
                (found.ref.id != null && performer.id == found.ref.id) || performer.name.equals(found.ref.name, ignoreCase = true)
            },
        ),
    )
}
