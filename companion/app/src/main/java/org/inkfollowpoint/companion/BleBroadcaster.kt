package org.inkfollowpoint.companion

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import java.util.Collections

/**
 * GATT server with one readable, notifying characteristic that carries the 16-byte playback state.
 * Advertises the service UUID so the reader can find the phone. Callers check the Bluetooth permissions.
 * Both callbacks arrive on Bluetooth binder threads.
 */
@SuppressLint("MissingPermission")
class BleBroadcaster(
    private val context: Context,
    private val onChange: () -> Unit,
    /** A reader has just subscribed: it should get a fresh state, not the last one sent. */
    private val onSubscribed: () -> Unit,
) {

    private val manager = context.getSystemService(BluetoothManager::class.java)
    private var server: BluetoothGattServer? = null
    private var characteristic: BluetoothGattCharacteristic? = null
    private val subscribers: MutableSet<BluetoothDevice> = Collections.synchronizedSet(mutableSetOf())
    @Volatile private var value: ByteArray = ByteArray(Protocol.STATE_SIZE)

    @Volatile var advertising = false
        private set
    @Volatile var lastError: Int = 0
        private set

    val readerCount: Int get() = subscribers.size

    private val gattCallback = object : BluetoothGattServerCallback() {
        override fun onServiceAdded(status: Int, service: BluetoothGattService) {
            if (status == BluetoothGatt.GATT_SUCCESS) startAdvertising() else lastError = status
            onChange()
        }

        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_DISCONNECTED) subscribers.remove(device)
            onChange()
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int, ch: BluetoothGattCharacteristic,
        ) {
            val v = value
            if (offset > v.size) {
                server?.sendResponse(device, requestId, BluetoothGatt.GATT_INVALID_OFFSET, offset, null)
            } else {
                server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, v.copyOfRange(offset, v.size))
            }
        }

        override fun onDescriptorReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int, descriptor: BluetoothGattDescriptor,
        ) {
            val on = device in subscribers
            val v = if (on) BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE else BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
            server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, v)
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice, requestId: Int, descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, newValue: ByteArray?,
        ) {
            val subscribing = descriptor.uuid == Protocol.CCCD_UUID &&
                newValue != null && newValue.isNotEmpty() && (newValue[0].toInt() and 0x01) != 0
            if (descriptor.uuid == Protocol.CCCD_UUID) {
                if (subscribing) subscribers.add(device) else subscribers.remove(device)
            }
            if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
            if (descriptor.uuid == Protocol.CCCD_UUID) {
                onChange()
                if (subscribing) onSubscribed()
            }
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            advertising = true
            onChange()
        }

        override fun onStartFailure(errorCode: Int) {
            advertising = false
            lastError = errorCode
            onChange()
        }
    }

    fun start(): Boolean {
        val adapter = manager?.adapter ?: return false
        if (!adapter.isEnabled) return false
        val s = manager.openGattServer(context, gattCallback) ?: return false
        server = s
        val ch = BluetoothGattCharacteristic(
            Protocol.STATE_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ,
        )
        ch.addDescriptor(
            BluetoothGattDescriptor(
                Protocol.CCCD_UUID,
                BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE,
            ),
        )
        characteristic = ch
        val service = BluetoothGattService(Protocol.SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        service.addCharacteristic(ch)
        return s.addService(service)
    }

    private fun startAdvertising() {
        val advertiser = manager?.adapter?.bluetoothLeAdvertiser ?: return
        val settings = AdvertiseSettings.Builder()
            // About four advertisements a second: the reader listens in short slices and finds the phone within
            // a few seconds. The slowest mode (one a second) made that take up to half a minute.
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_LOW)
            .setConnectable(true)
            .build()
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(Protocol.SERVICE_UUID))
            .build()
        advertiser.startAdvertising(settings, data, advertiseCallback)
    }

    /**
     * Stores the state for reads and notifies every subscribed reader. False when Android did not take a
     * notification (it accepts one at a time per reader): the caller sends the state again shortly.
     */
    fun update(newValue: ByteArray): Boolean {
        value = newValue
        var accepted = true
        synchronized(subscribers) { subscribers.toList() }.forEach { if (!notify(it, newValue)) accepted = false }
        return accepted
    }

    private fun notify(device: BluetoothDevice, v: ByteArray): Boolean {
        val s = server ?: return false
        val ch = characteristic ?: return false
        return if (Build.VERSION.SDK_INT >= 33) {
            s.notifyCharacteristicChanged(device, ch, false, v) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            ch.value = v
            @Suppress("DEPRECATION")
            s.notifyCharacteristicChanged(device, ch, false)
        }
    }

    fun stop() {
        manager?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
        advertising = false
        subscribers.clear()
        server?.close()
        server = null
        characteristic = null
    }
}
