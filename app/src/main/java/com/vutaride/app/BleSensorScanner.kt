package com.vutaride.app

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build

/** Minimal BLE discovery helper. Sensor-specific GATT profiles must be added per device type. */
class BleSensorScanner(context: Context, private val onDevice: (String, String, Int) -> Unit) {
    private val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var callback: ScanCallback? = null

    fun start() {
        val scanner = adapter?.bluetoothLeScanner ?: return
        if (callback != null) return
        callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = if (Build.VERSION.SDK_INT >= 31) result.device.name else result.scanRecord?.deviceName ?: result.device.name
                onDevice(result.device.address, name ?: "BLE sensor", result.rssi)
            }
        }
        scanner.startScan(callback)
    }

    fun stop() {
        val cb = callback ?: return
        adapter?.bluetoothLeScanner?.stopScan(cb)
        callback = null
    }
}
