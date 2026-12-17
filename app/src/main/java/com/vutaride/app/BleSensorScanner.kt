package com.vutaride.app

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.os.Build

/** Minimal BLE discovery helper. Sensor-specific GATT profiles must be added per device type. */
class BleSensorScanner(context: Context, private val onDevice: (String, String, Int) -> Unit) {
    private val appContext = context.applicationContext
    private val adapter = (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var callback: ScanCallback? = null

    private fun hasScanPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_SCAN
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        return ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun start() {
        if (!hasScanPermission()) return
        val scanner = try {
            adapter?.bluetoothLeScanner
        } catch (_: SecurityException) {
            return
        } ?: return
        if (callback != null) return

        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                // Keep the permission check inline: Android Lint can verify this guard
                // before accesses to BluetoothDevice.name/address on Android 12+.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) !=
                    PackageManager.PERMISSION_GRANTED
                ) return
                val deviceInfo = try {
                    val device = result.device
                    val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        device.name
                    } else {
                        result.scanRecord?.deviceName ?: device.name
                    }
                    device.address to (name ?: "BLE sensor")
                } catch (_: SecurityException) {
                    // Permission may be revoked while scanning; ignore this result instead of crashing.
                    return
                }
                onDevice(deviceInfo.first, deviceInfo.second, result.rssi)
            }
        }

        callback = scanCallback
        try {
            scanner.startScan(scanCallback)
        } catch (_: SecurityException) {
            callback = null
        }
    }

    fun stop() {
        val cb = callback ?: return
        callback = null
        try {
            adapter?.bluetoothLeScanner?.stopScan(cb)
        } catch (_: SecurityException) {
            // Permission may have been revoked; the scanner is no longer tracked locally.
        }
    }
}
