package gomeng.dev.stashplayer.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import gomeng.dev.stashplayer.core.player.StashPictureInPictureActionHandler
import gomeng.dev.stashplayer.core.player.StashPictureInPictureController
import gomeng.dev.stashplayer.core.player.StashPictureInPictureRequest
import gomeng.dev.stashplayer.core.player.StashPlaybackSessionHost
import gomeng.dev.stashplayer.core.player.StashPlaybackSessionService
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.shouldPausePlayerForLifecycleStop

/**
 * Everything the player wires into Android outside the screen: the background-playback service, the app's
 * media session (notification, lock screen, headset), the activity lifecycle and picture-in-picture.
 * Kept apart from the player UI so that UI can change without touching playback plumbing.
 */
@Composable
internal fun PlayerSystemEffects(
    controller: StashPlayerController,
    sceneId: String,
    backgroundPlaybackEnabled: Boolean,
    pictureInPictureRequest: StashPictureInPictureRequest,
    transportKey: Any?,
    onSaveResume: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestSaveResume by rememberUpdatedState(onSaveResume)
    val latestPrevious by rememberUpdatedState(onPrevious)
    val latestNext by rememberUpdatedState(onNext)

    // Background playback runs in a foreground service so Android keeps it alive.
    LaunchedEffect(backgroundPlaybackEnabled) {
        if (backgroundPlaybackEnabled) {
            ContextCompat.startForegroundService(context, Intent(context, StashPlaybackSessionService::class.java))
        }
    }

    // One app-wide media session; switching videos only swaps the player (see StashPlaybackSessionHost).
    DisposableEffect(controller) {
        StashPlaybackSessionHost.attach(context, controller.player)
        onDispose { StashPlaybackSessionHost.detach(context, controller.player) }
    }

    // Leaving the app saves the resume point; without background playback (and outside PiP) it pauses.
    DisposableEffect(lifecycleOwner, controller, sceneId, backgroundPlaybackEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) latestSaveResume()
            if (
                event == Lifecycle.Event.ON_STOP &&
                shouldPausePlayerForLifecycleStop(backgroundPlaybackEnabled) &&
                activity?.isInPictureInPictureMode != true
            ) {
                controller.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(pictureInPictureRequest, activity) {
        StashPictureInPictureController.register(pictureInPictureRequest, activity)
        onDispose { StashPictureInPictureController.unregister(pictureInPictureRequest) }
    }

    // Play/pause and next/previous from PiP buttons, the notification and headsets.
    DisposableEffect(controller, transportKey) {
        val handler = object : StashPictureInPictureActionHandler {
            override fun onPlayPause() = controller.playPause()
            override fun onPrevious() = latestPrevious()
            override fun onNext() = latestNext()
        }
        StashPictureInPictureController.registerActionHandler(handler)
        onDispose { StashPictureInPictureController.unregisterActionHandler(handler) }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
