package org.inkfollowpoint.companion

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * The Quick Settings tile: following on and off without opening the app. Where that is not possible (a
 * permission is missing, or Android refuses to start the service from here), it opens the app instead.
 */
class FollowTileService : TileService() {

    private val refresh: () -> Unit = { update() }

    override fun onStartListening() {
        FollowService.addListener(refresh)
        update()
    }

    override fun onStopListening() {
        FollowService.removeListener(refresh)
    }

    override fun onClick() {
        when {
            FollowService.running -> FollowService.stop(this)
            !Permissions.bluetoothGranted(this) -> openApp()
            else -> try {
                FollowService.start(this)
            } catch (e: IllegalStateException) {
                openApp()  // Android did not allow a foreground service to start from the tile
            } catch (e: SecurityException) {
                openApp()
            }
        }
        update()
    }

    private fun update() {
        val tile = qsTile ?: return  // not bound any more
        val running = FollowService.running
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        tile.subtitle = getString(
            when {
                !running -> R.string.tile_off
                FollowService.status.readers > 0 -> R.string.tile_connected
                else -> R.string.tile_on
            },
        )
        tile.updateTile()
    }

    // The old call is the only one before Android 14 and is not allowed from Android 14 on.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val open = Runnable {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun(open) else open.run()
    }
}
