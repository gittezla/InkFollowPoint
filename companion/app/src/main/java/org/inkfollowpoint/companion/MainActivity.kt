package org.inkfollowpoint.companion

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs

/** One screen: the switch, what the audiobook is doing, whether a reader listens, and the steps to get there. */
class MainActivity : Activity() {

    private lateinit var chip: TextView
    private lateinit var toggle: Button
    private lateinit var playerDot: TextView
    private lateinit var playerState: TextView
    private lateinit var progress: ProgressBar
    private lateinit var playerRows: View
    private lateinit var book: TextView
    private lateinit var track: TextView
    private lateinit var position: TextView
    private lateinit var speed: TextView
    private lateinit var playPause: Button
    private lateinit var seekBack: Button
    private lateinit var seekForward: Button
    private lateinit var sleepTimer: Button
    private lateinit var openStoryteller: Button
    private lateinit var readerDot: TextView
    private lateinit var readerState: TextView
    private lateinit var readerRows: View
    private lateinit var lastMessage: TextView
    private lateinit var sent: TextView
    private lateinit var bookId: TextView
    private lateinit var steps: List<TextView>

    private val refresh: () -> Unit = { runOnUiThread { render() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        chip = findViewById(R.id.chip)
        toggle = findViewById(R.id.toggle)
        playerDot = findViewById(R.id.player_dot)
        playerState = findViewById(R.id.player_state)
        progress = findViewById(R.id.progress)
        playerRows = findViewById(R.id.player_rows)
        book = findViewById(R.id.book)
        track = findViewById(R.id.track)
        position = findViewById(R.id.position)
        speed = findViewById(R.id.speed)
        playPause = findViewById(R.id.play_pause)
        playPause.setOnClickListener { FollowService.togglePlayback() }
        seekBack = findViewById(R.id.seek_back)
        seekBack.setOnClickListener { FollowService.seekBy(-FollowService.SEEK_STEP_MS) }
        seekForward = findViewById(R.id.seek_forward)
        seekForward.setOnClickListener { FollowService.seekBy(FollowService.SEEK_STEP_MS) }
        sleepTimer = findViewById(R.id.sleep_timer)
        sleepTimer.setOnClickListener { chooseSleepTimer() }
        openStoryteller = findViewById(R.id.open_storyteller)
        openStoryteller.setOnClickListener {
            try {
                storytellerLaunchIntent()?.let { startActivity(it) }
            } catch (e: ActivityNotFoundException) {
                // Removed in the meantime: the button goes with the next onResume.
            }
        }
        readerDot = findViewById(R.id.reader_dot)
        readerState = findViewById(R.id.reader_state)
        readerRows = findViewById(R.id.reader_rows)
        lastMessage = findViewById(R.id.last_message)
        sent = findViewById(R.id.sent)
        bookId = findViewById(R.id.book_id)
        steps = listOf(findViewById(R.id.step1), findViewById(R.id.step2), findViewById(R.id.step3))

        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        findViewById<TextView>(R.id.footer).text = getString(R.string.footer, version)

        setUpMarkChoices()
        setUpTiming()
        setUpSourceLink()

        toggle.setOnClickListener {
            if (FollowService.running) {
                FollowService.stop(this)
            } else if (Permissions.missing(this).isEmpty()) {
                FollowService.start(this)
            } else {
                requestPermissions(Permissions.missing(this), REQUEST_PERMISSIONS)
            }
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        FollowService.addListener(refresh)
        // Only where Storyteller is installed.
        openStoryteller.visibility = if (storytellerLaunchIntent() != null) View.VISIBLE else View.GONE
        render()
    }

    override fun onPause() {
        FollowService.removeListener(refresh)
        super.onPause()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS && Permissions.bluetoothGranted(this)) FollowService.start(this)
        render()
    }

    private fun setUpMarkChoices() {
        val styleIds = mapOf(
            R.id.style_underline to MarkSettings.STYLE_UNDERLINE,
            R.id.style_bar to MarkSettings.STYLE_MARGIN_BAR,
            R.id.style_frame to MarkSettings.STYLE_FRAME,
            R.id.style_gray to MarkSettings.STYLE_GRAY,
            R.id.style_off to MarkSettings.STYLE_OFF,
        )
        val styleGroup = findViewById<RadioGroup>(R.id.mark_style)
        val grayHint = findViewById<TextView>(R.id.gray_hint)
        val current = MarkSettings.style(this)
        styleGroup.check(styleIds.entries.first { it.value == current }.key)
        grayHint.visibility = if (current == MarkSettings.STYLE_GRAY) View.VISIBLE else View.GONE
        styleGroup.setOnCheckedChangeListener { _, id ->
            styleIds[id]?.let { MarkSettings.setStyle(this, it) }
            grayHint.visibility = if (id == R.id.style_gray) View.VISIBLE else View.GONE
            FollowService.markSettingsChanged()
        }

        val lengthGroup = findViewById<RadioGroup>(R.id.mark_length)
        lengthGroup.check(if (MarkSettings.shortMark(this)) R.id.length_short else R.id.length_sentence)
        lengthGroup.setOnCheckedChangeListener { _, id ->
            MarkSettings.setShortMark(this, id == R.id.length_short)
            FollowService.markSettingsChanged()
        }
    }

    private fun setUpTiming() {
        val bar = findViewById<SeekBar>(R.id.timing)
        val value = findViewById<TextView>(R.id.timing_value)
        val saved = MarkSettings.timingMs(this)
        bar.max = Timing.STEPS
        bar.progress = Timing.toSlider(saved)
        value.text = timingText(saved)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            private var dragging = false

            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                value.text = timingText(Timing.fromSlider(progress))
                // While a finger drags, the reader is told once, at the end.
                if (fromUser && !dragging) apply(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                dragging = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                dragging = false
                apply(seekBar.progress)
            }

            private fun apply(progress: Int) {
                MarkSettings.setTimingMs(this@MainActivity, Timing.fromSlider(progress))
                FollowService.timingChanged()
            }
        })
    }

    private fun timingText(laterMs: Int): String {
        val seconds = String.format(Locale.ROOT, "%.1f", abs(laterMs) / 1000f)
        return when {
            laterMs < 0 -> getString(R.string.timing_earlier, seconds)
            laterMs > 0 -> getString(R.string.timing_later, seconds)
            else -> getString(R.string.timing_none)
        }
    }

    private fun chooseSleepTimer() {
        val minutes = intArrayOf(15, 30, 45, 60)
        val labels = arrayOf(getString(R.string.sleep_choice_off)) +
            minutes.map { getString(R.string.sleep_choice_minutes, it) } +
            getString(R.string.sleep_choice_file_end)
        AlertDialog.Builder(this)
            .setTitle(R.string.sleep_title)
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> FollowService.setSleepMinutes(0)
                    labels.lastIndex -> FollowService.setSleepAtFileEnd()
                    else -> FollowService.setSleepMinutes(minutes[which - 1])
                }
            }
            .show()
    }

    private fun setUpSourceLink() {
        val url = getString(R.string.project_url)
        if (url.isEmpty()) return  // built without the address: no link
        val link = findViewById<TextView>(R.id.source_link)
        link.visibility = View.VISIBLE
        link.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                // No browser: nothing to open it with.
            }
        }
    }

    private fun storytellerLaunchIntent(): Intent? =
        packageManager.getLaunchIntentForPackage(StorytellerWatcher.STORYTELLER_PACKAGE)

    private fun render() {
        val running = FollowService.running
        val s = FollowService.status
        val hasBook = running && s.storyteller && s.title != null

        toggle.setText(if (running) R.string.stop else R.string.start)
        chip.setText(if (running) R.string.chip_on else R.string.chip_off)
        chip.backgroundTintList = ColorStateList.valueOf(getColor(if (running) R.color.ok else R.color.muted))

        // Audiobook
        playerState.setText(
            when {
                !running -> R.string.player_off
                !s.storyteller -> R.string.player_missing
                !hasBook -> R.string.player_idle
                s.playing -> R.string.player_playing
                else -> R.string.player_paused
            },
        )
        playerDot.setTextColor(
            getColor(
                when {
                    hasBook && s.playing -> R.color.ok
                    hasBook -> R.color.warn
                    else -> R.color.muted
                },
            ),
        )
        playerRows.visibility = if (hasBook) View.VISIBLE else View.GONE
        progress.visibility = if (hasBook && s.durationMs > 0) View.VISIBLE else View.GONE
        if (hasBook) {
            book.text = s.title
            track.text = s.track ?: ""
            position.text = if (s.durationMs > 0) {
                getString(R.string.position_of, formatTime(s.positionMs), formatTime(s.durationMs))
            } else {
                formatTime(s.positionMs)
            }
            speed.text = getString(R.string.speed_value, formatSpeed(s.speed))
            playPause.setText(if (s.playing) R.string.pause else R.string.play)
            playPause.isEnabled = s.canPlayPause
            seekBack.isEnabled = s.canSeek
            seekForward.isEnabled = s.canSeek
            sleepTimer.isEnabled = s.canPlayPause
            sleepTimer.text = when {
                s.sleepAtFileEnd -> getString(R.string.sleep_file_end)
                s.sleepRemainingMs >= 0 ->
                    getString(R.string.sleep_minutes_left, SleepTimer.minutesLeft(s.sleepRemainingMs))
                else -> getString(R.string.sleep_off)
            }
            if (s.durationMs > 0) {
                progress.progress = (s.positionMs.coerceIn(0, s.durationMs) * 1000 / s.durationMs).toInt()
            }
        }

        // Reader
        val connected = running && s.readers > 0
        readerState.text = when {
            !running -> getString(R.string.reader_off)
            s.bluetoothProblem -> getString(R.string.bluetooth_problem)
            connected -> resources.getQuantityString(R.plurals.readers, s.readers, s.readers)
            s.advertising -> getString(R.string.reader_waiting)
            else -> getString(R.string.bluetooth_starting)
        }
        readerDot.setTextColor(
            getColor(
                when {
                    connected -> R.color.ok
                    running && s.advertising && !s.bluetoothProblem -> R.color.warn
                    else -> R.color.muted
                },
            ),
        )
        readerRows.visibility = if (running) View.VISIBLE else View.GONE
        if (running) {
            lastMessage.text = when {
                s.lastSentAt == 0L -> getString(R.string.last_message_none)
                else -> {
                    val seconds = (SystemClock.elapsedRealtime() - s.lastSentAt) / 1000
                    if (seconds < 2) getString(R.string.last_message_now) else getString(R.string.last_message_ago, seconds)
                }
            }
            sent.text = String.format(Locale.ROOT, "%d", s.sentCount)
            bookId.text = s.bookId?.let { String.format(Locale.ROOT, "%08X", it) } ?: getString(R.string.book_id_none)
        }

        // Steps
        val done = listOf(running, hasBook && s.playing, connected)
        val labels = listOf(R.string.step1, R.string.step2, R.string.step3)
        steps.forEachIndexed { i, view ->
            view.text = getString(if (done[i]) R.string.step_done else R.string.step_open, getString(labels[i]))
            view.setTextColor(getColor(if (done[i]) R.color.ok else R.color.muted))
        }
    }

    private fun formatTime(ms: Long): String {
        val total = ms / 1000
        return String.format(Locale.ROOT, "%d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60)
    }

    private fun formatSpeed(speed: Float): String {
        // The app is English only, so numbers do not follow the phone's language either.
        val text = String.format(Locale.ROOT, "%.2f", speed)
        return text.trimEnd('0').trimEnd('.')
    }

    companion object {
        private const val REQUEST_PERMISSIONS = 1
    }
}
