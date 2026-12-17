package com.vutaride.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.os.Build
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/** Standard BLE Cycling Speed & Cadence (CSC) and Heart Rate notification reader. */
class SensorGattManager(
    private val onStatus: (String) -> Unit,
    private val onMetrics: (speedKmh: Float?, cadenceRpm: Int?, heartRateBpm: Int?) -> Unit
) {
    companion object {
        private val CSC_SERVICE = UUID.fromString("00001816-0000-1000-8000-00805f9b34fb")
        private val CSC_MEASUREMENT = UUID.fromString("00002a5b-0000-1000-8000-00805f9b34fb")
        private val HR_SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HR_MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        private val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private var gatt: BluetoothGatt? = null
    private var wheelCircumferenceM = 2.105
    private var lastWheelRevolutions: Long? = null
    private var lastWheelEvent: Int? = null
    private var lastCrankRevolutions: Int? = null
    private var lastCrankEvent: Int? = null
    private var speed: Float? = null
    private var cadence: Int? = null
    private var heartRate: Int? = null

    fun setWheelCircumference(meters: Double) { if (meters in 1.0..3.0) wheelCircumferenceM = meters }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        close()
        onStatus("Đang kết nối cảm biến…")
        gatt = if (Build.VERSION.SDK_INT >= 23) device.connectGatt(null, false, callback, BluetoothDevice.TRANSPORT_LE)
        else device.connectGatt(null, false, callback)
    }

    @SuppressLint("MissingPermission")
    fun close() {
        try { gatt?.disconnect(); gatt?.close() } catch (_: Exception) { }
        gatt = null
        lastWheelRevolutions = null; lastWheelEvent = null
        lastCrankRevolutions = null; lastCrankEvent = null
        speed = null; cadence = null; heartRate = null
        onMetrics(null, null, null)
    }

    @SuppressLint("MissingPermission")
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                onStatus("Kết nối cảm biến lỗi ($status)")
                try { g.close() } catch (_: Exception) { }
                return
            }
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                onStatus("Đã kết nối · đang tìm dịch vụ cảm biến")
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                onStatus("Đã ngắt kết nối cảm biến")
                onMetrics(null, null, null)
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) { onStatus("Không đọc được dịch vụ GATT"); return }
            var enabled = 0
            g.getService(CSC_SERVICE)?.getCharacteristic(CSC_MEASUREMENT)?.let { if (enableNotify(g, it)) enabled++ }
            g.getService(HR_SERVICE)?.getCharacteristic(HR_MEASUREMENT)?.let { if (enableNotify(g, it)) enabled++ }
            onStatus(if (enabled > 0) "Đã kết nối · nhận dữ liệu cảm biến" else "Thiết bị không hỗ trợ profile CSC/nhịp tim chuẩn")
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) onStatus("Không bật được thông báo cảm biến")
        }

        @Deprecated("Deprecated on Android 13; retained for older devices")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            parse(characteristic, characteristic.value ?: return)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            parse(characteristic, value)
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotify(g: BluetoothGatt, c: BluetoothGattCharacteristic): Boolean {
        if (!g.setCharacteristicNotification(c, true)) return false
        val descriptor = c.getDescriptor(CCCD) ?: return false
        return if (Build.VERSION.SDK_INT >= 33) {
            g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            g.writeDescriptor(descriptor)
        }
    }

    private fun parse(c: BluetoothGattCharacteristic, bytes: ByteArray) {
        try {
            if (c.uuid == HR_MEASUREMENT && bytes.size >= 2) {
                val flags = bytes[0].toInt() and 0xff
                heartRate = if ((flags and 1) == 0) bytes[1].toInt() and 0xff else if (bytes.size >= 3) u16(bytes, 1) else null
            } else if (c.uuid == CSC_MEASUREMENT && bytes.isNotEmpty()) {
                val flags = bytes[0].toInt() and 0xff
                var i = 1
                if ((flags and 1) != 0 && bytes.size >= i + 6) {
                    val rev = u32(bytes, i); val event = u16(bytes, i + 4)
                    val oldRev = lastWheelRevolutions; val oldEvent = lastWheelEvent
                    if (oldRev != null && oldEvent != null) {
                        val revDelta = (rev - oldRev) and 0xffffffffL
                        val timeDelta = (event - oldEvent) and 0xffff
                        if (timeDelta > 0 && revDelta < 1000) speed = (revDelta * wheelCircumferenceM * 1024.0 / timeDelta * 3.6).toFloat()
                    }
                    lastWheelRevolutions = rev; lastWheelEvent = event; i += 6
                }
                if ((flags and 2) != 0 && bytes.size >= i + 4) {
                    val rev = u16(bytes, i); val event = u16(bytes, i + 2)
                    val oldRev = lastCrankRevolutions; val oldEvent = lastCrankEvent
                    if (oldRev != null && oldEvent != null) {
                        val revDelta = (rev - oldRev) and 0xffff
                        val timeDelta = (event - oldEvent) and 0xffff
                        if (timeDelta > 0 && revDelta < 100) cadence = (revDelta * 60.0 * 1024.0 / timeDelta).toInt()
                    }
                    lastCrankRevolutions = rev; lastCrankEvent = event
                }
            }
            onMetrics(speed, cadence, heartRate)
        } catch (_: Exception) { onStatus("Gói dữ liệu cảm biến không hợp lệ") }
    }

    private fun u16(b: ByteArray, i: Int) = ByteBuffer.wrap(b, i, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff
    private fun u32(b: ByteArray, i: Int) = ByteBuffer.wrap(b, i, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
}
