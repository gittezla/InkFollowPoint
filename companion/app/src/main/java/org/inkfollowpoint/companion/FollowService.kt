package org.inkfollowpoint.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock

/**
 * Foreground service: watches Storyteller and sends the playback state to the reader on every change
 * and every few seconds while playing. Runs only while the user has switched following on. Its notification
 * carries the buttons for use without the app, and it keeps the sleep timer.
 */
class FollowService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private lateinit var watcher: StorytellerWatcher
    private lateinit var broadcaster: BleBroadcaster
    private val sleep = SleepTimer()
    private var seq = 0
    private var lastSentAt = 0L
    private var lastSent: Protocol.State? = null
    private var seekPending = false
    private var listenerJumped = false
    private var resendPending = false
    private var sentCount = 0
    private var shown: Shown? = null

    /** What the notification shows; it is posted again only when this changes. */
    private data class Shown(val hasBook: Boolean, val playing: Boolean, val text: String)

    private val ticker = object : Runnable {
        override fun run() {
            send(force = false)
            main.postDelayed(this, TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        instance = this
        watcher = StorytellerWatcher(this) { seeked ->
            if (seeked) {
                seekPending = true
                listenerJumped = true
            }
            main.post { send(force = true) }
        }
        broadcaster = BleBroadcaster(
            this,
            onChange = { main.post { publishStatus() } },
            onSubscribed = { main.post { send(force = true) } },
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
        val first = Shown(hasBook = false, playing = false, text = getString(R.string.notification_text))
        shown = first
        startForeground(NOTIFICATION_ID, notification(first), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        if (!broadcaster.start()) status = status.copy(bluetoothProblem = true)
        watcher.start()
        main.postDelayed(ticker, TICK_MS)
        publishStatus()
    }

    // Not sticky: Android may refuse to restart a foreground service from the background.
    // The actions come from the buttons of this service's own notification.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> watcher.togglePlayback()
            ACTION_BACK -> watcher.seekBy(-SEEK_STEP_MS)
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        watcher.stop()
        broadcaster.stop()
        instance = null
        running = false
        status = Status()
        notifyListeners()
        super.onDestroy()
    }

    private fun send(force: Boolean) {
        val snap = watcher.snapshot()
        val now = SystemClock.elapsedRealtime()
        if (listenerJumped) {
            listenerJumped = false
            sleep.listenerJumped(snap.mediaId)
        }
        // The pause comes back through the player's own events and is sent to the reader like any other.
        if (sleep.due(now, snap.mediaId) && snap.playing) watcher.pause()
        if (snap.connected && snap.title != null && snap.mediaId != null) {
            val state = Protocol.State(
                playing = snap.playing,
                seeked = seekPending,
                bookId = Protocol.bookId(snap.title),
                trackKey = Protocol.trackKey(snap.mediaId),
                // The listener's timing choice: the reader marks what belongs to the position it is told.
                positionMs = Timing.shifted(snap.positionMs, MarkSettings.timingMs(this)),
                speed = snap.speed,
                seq = seq,
                markStyle = MarkSettings.style(this),
                shortMark = MarkSettings.shortMark(this),
            )
            val previous = lastSent
            val changed = previous == null || previous.playing != state.playing || previous.bookId != state.bookId ||
                previous.trackKey != state.trackKey || previous.speed != state.speed || state.seeked ||
                previous.markStyle != state.markStyle || previous.shortMark != state.shortMark
            if (force || changed || resendPending || (state.playing && now - lastSentAt >= SEND_EVERY_MS)) {
                transmit(state, now)
            }
        } else {
            // Storyteller is gone or holds no book: whatever played last is not playing any more. Without this
            // the reader would go on turning pages by its own clock.
            val previous = lastSent
            if (previous != null && (previous.playing || resendPending)) {
                transmit(previous.copy(playing = false, seeked = false), now)
            }
        }
        status = status.copy(
            storyteller = snap.connected,
            title = snap.title,
            track = snap.mediaId?.let { Protocol.percentDecode(it.substringBefore('#').substringBefore('?')) }
                ?.substringAfterLast('/'),
            positionMs = snap.positionMs,
            durationMs = snap.durationMs,
            playing = snap.playing,
            speed = snap.speed,
            canPlayPause = snap.canPlayPause,
            canSeek = snap.canSeek,
            bookId = snap.title?.let { Protocol.bookId(it) },
            lastSentAt = lastSentAt,
            sentCount = sentCount,
            sleepRemainingMs = sleep.remainingMs(now),
            sleepAtFileEnd = sleep.atFileEnd,
        )
        publishStatus()
        showNotification(snap, now)
    }

    private fun transmit(state: Protocol.State, now: Long) {
        seq = (seq + 1) and 0xFFFF
        // Not taken by Android (one notification at a time): the next tick sends the state again.
        resendPending = !broadcaster.update(Protocol.encode(state.copy(seq = seq)))
        lastSent = state
        lastSentAt = now
        sentCount += 1
        if (!resendPending) seekPending = false
    }

    private fun publishStatus() {
        status = status.copy(advertising = broadcaster.advertising, readers = broadcaster.readerCount)
        notifyListeners()
    }

    private fun showNotification(snap: StorytellerWatcher.Snapshot, now: Long) {
        val remaining = sleep.remainingMs(now)
        val next = Shown(
            hasBook = snap.connected && snap.title != null && snap.mediaId != null && snap.canPlayPause,
            playing = snap.playing,
            text = when {
                sleep.atFileEnd -> getString(R.string.notification_sleep_file)
                remaining >= 0 -> getString(R.string.notification_sleep_minutes, SleepTimer.minutesLeft(remaining))
                else -> getString(R.string.notification_text)
            },
        )
        if (next == shown) return
        shown = next
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(next))
    }

    // Android shows at most three buttons: back, play or pause, and the one that ends following. Forward is in
    // the app and in Storyteller's own notification.
    private fun notification(state: Shown): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(state.text)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
        if (state.hasBook) {
            builder.addAction(action(R.string.seek_back, ACTION_BACK, 1))
            builder.addAction(action(if (state.playing) R.string.pause else R.string.play, ACTION_PLAY_PAUSE, 2))
        }
        builder.addAction(action(R.string.action_stop, ACTION_STOP, 3))
        return builder.build()
    }

    private fun action(label: Int, action: String, requestCode: Int): Notification.Action {
        val intent = PendingIntent.getService(
            this, requestCode, Intent(this, FollowService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(null as Icon?, getString(label), intent).build()
    }

    data class Status(
        val storyteller: Boolean = false,
        val title: String? = null,
        val track: String? = null,
        val positionMs: Long = 0,
        val durationMs: Long = 0,
        val playing: Boolean = false,
        val speed: Float = 1f,
        val canPlayPause: Boolean = false,
        val canSeek: Boolean = false,
        val bookId: Long? = null,
        /** SystemClock.elapsedRealtime() of the last message, 0 before the first. */
        val lastSentAt: Long = 0,
        val sentCount: Int = 0,
        val advertising: Boolean = false,
        val readers: Int = 0,
        val bluetoothProblem: Boolean = false,
        /** Until the sleep timer pauses the audiobook; -1 when it does not go by time. */
        val sleepRemainingMs: Long = -1,
        /** The sleep timer waits for the end of the audio file that is playing. */
        val sleepAtFileEnd: Boolean = false,
    )

    companion object {
        private const val CHANNEL = "follow"
        private const val NOTIFICATION_ID = 1
        private const val TICK_MS = 1000L
        private const val SEND_EVERY_MS = 5000L
        const val SEEK_STEP_MS = 15_000L
        private const val ACTION_PLAY_PAUSE = "org.inkfollowpoint.companion.PLAY_PAUSE"
        private const val ACTION_BACK = "org.inkfollowpoint.companion.BACK"
        private const val ACTION_STOP = "org.inkfollowpoint.companion.STOP"

        @Volatile var running = false
            private set
        @Volatile private var instance: FollowService? = null

        /** Play or pause the audiobook in Storyteller; the change comes back through the player's own events. */
        fun togglePlayback() {
            instance?.let { service -> service.main.post { service.watcher.togglePlayback() } }
        }

        /** Jump back (negative) or forward in the audiobook. */
        fun seekBy(deltaMs: Long) {
            instance?.let { service -> service.main.post { service.watcher.seekBy(deltaMs) } }
        }

        /** The listener changed how the reader marks the text: tell the reader now, not at the next heartbeat. */
        fun markSettingsChanged() {
            instance?.let { service -> service.main.post { service.send(force = false) } }
        }

        /** The listener moved the mark earlier or later: the position sent changes, so send it now. */
        fun timingChanged() {
            instance?.let { service -> service.main.post { service.send(force = true) } }
        }

        /** Pause the audiobook in this many minutes; 0 switches the sleep timer off. */
        fun setSleepMinutes(minutes: Int) {
            instance?.let { service ->
                service.main.post {
                    service.sleep.stopAfter(SystemClock.elapsedRealtime(), minutes)
                    service.send(force = false)
                }
            }
        }

        /** Pause the audiobook when the audio file that is playing ends. */
        fun setSleepAtFileEnd() {
            instance?.let { service ->
                service.main.post {
                    service.sleep.stopAtFileEnd(service.watcher.snapshot().mediaId)
                    service.send(force = false)
                }
            }
        }

        @Volatile var status = Status()
            private set
        private val listeners = mutableSetOf<() -> Unit>()

        fun addListener(l: () -> Unit) = synchronized(listeners) { listeners.add(l) }
        fun removeListener(l: () -> Unit) = synchronized(listeners) { listeners.remove(l) }
        private fun notifyListeners() = synchronized(listeners) { listeners.toList() }.forEach { it() }

        fun start(context: Context) = context.startForegroundService(Intent(context, FollowService::class.java))
        fun stop(context: Context) = context.stopService(Intent(context, FollowService::class.java))
    }
}
