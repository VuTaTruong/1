package com.vutaride.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pDeviceList
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@Composable
fun VutaDirectRadioScreen() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager }
    val channel = remember { manager.initialize(context, context.mainLooper, null) }
    var peers by remember { mutableStateOf<List<WifiP2pDevice>>(emptyList()) }
    var status by remember { mutableStateOf("Sẵn sàng tìm thiết bị VUTA ở gần") }
    var connected by remember { mutableStateOf(false) }
    var discovering by remember { mutableStateOf(false) }
    var permissionReady by remember { mutableStateOf(false) }
    var thisDeviceName by remember { mutableStateOf("Điện thoại này") }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionReady = requiredPermissions.all { result[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        status = if (permissionReady) "Đã cấp quyền. Có thể tìm thiết bị." else "Cần cấp quyền thiết bị lân cận để quét Wi-Fi Direct."
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val enabled = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1) == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                        status = if (enabled) "Wi-Fi Direct đã sẵn sàng" else "Hãy bật Wi-Fi trên cả hai điện thoại."
                    }
                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                        try {
                            manager.requestPeers(channel) { list: WifiP2pDeviceList ->
                                peers = list.deviceList.toList()
                                discovering = false
                                status = if (peers.isEmpty()) "Chưa tìm thấy thiết bị. Hãy để máy kia mở VUTA Direct và quét lại." else "Tìm thấy ${peers.size} thiết bị lân cận."
                            }
                        } catch (_: SecurityException) { status = "Thiếu quyền quét thiết bị lân cận." }
                    }
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        try {
                            manager.requestConnectionInfo(channel) { info ->
                                connected = info.groupFormed
                                status = if (info.groupFormed) {
                                    if (info.isGroupOwner) "Đã kết nối trực tiếp · Máy này đang tạo nhóm" else "Đã kết nối trực tiếp · Chủ nhóm ${info.groupOwnerAddress?.hostAddress ?: "đã kết nối"}"
                                } else "Kết nối chưa được thiết lập."
                            }
                        } catch (_: SecurityException) { status = "Không đọc được trạng thái kết nối." }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { try { context.unregisterReceiver(receiver) } catch (_: Exception) { } }
    }

    LaunchedEffect(Unit) {
        permissionReady = requiredPermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }

    fun scan() {
        if (!permissionReady) {
            permissionLauncher.launch(requiredPermissions)
            return
        }
        try {
            discovering = true
            status = "Đang quét thiết bị Wi-Fi Direct…"
            manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() { status = "Đã bắt đầu quét. Đang tìm điện thoại gần đây…" }
                override fun onFailure(reason: Int) {
                    discovering = false
                    status = when (reason) {
                        WifiP2pManager.BUSY -> "Wi-Fi Direct đang bận. Thử lại sau ít giây."
                        WifiP2pManager.ERROR -> "Lỗi Wi-Fi Direct. Kiểm tra Wi-Fi và thử lại."
                        WifiP2pManager.P2P_UNSUPPORTED -> "Điện thoại này không hỗ trợ Wi-Fi Direct."
                        else -> "Không thể quét thiết bị (mã lỗi $reason)."
                    }
                }
            })
        } catch (_: SecurityException) { discovering = false; status = "Chưa được cấp quyền thiết bị lân cận." }
    }

    fun connect(device: WifiP2pDevice) {
        if (!permissionReady) { permissionLauncher.launch(requiredPermissions); return }
        try {
            status = "Đang yêu cầu kết nối ${device.deviceName.ifBlank { "thiết bị VUTA" }}…"
            val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
            manager.connect(channel, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() { status = "Đã gửi lời mời kết nối. Chờ điện thoại kia chấp nhận…" }
                override fun onFailure(reason: Int) { status = "Kết nối thất bại (mã lỗi $reason). Hãy thử lại." }
            })
        } catch (_: SecurityException) { status = "Thiếu quyền kết nối Wi-Fi Direct." }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0B1118)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).background(Color(0xFF183B57), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Radio, null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("VUTA DIRECT RADIO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("Bộ đàm trực tiếp · Wi-Fi Direct", color = Color(0xFF9FB0BD), fontSize = 12.sp)
            }
            Icon(if (connected) Icons.Default.SignalWifi4Bar else Icons.Default.WifiOff, null, tint = if (connected) Color(0xFF4ADE80) else Color(0xFFFFC66D))
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17232E)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("TRẠNG THÁI KẾT NỐI", color = Color(0xFFD8BD82), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Surface(color = if (connected) Color(0xFF164B35) else Color(0xFF3C3525), shape = CircleShape) {
                        Text(if (connected) "ĐÃ KẾT NỐI" else "CHƯA KẾT NỐI", color = if (connected) Color(0xFF86EFAC) else Color(0xFFFFD68A), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontWeight = FontWeight.Bold)
                    }
                }
                Text(status, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("Không dùng SIM hoặc Internet. Cần bật Wi-Fi trên cả hai máy; khoảng cách tùy điện thoại và môi trường.", color = Color(0xFF9FB0BD), fontSize = 11.sp)
                Button(onClick = { scan() }, modifier = Modifier.fillMaxWidth(), enabled = !discovering, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1765A3))) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (discovering) "ĐANG QUÉT…" else "TÌM ĐIỆN THOẠI Ở GẦN")
                }
            }
        }

        Text("THIẾT BỊ TÌM THẤY (${peers.size})", color = Color(0xFFD8BD82), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        if (peers.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF121C25)), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Radio, null, tint = Color(0xFF6D8798), modifier = Modifier.size(30.dp))
                    Text("Chưa có thiết bị", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Mở VUTA Direct trên điện thoại thứ hai, bật Wi-Fi rồi nhấn tìm trên cả hai máy.", color = Color(0xFF9FB0BD), fontSize = 11.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                items(peers, key = { it.deviceAddress }) { device ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17232E)), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().clickable { connect(device) }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Radio, null, tint = Color(0xFF7DD3FC))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(device.deviceName.ifBlank { "Thiết bị Android" }, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${device.deviceAddress} · ${deviceStatus(device.status)}", color = Color(0xFF9FB0BD), fontSize = 10.sp)
                            }
                            Text("KẾT NỐI", color = Color(0xFF7DD3FC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17232E)), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Mic, null, tint = Color(0xFF6D8798), modifier = Modifier.size(30.dp))
                Text("ĐÀM THOẠI PTT – GIAI ĐOẠN TIẾP THEO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Bản thử nghiệm này đang triển khai dò tìm và ghép nối Wi-Fi Direct. Truyền âm thanh, chuông cuộc gọi đến và nhận cuộc gọi sẽ được tích hợp sau khi kiểm thử kết nối giữa hai thiết bị thật.", color = Color(0xFF9FB0BD), fontSize = 11.sp)
            }
        }
    }
}

private fun deviceStatus(status: Int): String = when (status) {
    WifiP2pDevice.AVAILABLE -> "Sẵn sàng"
    WifiP2pDevice.INVITED -> "Đang được mời"
    WifiP2pDevice.CONNECTED -> "Đã kết nối"
    WifiP2pDevice.FAILED -> "Thất bại"
    WifiP2pDevice.UNAVAILABLE -> "Không khả dụng"
    else -> "Không rõ"
}
