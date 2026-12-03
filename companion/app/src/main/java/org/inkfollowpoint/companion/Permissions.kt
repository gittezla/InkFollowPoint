package org.inkfollowpoint.companion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

/** What the app asks for, in one place for the screen and the Quick Settings tile. */
object Permissions {
    private val all = arrayOf(
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.POST_NOTIFICATIONS,
    )

    fun missing(context: Context): Array<String> = all.filter {
        context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()

    /** Notifications are optional; Bluetooth is not. */
    fun bluetoothGranted(context: Context): Boolean =
        missing(context).none { it != Manifest.permission.POST_NOTIFICATIONS }
}
