package org.inkfollowpoint.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock

/**
 * Foreground service: watches Storyteller and sends the playback state to the reader on every change
 * and every few seconds while playing. Runs only while the user has switched following on.
 */
class FollowService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private lateinit var watcher: StorytellerWatcher
    private lateinit var broadcaster: BleBroadcaster
    private var seq = 0
    private var lastSentAt = 0L
    private var lastSent: Protocol.State? = null
    private var seekPending = false
    private var resendPending = false
    private var sentCount = 0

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
            if (seeked) seekPending = true
            main.post { send(force = true) }
        }
        broadcaster = BleBroadcaster(
            this,
            onChange = { main.post { publishStatus() } },
            onSubscribed = { main.post { send(force = true) } },
        )
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        if (!broadcaster.start()) status = status.copy(bluetoothProblem = true)
        watcher.start()
        main.postDelayed(ticker, TICK_MS)
        publishStatus()
    }

    // Not sticky: Android may refuse to restart a foreground service from the background.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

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
        if (snap.connected && snap.title != null && snap.mediaId != null) {
            val state = Protocol.State(
                playing = snap.playing,
                seeked = seekPending,
                bookId = Protocol.bookId(snap.title),
                trackKey = Protocol.trackKey(snap.mediaId),
                positionMs = snap.positionMs,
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
        )
        publishStatus()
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

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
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
    )

    companion object {
        private const val CHANNEL = "follow"
        private const val NOTIFICATION_ID = 1
        private const val TICK_MS = 1000L
        private const val SEND_EVERY_MS = 5000L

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
