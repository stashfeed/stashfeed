package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.designsystem.stashClickable

/** What is deleted: photos or videos (only changes the wording). */
enum class StashDeleteKind { Image, Scene }

/**
 * One delete confirmation for photos and videos. "Also delete the file" is on by default (delete completely);
 * turned off, only the Stash entry goes and the file stays on the server.
 */
@Composable
fun StashDeleteDialog(
    kind: StashDeleteKind,
    count: Int,
    onDelete: (deleteFile: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var deleteFile by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (kind) {
                    StashDeleteKind.Image -> pluralStringResource(R.plurals.delete_images_title, count, count)
                    StashDeleteKind.Scene -> pluralStringResource(R.plurals.delete_scenes_title, count, count)
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.delete_cannot_undo), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Row(
                    Modifier.fillMaxWidth().stashClickable(role = Role.Checkbox) { deleteFile = !deleteFile },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = deleteFile, onCheckedChange = null)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.delete_file_too), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(if (deleteFile) R.string.delete_file_too_on else R.string.delete_file_too_off),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDelete(deleteFile) }) {
                Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.review_cancel)) } },
    )
}

/** Deleting a gallery: only the gallery (photos stay) or completely with its photos and files. */
@Composable
fun StashGalleryDeleteDialog(
    title: String,
    onDelete: (withContents: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var withContents by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_gallery_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                listOf(false, true).forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().stashClickable(role = Role.RadioButton) { withContents = option },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.RadioButton(selected = withContents == option, onClick = null)
                        Column(Modifier.weight(1f).padding(start = 8.dp, top = 8.dp, bottom = 8.dp)) {
                            Text(
                                stringResource(if (option) R.string.delete_gallery_with_contents else R.string.delete_gallery_only),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                stringResource(if (option) R.string.delete_gallery_with_contents_hint else R.string.delete_gallery_only_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (option) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDelete(withContents) }) {
                Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.review_cancel)) } },
    )
}
