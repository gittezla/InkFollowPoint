package org.inkfollowpoint.companion

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

/**
 * Reads the playback state of the Storyteller app through its Media3 session. Storyteller's playback
 * service is exported and accepts any controller, so no notification access is needed.
 */
class StorytellerWatcher(private val context: Context, private val onChange: (seeked: Boolean) -> Unit) {

    data class Snapshot(
        val connected: Boolean,
        val title: String?,
        val mediaId: String?,
        val positionMs: Long,
        val durationMs: Long,
        val playing: Boolean,
        val speed: Float,
        val canPlayPause: Boolean,
        val canSeek: Boolean,
    )

    private val main = Handler(Looper.getMainLooper())
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var stopped = true

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            onChange(false)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) onChange(true)
        }
    }

    fun start() {
        stopped = false
        connect()
    }

    fun stop() {
        stopped = true
        main.removeCallbacksAndMessages(null)
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
    }

    private fun connect() {
        if (stopped) return
        val token = SessionToken(context, ComponentName(STORYTELLER_PACKAGE, STORYTELLER_SERVICE))
        val f = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(disconnected: MediaController) {
                    controller = null
                    onChange(false)
                    retryLater()
                }
            })
            .buildAsync()
        future = f
        f.addListener({
            if (stopped) return@addListener
            controller = try {
                f.get().also { it.addListener(listener) }
            } catch (e: Exception) {
                null
            }
            onChange(false)
            if (controller == null) retryLater()
        }, ContextCompat.getMainExecutor(context))
    }

    private fun retryLater() {
        if (stopped) return
        future?.let { MediaController.releaseFuture(it) }
        future = null
        main.postDelayed({ connect() }, RETRY_MS)
    }

    fun snapshot(): Snapshot {
        val c = controller ?: return Snapshot(false, null, null, 0, 0, false, 1f, false, false)
        return Snapshot(
            connected = true,
            title = c.mediaMetadata.albumTitle?.toString() ?: c.mediaMetadata.title?.toString(),
            mediaId = c.currentMediaItem?.mediaId,
            positionMs = c.currentPosition,
            durationMs = c.duration.coerceAtLeast(0),  // unknown is a large negative number
            playing = c.isPlaying,
            speed = c.playbackParameters.speed,
            canPlayPause = c.isCommandAvailable(Player.COMMAND_PLAY_PAUSE),
            canSeek = c.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM),
        )
    }

    /**
     * Jumps back (negative) or forward in the audiobook, across the border of an audio file where the player
     * allows it. The reader hears of it through the player's own seek event. Call on the main thread.
     */
    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        if (!c.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) return
        val canCross = c.isCommandAvailable(Player.COMMAND_SEEK_TO_MEDIA_ITEM) &&
            c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)
        val previousIndex = if (canCross) c.previousMediaItemIndex else C.INDEX_UNSET
        val nextIndex = if (canCross) c.nextMediaItemIndex else C.INDEX_UNSET
        val timeline = c.currentTimeline
        val previousDuration = if (previousIndex != C.INDEX_UNSET && previousIndex < timeline.windowCount) {
            timeline.getWindow(previousIndex, Timeline.Window()).durationMs  // unknown is a large negative number
        } else {
            0L
        }
        val plan = SeekPlan.plan(c.currentPosition, deltaMs, c.duration, previousDuration, nextIndex != C.INDEX_UNSET)
        when (plan.itemOffset) {
            -1 -> c.seekTo(previousIndex, plan.positionMs)
            1 -> c.seekTo(nextIndex, plan.positionMs)
            else -> c.seekTo(plan.positionMs)
        }
    }

    /** Starts or pauses Storyteller's playback, like a headset button. Call on the main thread. */
    fun togglePlayback() {
        val c = controller ?: return
        if (!c.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)) return
        if (c.isPlaying) c.pause() else c.play()
    }

    /** Pauses Storyteller's playback; nothing happens when it is not playing. Call on the main thread. */
    fun pause() {
        val c = controller ?: return
        if (c.isCommandAvailable(Player.COMMAND_PLAY_PAUSE) && c.isPlaying) c.pause()
    }

    companion object {
        const val STORYTELLER_PACKAGE = "dev.smoores.Storyteller"
        const val STORYTELLER_SERVICE = "expo.modules.readium.PlaybackService"
        private const val RETRY_MS = 10_000L
    }
}
