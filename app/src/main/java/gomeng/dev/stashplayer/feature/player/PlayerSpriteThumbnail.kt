package gomeng.dev.stashplayer.feature.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import coil3.request.allowHardware
import gomeng.dev.stashplayer.core.ui.components.stashHeaders
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadius
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Size
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSpriteFrame
import gomeng.dev.stashplayer.core.network.fitsSpriteSheet
import gomeng.dev.stashplayer.core.network.spritePreviewCacheKey
import gomeng.dev.stashplayer.core.network.spritePreviewHeadersFor
import kotlin.math.roundToInt

@Composable
internal fun PlayerSpriteThumbnail(
    frame: StashSpriteFrame,
    serverProfile: StashServerProfile?,
    imageLoader: ImageLoader,
) {
    val context = LocalContext.current
    // Key the request to the sheet, not the tile: scrubbing reuses Coil's decoded bitmap.
    val request = remember(context, frame.url, serverProfile) {
        val headers = serverProfile?.spritePreviewHeadersFor(frame).orEmpty()
        val cacheKey = spritePreviewCacheKey(frame.url, headers)
        ImageRequest.Builder(context)
            .data(frame.url)
            .size(Size.ORIGINAL)
            .allowHardware(false)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .stashHeaders(headers)
            .build()
    }
    val painter = rememberAsyncImagePainter(request, imageLoader)
    val painterState by painter.state.collectAsState()
    val bitmap = ((painterState as? AsyncImagePainter.State.Success)?.result?.image as? coil3.BitmapImage)?.bitmap
    if (bitmap != null && frame.fitsSpriteSheet(bitmap.width, bitmap.height)) {
        val image = remember(bitmap) { bitmap.asImageBitmap() }
        // 16:9 frame with the app's small radius and a thin light edge, so it reads on dark and bright video.
        Canvas(
            Modifier
                .size(width = 160.dp, height = 90.dp)
                .clip(RoundedCornerShape(StashRadius.S))
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(StashRadius.S)),
        ) {
            val scale = minOf(size.width / frame.width, size.height / frame.height)
            val width = (frame.width * scale).roundToInt().coerceAtLeast(1)
            val height = (frame.height * scale).roundToInt().coerceAtLeast(1)
            drawImage(
                image = image,
                srcOffset = IntOffset(frame.x, frame.y),
                srcSize = IntSize(frame.width, frame.height),
                dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), ((size.height - height) / 2).roundToInt()),
                dstSize = IntSize(width, height),
            )
        }
    }
    // Loading, invalid crops and failures leave the existing time/delta card intact.
}
