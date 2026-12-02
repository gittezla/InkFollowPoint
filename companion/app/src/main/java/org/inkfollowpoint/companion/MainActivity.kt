package org.inkfollowpoint.companion

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var toggle: Button
    private val refresh: () -> Unit = { runOnUiThread { render() } }

    private val permissions = arrayOf(
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.POST_NOTIFICATIONS,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusView = findViewById(R.id.status)
        toggle = findViewById(R.id.toggle)
        toggle.setOnClickListener {
            if (FollowService.running) {
                FollowService.stop(this)
            } else if (missingPermissions().isEmpty()) {
                FollowService.start(this)
            } else {
                requestPermissions(missingPermissions(), REQUEST_PERMISSIONS)
            }
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        FollowService.addListener(refresh)
        render()
    }

    override fun onPause() {
        FollowService.removeListener(refresh)
        super.onPause()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Notifications are optional; Bluetooth is not.
        val bluetoothOk = missingPermissions().none { it != Manifest.permission.POST_NOTIFICATIONS }
        if (requestCode == REQUEST_PERMISSIONS && bluetoothOk) FollowService.start(this)
        render()
    }

    private fun missingPermissions() = permissions.filter {
        checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()

    private fun render() {
        val s = FollowService.status
        toggle.setText(if (FollowService.running) R.string.stop else R.string.start)
        if (!FollowService.running) {
            statusView.setText(R.string.status_off)
            return
        }
        val lines = mutableListOf<String>()
        lines += if (s.storyteller) getString(R.string.storyteller_connected) else getString(R.string.storyteller_missing)
        s.title?.let { lines += getString(R.string.book, it) }
        s.track?.let { lines += getString(R.string.track, it, formatTime(s.positionMs)) }
        lines += getString(if (s.playing) R.string.playing else R.string.paused)
        lines += when {
            s.bluetoothProblem -> getString(R.string.bluetooth_problem)
            s.readers > 0 -> resources.getQuantityString(R.plurals.readers, s.readers, s.readers)
            s.advertising -> getString(R.string.waiting_for_reader)
            else -> getString(R.string.bluetooth_starting)
        }
        statusView.text = lines.joinToString("\n")
    }

    private fun formatTime(ms: Long): String {
        val total = ms / 1000
        return "%d:%02d:%02d".format(total / 3600, (total / 60) % 60, total % 60)
    }

    companion object {
        private const val REQUEST_PERMISSIONS = 1
    }
}
