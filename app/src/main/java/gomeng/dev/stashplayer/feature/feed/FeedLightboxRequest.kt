package gomeng.dev.stashplayer.feature.feed

import androidx.compose.runtime.Stable
import gomeng.dev.stashplayer.core.model.GalleryImageModel

/**
 * What the full-screen viewer shows. [images] is read on every frame, so a list that grows while the viewer is
 * open (more pages loaded through [onNeedMore]) appears without reopening it.
 */
@Stable
class FeedLightboxRequest(
    val title: String,
    val startIndex: Int,
    val totalCount: Int,
    val images: () -> List<GalleryImageModel>,
    val onNeedMore: () -> Unit,
    /** Called with the photo shown when the viewer closes, so the carousel behind it can show the same one. */
    val onClosed: (Int) -> Unit = {},
    /** Swipe up and down between the photos (a stream of photos rather than one post's carousel). */
    val vertical: Boolean = false,
)
