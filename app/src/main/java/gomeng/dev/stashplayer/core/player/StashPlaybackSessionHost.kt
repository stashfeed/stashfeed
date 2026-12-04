package gomeng.dev.stashplayer.core.player

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession

/**
 * One media session for the whole app. Changing to another video only swaps the player inside it, so the media
 * notification, lock-screen controls and background playback carry on instead of being torn down per video.
 * Next/previous in the notification, on the lock screen and on headset buttons go to the player's queue.
 */
@OptIn(UnstableApi::class)
object StashPlaybackSessionHost {
    private const val RELEASE_DELAY_MS = 1_500L
    private val main = Handler(Looper.getMainLooper())
    private var session: MediaSession? = null
    private var attached: Player? = null
    private var pendingRelease: Runnable? = null

    /** Puts [player] into the app's session (created on first use). */
    fun attach(context: Context, player: Player) {
        pendingRelease?.let(main::removeCallbacks)
        pendingRelease = null
        attached = player
        val wrapped = QueueAwarePlayer(player)
        val current = session
        if (current == null) {
            val created = MediaSession.Builder(context.applicationContext, wrapped).setId("stashfeed-playback").build()
            session = created
            StashPlaybackSessionRegistry.register(created)
        } else {
            current.player = wrapped
        }
    }

    /**
     * The video's player is going away. The session waits briefly: when the next video attaches right after
     * (changing scenes), nothing is torn down; when nothing follows (player closed), it is released.
     */
    fun detach(context: Context, player: Player) {
        if (attached !== player) return
        attached = null
        val appContext = context.applicationContext
        val release = Runnable {
            pendingRelease = null
            if (attached != null) return@Runnable
            session?.let {
                StashPlaybackSessionRegistry.unregister(it)
                it.release()
            }
            session = null
            appContext.stopService(Intent(appContext, StashPlaybackSessionService::class.java))
        }
        pendingRelease = release
        main.postDelayed(release, RELEASE_DELAY_MS)
    }

    /** Offers next/previous to the system and routes them to the player's queue actions. */
    private class QueueAwarePlayer(player: Player) : ForwardingPlayer(player) {
        private val extra = Player.Commands.Builder()
            .addAll(
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            )
            .build()

        override fun getAvailableCommands(): Player.Commands =
            super.getAvailableCommands().buildUpon().addAll(extra).build()

        override fun isCommandAvailable(command: Int): Boolean = extra.contains(command) || super.isCommandAvailable(command)

        private fun next() = StashPictureInPictureController.currentActionHandler()?.onNext()
        private fun previous() = StashPictureInPictureController.currentActionHandler()?.onPrevious()

        override fun seekToNext() { next() }
        override fun seekToNextMediaItem() { next() }
        override fun seekToPrevious() { previous() }
        override fun seekToPreviousMediaItem() { previous() }
        override fun hasNextMediaItem(): Boolean = true
        override fun hasPreviousMediaItem(): Boolean = true
    }
}
