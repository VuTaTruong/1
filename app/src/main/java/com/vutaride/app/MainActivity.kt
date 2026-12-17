package com.vutaride.app

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.BoundingBox
import org.osmdroid.views.MapView
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.content.ActivityNotFoundException
import android.location.Location
import android.location.LocationManager
import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.content.ContentUris
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import androidx.core.content.FileProvider

private val Ink = Color(0xFF0B1118)
private val Panel = Color(0xFF17232E)
private val Lime = Color(0xFFD8BD82) // Premium champagne accent
private val SportOrange = Color(0xFFE58B62)
private val SportLine = Color(0xFF34414D)

private data class LiveRide(
    val speed: Float = 0f, val distance: Double = 0.0, val maxSpeed: Float = 0f,
    val elevation: Double = 0.0, val elapsed: Long = 0L, val recording: Boolean = false,
    val paused: Boolean = false, val avgSpeed: Double = 0.0, val autoPaused: Boolean = false, val points: List<GeoPoint> = emptyList(),
    val cadence: Int? = null, val heartRate: Int? = null, val sensorSpeed: Float? = null,
    val autoSpeedLimit: Float = -1f, val autoSpeedRoad: String = "", val autoSpeedStatus: String = "Chưa có dữ liệu giới hạn tốc độ",
    val accuracyMeters: Float = 0f,
    val rideStartWallTime: Long = 0L,
    val rideEndWallTime: Long = 0L,
    val totalRestMs: Long = 0L,
    val activeBreakStartWallTime: Long = 0L,
    val restLog: String = "[]",
    val rideId: Long = -1L,
    val movingSeconds: Long = 0L
)

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) startRide(pendingActivityName)
    }
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = "VutaRide/2.8.0 (Android; $packageName)"
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Ask for location only after the rider taps Start; opening the app must never start a ride.
        setContent { VutaRideHome(onStart = { activityName -> startRide(activityName) }, onStop = { stopRide() }, onPauseRide = { pauseRide() }, onResumeRide = { resumeRide() }, onResetRide = { activityName -> resetRide(activityName) }) }
    }
    private var pendingActivityName: String = "Đạp xe"
    private fun startRide(activityName: String = "Đạp xe") {
        pendingActivityName = activityName
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }
        try {
            val sessionId = UUID.randomUUID().toString()
            getSharedPreferences("vutaride_cloud", Context.MODE_PRIVATE).edit().putString("session_id", sessionId).apply()
            ContextCompat.startForegroundService(this, Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_START)
                .putExtra("activity_name", activityName).putExtra("session_id", sessionId))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Không thể khởi động GPS. Hãy kiểm tra quyền vị trí.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    private fun pauseRide() {
        startService(Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_PAUSE))
    }
    private fun resumeRide() {
        startService(Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_RESUME))
    }
    private fun resetRide(activityName: String) {
        try {
            startService(Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_RESET).putExtra("activity_name", activityName))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Không thể đặt lại buổi tập. Vui lòng thử lại.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    private fun stopRide() {
        try {
            startService(Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_STOP))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Không thể kết thúc chuyến đi. Vui lòng thử lại.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

private fun openEmergencySms(context: Context, location: Location) {
    val link = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
    val message = "SOS KHẨN CẤP - Tôi cần trợ giúp. Vị trí hiện tại: $link (Độ chính xác: ${location.accuracy.toInt()} m)"
    val phone = context.getSharedPreferences("vutaride_safety", Context.MODE_PRIVATE)
        .getString("contact_phone", "").orEmpty().trim()
    val smsUri = if (phone.isNotBlank()) Uri.parse("smsto:${Uri.encode(phone)}") else Uri.parse("smsto:")
    val intent = Intent(Intent.ACTION_SENDTO, smsUri).putExtra("sms_body", message)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        android.widget.Toast.makeText(context, "Không tìm thấy ứng dụng SMS trên thiết bị.", android.widget.Toast.LENGTH_LONG).show()
    }
}

private fun shareCurrentLocation(context: Context, location: Location) {
    val link = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
    val message = "Vị trí hiện tại của tôi: $link (Độ chính xác: ${location.accuracy.toInt()} m)"
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, "Chia sẻ vị trí hiện tại"))
    } catch (_: Exception) {
        android.widget.Toast.makeText(context, "Không mở được ứng dụng chia sẻ vị trí.", android.widget.Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun VutaRideHome(onStart: (String) -> Unit, onStop: () -> Unit, onPauseRide: () -> Unit, onResumeRide: () -> Unit, onResetRide: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var cockpitFocus by remember { mutableStateOf(false) }
    var live by remember { mutableStateOf(LiveRide()) }
    val context = LocalContext.current
    var pendingEmergencySms by remember { mutableStateOf(false) }
    var pendingLocationShare by remember { mutableStateOf(false) }
    fun acquireEmergencyLocation() {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            pendingEmergencySms = false
            android.widget.Toast.makeText(context, "GPS và định vị mạng đang tắt. Hãy bật Dịch vụ vị trí rồi thử lại.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        try {
            manager.requestSingleUpdate(provider, object : android.location.LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (pendingLocationShare) {
                        pendingLocationShare = false
                        shareCurrentLocation(context, location)
                    } else {
                        pendingEmergencySms = false
                        openEmergencySms(context, location)
                    }
                }
                @Deprecated("Deprecated in Android API") override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) { }
                override fun onProviderEnabled(provider: String) { }
                override fun onProviderDisabled(provider: String) { }
            }, android.os.Looper.getMainLooper())
            android.widget.Toast.makeText(context, "Đang lấy GPS hiện tại…", android.widget.Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            pendingEmergencySms = false
            android.widget.Toast.makeText(context, "VutaRide chưa được cấp quyền vị trí.", android.widget.Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            pendingEmergencySms = false
            android.widget.Toast.makeText(context, "Không lấy được GPS. Vui lòng thử lại ngoài trời.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val emergencyLocationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted && (pendingEmergencySms || pendingLocationShare)) acquireEmergencyLocation() else {
            pendingEmergencySms = false
            pendingLocationShare = false
            android.widget.Toast.makeText(context, "Cần quyền vị trí để lấy tọa độ GPS hiện tại.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    fun sendEmergencySmsWithCurrentLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            pendingEmergencySms = true
            emergencyLocationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else acquireEmergencyLocation()
    }
    fun shareCurrentLocationNow() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            pendingLocationShare = true
            emergencyLocationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else {
            pendingLocationShare = true
            acquireEmergencyLocation()
        }
    }
    var cloudSessionId by remember { mutableStateOf(context.getSharedPreferences("vutaride_cloud", Context.MODE_PRIVATE).getString("session_id", "") ?: "") }
    var cloudSendStatus by remember { mutableStateOf("Chưa bật chia sẻ trực tiếp") }
    var cloudAccessToken by remember { mutableStateOf("") }
    val voiceResultLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val phrase = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            when (VoiceCommandRouter.resolve(phrase)) {
                VoiceCommand.OPEN_RIDE -> { cockpitFocus = false; tab = 0 }
                VoiceCommand.OPEN_MAP -> { cockpitFocus = false; tab = 2 }
                VoiceCommand.OPEN_SAFETY -> { cockpitFocus = false; tab = 4 }
                VoiceCommand.OPEN_EMERGENCY -> { cockpitFocus = false; tab = 14 }
                VoiceCommand.OPEN_MUSIC -> { cockpitFocus = false; tab = 5 }
                VoiceCommand.OPEN_DASHBOARD -> { cockpitFocus = false; tab = 11 }
                VoiceCommand.READ_STATUS -> android.widget.Toast.makeText(context,
                    "Tốc độ ${String.format(Locale.getDefault(), "%.1f", live.speed)} km/h · Quãng đường ${String.format(Locale.getDefault(), "%.2f", live.distance)} km · ${if (live.recording) "Đang ghi hành trình" else "Chưa ghi hành trình"}", android.widget.Toast.LENGTH_LONG).show()
                VoiceCommand.UNKNOWN -> android.widget.Toast.makeText(context,
                    "Chưa nhận diện. Thử: mở bản đồ, mở nhạc, mở an toàn, mở khẩn cấp, mở dashboard, mở thể thao, đọc trạng thái.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val voicePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói lệnh VutaRide")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            try { voiceResultLauncher.launch(intent) } catch (_: ActivityNotFoundException) {
                android.widget.Toast.makeText(context, "Thiết bị chưa có dịch vụ nhận diện giọng nói.", android.widget.Toast.LENGTH_LONG).show()
            }
        } else android.widget.Toast.makeText(context, "Bạn chưa cấp quyền micro cho điều khiển giọng nói.", android.widget.Toast.LENGTH_LONG).show()
    }
    LaunchedEffect(live.recording) {
        if (live.recording) cloudSessionId = context.getSharedPreferences("vutaride_cloud", Context.MODE_PRIVATE)
            .getString("session_id", cloudSessionId).orEmpty()
    }
    DisposableEffect(context, live.recording) {
        val window = (context as? Activity)?.window
        if (live.recording) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != RideTrackingService.ACTION_LIVE_UPDATE) return
                intent.getStringExtra("cloud_status")?.let { cloudSendStatus = it }
                val isRecording = intent.getBooleanExtra("recording", live.recording)
                val points = if (intent.hasExtra("latitude") && intent.hasExtra("longitude")) {
                    live.points + GeoPoint(intent.getDoubleExtra("latitude", 0.0), intent.getDoubleExtra("longitude", 0.0))
                } else live.points
                live = LiveRide(
                    intent.getFloatExtra("speed_kmh", live.speed), intent.getDoubleExtra("distance_km", live.distance),
                    intent.getFloatExtra("max_speed_kmh", live.maxSpeed), intent.getDoubleExtra("elevation_gain_m", live.elevation),
                    intent.getLongExtra("elapsed_seconds", live.elapsed), isRecording,
                    intent.getBooleanExtra("paused", live.paused), intent.getDoubleExtra("avg_speed_kmh", live.avgSpeed),
                    intent.getBooleanExtra("auto_paused", false), points,
                    context.getSharedPreferences("sensor_live", Context.MODE_PRIVATE).getInt("cadence", -1).takeIf { it >= 0 },
                    context.getSharedPreferences("sensor_live", Context.MODE_PRIVATE).getInt("heart_rate", -1).takeIf { it >= 0 },
                    context.getSharedPreferences("sensor_live", Context.MODE_PRIVATE).getFloat("speed", -1f).takeIf { it >= 0f },
                    intent.getFloatExtra("auto_speed_limit_kmh", live.autoSpeedLimit),
                    intent.getStringExtra("auto_speed_limit_road") ?: live.autoSpeedRoad,
                    intent.getStringExtra("auto_speed_limit_status") ?: live.autoSpeedStatus,
                    intent.getFloatExtra("gps_accuracy_m", live.accuracyMeters),
                    intent.getLongExtra("ride_start_wall_time", live.rideStartWallTime),
                    intent.getLongExtra("ride_end_wall_time", live.rideEndWallTime),
                    intent.getLongExtra("total_rest_ms", live.totalRestMs),
                    intent.getLongExtra("active_break_start_wall_time", live.activeBreakStartWallTime),
                    intent.getStringExtra("rest_log") ?: live.restLog,
                    intent.getLongExtra("ride_id", live.rideId),
                    intent.getLongExtra("moving_seconds", live.movingSeconds)
                )
            }
        }
        val filter = IntentFilter(RideTrackingService.ACTION_LIVE_UPDATE)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        try { context.startService(Intent(context, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_QUERY_STATE)) } catch (_: Exception) { }
        onDispose { context.unregisterReceiver(receiver) }
    }
    var headerNow by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            headerNow = Date()
            delay(1000)
        }
    }
    BackHandler(enabled = cockpitFocus) { cockpitFocus = false }
    MaterialTheme(colorScheme = darkColorScheme(primary = Lime, secondary = Color(0xFF63D6C6), tertiary = Color(0xFFFFC857),
        background = Ink, surface = Panel, onPrimary = Ink, onSurface = Color.White)) {
        Scaffold(containerColor = Ink, bottomBar = {
            if (!cockpitFocus) {
            Surface(color = Color(0xFF111D26), shadowElevation = 18.dp, tonalElevation = 8.dp) {
                // Group destinations in a predictable order: ride, navigation/safety, media,
                // connected devices, then reports, vehicle data and account tools.
                val labels = listOf("Thể thao", "Xe đạp", "Bản đồ", "Giám sát tốc độ", "An toàn", "Nhạc", "YouTube", "Thiết bị", "Phân tích", "Lịch sử", "Nhiên liệu", "Dashboard", "Đồng bộ", "Tài khoản", "Khẩn cấp", "Waze", "Bộ đàm")
                val icons = listOf(Icons.AutoMirrored.Filled.DirectionsBike, Icons.Default.Map, Icons.Default.Navigation, Icons.Default.Speed, Icons.Default.Shield, Icons.Default.MusicNote, Icons.Default.PlayArrow, Icons.Default.Person, Icons.Default.Bolt, Icons.Default.History, Icons.Default.Speed, Icons.Default.Dashboard, Icons.Default.Share, Icons.Default.Person, Icons.Default.Warning, Icons.Default.Navigation, Icons.Default.Mic)
                // A tactile, horizontally swipeable destination dock. Each icon springs into focus.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 7.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    labels.forEachIndexed { i, label ->
                        val selected = tab == i
                        val scale by animateFloatAsState(if (selected) 1.12f else 1f, animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f), label = "navScale$i")
                        val tint by animateColorAsState(if (selected) Lime else Color(0xFF8798A4), label = "navTint$i")
                        Column(
                            Modifier.widthIn(min = 76.dp).width(88.dp).clip(RoundedCornerShape(16.dp))
                                .clickable { tab = i }.padding(horizontal = 3.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.size(34.dp)
                                .clip(RoundedCornerShape(12.dp)).background(if (selected) Color(0xFF34482A) else Color.Transparent), contentAlignment = Alignment.Center) {
                                Icon(icons[i], contentDescription = label, tint = tint, modifier = Modifier.size(if (selected) 23.dp else 21.dp))
                            }
                            Text(label, color = tint, fontSize = 9.sp, maxLines = 1, softWrap = false,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
                            Box(Modifier.width(if (selected) 18.dp else 4.dp).height(3.dp).clip(RoundedCornerShape(50))
                                .background(if (selected) Lime else Color.Transparent))
                        }
                    }
                }
            }
            }
        }) { padding ->
            // Keep the YouTube WebView composed while other tabs are selected.
            // Moving it outside the visible bounds preserves its media session;
            // conditionally composing it would destroy the WebView and stop audio.
            Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tab != 2 && !cockpitFocus) {
                    Surface(
                        color = Panel,
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Time and date are moved above the quick-action row.
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(SportOrange))
                                        Text("SPORT PERFORMANCE", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                                    }
                                    Text("VUTARIDE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                                    Text("TRAIN OUTSIDE · TRACK EVERY MOVE", color = Color(0xFF9EADB5), fontSize = 8.sp, letterSpacing = 0.8.sp)
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(headerNow), color = Lime, fontSize = 20.sp, fontWeight = FontWeight.Black)
                                    Text(SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN")).format(headerNow).uppercase(Locale("vi", "VN")), color = Color(0xFFB8C6CE), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            val emergencyPhone = context.getSharedPreferences("vutaride_safety", Context.MODE_PRIVATE).getString("contact_phone", "").orEmpty()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = Color(0xFFD32F2F), shape = RoundedCornerShape(11.dp), modifier = Modifier.weight(1f).height(54.dp).clickable {
                                    if (emergencyPhone.trim().length >= 6) {
                                        try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", emergencyPhone.trim(), null))) }
                                        catch (_: Exception) { android.widget.Toast.makeText(context, "Không mở được trình gọi điện.", android.widget.Toast.LENGTH_SHORT).show() }
                                    } else { cockpitFocus = false; tab = 14 }
                                }) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("GỌI KHẨN CẤP", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    }
                                }
                                Surface(color = Color(0xFF8B1E1E), shape = RoundedCornerShape(11.dp), modifier = Modifier.weight(1f).height(54.dp).clickable {
                                    sendEmergencySmsWithCurrentLocation()
                                }) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("SMS SOS", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    }
                                }
                                Surface(color = Color(0xFF1976D2), shape = RoundedCornerShape(11.dp), modifier = Modifier.weight(1f).height(54.dp).clickable {
                                    shareCurrentLocationNow()
                                }) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("GỬI VỊ TRÍ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = if (live.recording) Color(0xFF35472A) else Color(0xFF263640), shape = RoundedCornerShape(30.dp)) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(if (live.recording) "● LIVE GPS" else "● READY", color = if (live.recording) Lime else Color(0xFFB8C6CE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        if (live.recording) Text("  ${String.format(Locale.US, "%.2f KM", live.distance)}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói lệnh VutaRide")
                                            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                                        }
                                        try { voiceResultLauncher.launch(intent) } catch (_: ActivityNotFoundException) {
                                            android.widget.Toast.makeText(context, "Thiết bị chưa có dịch vụ nhận diện giọng nói.", android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    } else voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                    Icon(Icons.Default.Mic, contentDescription = "Điều khiển bằng giọng nói", tint = Lime, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("GIỌNG NÓI", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                when (tab) {
                    0 -> RideScreen(live, onStart, onStop, onPauseRide, onResumeRide, onResetRide)
                    1 -> BikeGarageScreen()
                    2 -> Spacer(Modifier.weight(1f))
                    3 -> SpeedMonitorScreen(live, onStart, onStop, onPauseRide, onResumeRide)
                    4 -> SafetyScreen(live)
                    5 -> MusicScreen()
                    6 -> Spacer(Modifier.weight(1f))
                    7 -> BluetoothDevicesScreen()
                    8 -> AnalyticsScreen()
                    9 -> RideHistoryScreen()
                    10 -> FuelManagementScreen()
                    11 -> VehicleDashboardScreen(
                        live = live,
                        focusMode = cockpitFocus,
                        onToggleFocus = { cockpitFocus = !cockpitFocus },
                        onOpenMap = { cockpitFocus = false; tab = 2 },
                        onOpenMusic = { cockpitFocus = false; tab = 5 }
                    )
                    12 -> CloudShareScreen(live, cloudSessionId, cloudSendStatus, cloudAccessToken, { cloudAccessToken = it })
                    13 -> FitnessAccountScreen()
                    14 -> EmergencyCenterScreen()
                    15 -> Spacer(Modifier.weight(1f))
                    16 -> VutaDirectRadioScreen()
                    else -> RideScreen(live, onStart, onStop, onPauseRide, onResumeRide, onResetRide)
                }
            }
            if (tab == 2) {
                MapPageScreen(live = live, modifier = Modifier.fillMaxSize())
            }
            if (tab == 15) WazeMapScreen(Modifier.fillMaxSize())
            YouTubeScreen(
                modifier = Modifier.fillMaxSize().offset { androidx.compose.ui.unit.IntOffset(x = if (tab == 6) 0 else 10000.dp.roundToPx(), y = 0) },
                onOpenMap = { tab = 2 }
            )
            }
        }
    }
}


@Composable
private fun WazeMapScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val wazeUrl = "https://www.waze.com/live-map"
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<android.webkit.GeolocationPermissions.Callback?>(null) }
    var pageError by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val geoPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
        pendingGeoCallback = null
        pendingGeoOrigin = null
    }
    DisposableEffect(Unit) {
        onDispose {
            pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
            pendingGeoCallback = null
            webView?.stopLoading()
            webView = null
        }
    }

    fun openWazeExternally() {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul")).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Không mở được Waze. Hãy cài ứng dụng Waze hoặc kiểm tra kết nối mạng.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    Box(modifier.background(Ink)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    webView = this
                    setBackgroundColor(android.graphics.Color.rgb(11, 17, 24))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.setGeolocationEnabled(true)
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.safeBrowsingEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    // Waze's responsive web experience may reject the Android WebView marker.
                    settings.userAgentString = settings.userAgentString.replace("; wv", "", ignoreCase = true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            pageError = false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageError = false
                        }

                        override fun onReceivedError(
                            view: WebView?, request: android.webkit.WebResourceRequest?, error: android.webkit.WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) pageError = true
                        }

                        override fun onReceivedSslError(
                            view: WebView?, handler: android.webkit.SslErrorHandler?, error: android.net.http.SslError?
                        ) {
                            handler?.cancel()
                            pageError = true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onGeolocationPermissionsShowPrompt(
                            origin: String?, callback: android.webkit.GeolocationPermissions.Callback?
                        ) {
                            if (!WebViewSecurityPolicy.allowsWazeGeolocation(origin)) {
                                callback?.invoke(origin, false, false)
                                return
                            }
                            val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) callback?.invoke(origin, true, false)
                            else {
                                pendingGeoOrigin = origin
                                pendingGeoCallback = callback
                                geoPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        }

                        override fun onPermissionRequest(request: android.webkit.PermissionRequest?) { request?.deny() }
                    }
                    loadUrl(wazeUrl)
                }
            },
            update = { view -> webView = view }
        )

        // Keep recovery actions visible even when Waze renders a blank page without
        // reporting a main-frame network error.
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .background(Panel.copy(alpha = 0.94f)).padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("WAZE LIVE MAP", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { pageError = false; webView?.loadUrl(wazeUrl) }) {
                    Text("TẢI LẠI", color = Lime, fontSize = 10.sp)
                }
                TextButton(onClick = { openWazeExternally() }) {
                    Text("MỞ ỨNG DỤNG", color = Color.White, fontSize = 10.sp)
                }
            }
        }

        if (pageError) {
            Column(
                Modifier.align(Alignment.Center).padding(20.dp).clip(RoundedCornerShape(16.dp))
                    .background(Panel).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("WAZE CHƯA TẢI ĐƯỢC", color = Lime, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Trang Waze có thể không tương thích với WebView hoặc đang mất kết nối. Bạn có thể thử tải lại hoặc mở Waze bên ngoài để nhận định vị và dẫn đường ổn định hơn.",
                    color = Color(0xFFB8C6CE), fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pageError = false; webView?.loadUrl(wazeUrl) }) { Text("TẢI LẠI") }
                    OutlinedButton(onClick = { openWazeExternally() }) { Text("MỞ WAZE") }
                }
            }
        }
    }
}

@Composable
private fun MapPageScreen(live: LiveRide, modifier: Modifier = Modifier) {
    var selectedMapSection by remember { mutableStateOf("browser") }

    Column(
        modifier.fillMaxSize().background(Ink).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("browser" to "TRÌNH DUYỆT WEB", "journey" to "BẢN ĐỒ HÀNH TRÌNH", "navigation" to "NAVIGATION CENTER").forEach { (key, label) ->
                val selected = selectedMapSection == key
                TextButton(
                    onClick = { selectedMapSection = key },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (selected) Color(0xFF34482A) else Color.Transparent)
                ) {
                    Text(
                        label,
                        color = if (selected) Lime else Color.LightGray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (selectedMapSection) {
                "browser" -> MiniBrowserScreen(live = live, modifier = Modifier.fillMaxSize())
                "journey" -> RouteMapScreen(live = live)
                "navigation" -> NavigationCenterScreen()
            }
        }
    }
}

@Composable
private fun NavigationCenterScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("navigation_center", Context.MODE_PRIVATE) }
    var destination by remember { mutableStateOf(prefs.getString("last_destination", "") ?: "") }
    var preferredProvider by remember { mutableStateOf(prefs.getString("preferred_provider", "google") ?: "google") }
    var travelMode by remember { mutableStateOf(prefs.getString("travel_mode", "car") ?: "car") }
    var launchMessage by remember { mutableStateOf("Chọn ứng dụng bản đồ để bắt đầu điều hướng.") }

    fun openNavigation(provider: String) {
        val query = destination.trim()
        val encoded = Uri.encode(query)
        val url = when (provider) {
            "waze" -> {
                val params = mutableListOf<String>()
                if (query.isNotBlank()) params += "q=$encoded"
                if (travelMode == "motorcycle") params += "vehicle_type=motorcycle"
                if (query.isNotBlank()) params += "navigate=yes"
                params += "utm_source=vutaride"
                "https://waze.com/ul?" + params.joinToString("&")
            }
            else -> {
                if (query.isBlank()) "https://www.google.com/maps/"
                else {
                    val mode = if (travelMode == "bicycle") "bicycling" else "driving"
                    "https://www.google.com/maps/dir/?api=1&destination=$encoded&travelmode=$mode"
                }
            }
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
            prefs.edit().putString("last_destination", query).putString("preferred_provider", provider).putString("travel_mode", travelMode).apply()
            preferredProvider = provider
            launchMessage = if (query.isBlank()) "Đã mở bản đồ." else "Đã chuyển điểm đến sang ${if (provider == "waze") "Waze" else "Google Maps"}. Ứng dụng bản đồ sẽ tự tính tuyến từ vị trí hiện tại."
        } catch (_: ActivityNotFoundException) {
            launchMessage = "Không mở được ứng dụng bản đồ hoặc trình duyệt trên thiết bị này."
            android.widget.Toast.makeText(context, launchMessage, android.widget.Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            launchMessage = "Không thể mở bản đồ: ${e.localizedMessage ?: "lỗi không xác định"}"
        }
    }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("NAVIGATION CENTER", color = Lime, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text("Chọn dịch vụ bản đồ và gửi điểm đến từ VutaRide.", color = Color(0xFFB8C6CE), fontSize = 12.sp)
        }

        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ĐIỂM ĐẾN", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it; prefs.edit().putString("last_destination", it).apply() },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Nhập địa chỉ, tên địa điểm hoặc tọa độ") },
                    singleLine = false,
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Lime, unfocusedBorderColor = SportLine,
                        focusedLabelColor = Lime, unfocusedLabelColor = Color.LightGray,
                        cursorColor = Lime
                    )
                )
                Text("LOẠI PHƯƠNG TIỆN", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("car" to "Ô tô", "motorcycle" to "Xe máy", "bicycle" to "Xe đạp").forEach { (value, label) ->
                        val selected = travelMode == value
                        Surface(
                            modifier = Modifier.weight(1f).clickable { travelMode = value; prefs.edit().putString("travel_mode", value).apply() },
                            color = if (selected) Color(0xFF34482A) else Color(0xFF202D38),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Lime else SportLine)
                        ) { Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (selected) Lime else Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } }
                    }
                }
            }
        }

        Text("MỞ ĐIỀU HƯỚNG BẰNG", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.weight(1f).clickable { openNavigation("waze") },
                color = Color(0xFF263B43), shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (preferredProvider == "waze") Lime else SportLine)
            ) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Navigation, contentDescription = null, tint = Color(0xFF43C6D9), modifier = Modifier.size(30.dp))
                    Text("WAZE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("Giao thông & cảnh báo", color = Color.LightGray, fontSize = 9.sp)
                    if (preferredProvider == "waze") Text("MẶC ĐỊNH", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                modifier = Modifier.weight(1f).clickable { openNavigation("google") },
                color = Color(0xFF263B43), shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (preferredProvider == "google") Lime else SportLine)
            ) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(30.dp))
                    Text("GOOGLE MAPS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("Bản đồ & chỉ đường", color = Color.LightGray, fontSize = 9.sp)
                    if (preferredProvider == "google") Text("MẶC ĐỊNH", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Surface(color = Color(0xFF1B2A34), shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("TRẠNG THÁI", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(launchMessage, color = Color.White, fontSize = 11.sp)
                Text("Nếu ứng dụng chưa cài, liên kết có thể mở phiên bản web. Hãy bật quyền vị trí trong Waze/Google Maps để định tuyến từ vị trí hiện tại.", color = Color(0xFF9EADB5), fontSize = 10.sp)
            }
        }
        OutlinedButton(onClick = { destination = ""; prefs.edit().remove("last_destination").apply() }, modifier = Modifier.fillMaxWidth()) {
            Text("XÓA ĐIỂM ĐẾN", color = Color.LightGray)
        }
    }
}

@Composable
private fun MiniBrowserScreen(live: LiveRide, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val homeUrl = "https://www.google.com/maps/"
    var addressText by remember { mutableStateOf(homeUrl) }
    var currentUrl by remember { mutableStateOf(homeUrl) }
    var pageTitle by remember { mutableStateOf("Google Maps") }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    var pageProgress by remember { mutableStateOf(0) }
    var pageError by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var browserView by remember { mutableStateOf<WebView?>(null) }
    var browserInstance by remember { mutableIntStateOf(0) }
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<android.webkit.GeolocationPermissions.Callback?>(null) }
    val geoPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
        pendingGeoCallback = null
        pendingGeoOrigin = null
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
            pendingGeoCallback = null
            browserView?.let { view ->
                runCatching {
                    view.stopLoading()
                    view.webChromeClient = null
                    view.webViewClient = WebViewClient()
                    (view.parent as? android.view.ViewGroup)?.removeView(view)
                    view.removeAllViews()
                    view.destroy()
                }
            }
            browserView = null
        }
    }

    fun navigate(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        val target = when {
            input.equals("maps.google.com", ignoreCase = true) ||
                input.equals("https://maps.google.com", ignoreCase = true) ||
                input.equals("http://maps.google.com", ignoreCase = true) ->
                "https://www.google.com/maps/"
            input.startsWith("https://", true) || input.startsWith("http://", true) ||
                input.startsWith("maps.google.com/", ignoreCase = true) -> {
                val normalizedInput = if (input.startsWith("maps.google.com/", true)) "https://$input" else input
                val parsed = runCatching { Uri.parse(normalizedInput) }.getOrNull()
                if (parsed?.host.equals("maps.google.com", ignoreCase = true)) {
                    val query = parsed?.encodedQuery
                    if (!query.isNullOrBlank()) "https://www.google.com/maps/search/?api=1&$query"
                    else "https://www.google.com/maps/"
                } else normalizedInput
            }
            input.contains(" ") || !input.contains(".") ->
                "https://www.google.com/search?q=${URLEncoder.encode(input, "UTF-8")}"
            else -> "https://$input"
        }
        pageError = false
        addressText = target
        val view = browserView
        if (view != null) view.loadUrl(target) else pendingUrl = target
    }

    Column(
        modifier.fillMaxSize().background(Ink).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("VUTARIDE WEB BROWSER", color = Lime, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text(pageTitle, color = Color.LightGray, fontSize = 10.sp, maxLines = 1)
            }
            TextButton(onClick = { navigate(homeUrl) }) {
                Text("TRANG CHỦ MAPS", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = addressText,
                onValueChange = { addressText = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Nhập địa chỉ web hoặc tìm kiếm") },
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Lime,
                    unfocusedBorderColor = Color(0xFF52616B),
                    focusedLabelColor = Lime,
                    unfocusedLabelColor = Color.LightGray,
                    cursorColor = Lime
                )
            )
            Button(onClick = { navigate(addressText) }) {
                Text("ĐI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { browserView?.let { if (it.canGoBack()) it.goBack() } },
                enabled = canGoBack
            ) { Text("← QUAY LẠI", color = if (canGoBack) Color.White else Color.Gray, fontSize = 10.sp) }
            TextButton(
                onClick = { browserView?.let { if (it.canGoForward()) it.goForward() } },
                enabled = canGoForward
            ) { Text("TIẾN TỚI →", color = if (canGoForward) Color.White else Color.Gray, fontSize = 10.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                pageError = false
                val view = browserView
                if (view != null) view.reload() else browserInstance += 1
            }) {
                Text("TẢI LẠI", color = Lime, fontSize = 10.sp)
            }
        }

        if (pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { pageProgress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Lime,
                trackColor = Panel
            )
        }

        if (pageError) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Không thể tải trang trong trình duyệt mini. Kiểm tra kết nối hoặc mở bằng trình duyệt ngoài.",
                    color = Color(0xFFFFC857),
                    fontSize = 11.sp
                )
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                    }.onFailure {
                        android.widget.Toast.makeText(context, "Không tìm thấy trình duyệt phù hợp.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("MỞ BẰNG TRÌNH DUYỆT NGOÀI", color = Lime, fontSize = 10.sp)
                }
            }
        }

        key(browserInstance) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    browserView = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    // Google Maps serves a restricted/error experience to the default Android
                    // WebView user-agent (the "; wv" marker). Keep the current Chromium version
                    // but identify this as a regular mobile browser.
                    settings.userAgentString = settings.userAgentString.replace("; wv", "", ignoreCase = true)
                    setBackgroundColor(android.graphics.Color.rgb(11, 17, 24))
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    isVerticalScrollBarEnabled = true
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.setSupportZoom(true)
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.apply {
                        javaScriptCanOpenWindowsAutomatically = true
                        setSupportMultipleWindows(false)
                        allowFileAccess = false
                        allowContentAccess = false
                        // HTTPS pages must not load insecure HTTP subresources.
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        blockNetworkImage = false
                        loadsImagesAutomatically = true
                        setGeolocationEnabled(true)
                        builtInZoomControls = false
                        displayZoomControls = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        safeBrowsingEnabled = true
                    }
                    android.webkit.CookieManager.getInstance().setAcceptCookie(true)
                    android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            pageProgress = newProgress
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            pageTitle = title?.takeIf { it.isNotBlank() } ?: "VutaRide Web Browser"
                        }

                        override fun onGeolocationPermissionsShowPrompt(
                            origin: String?, callback: android.webkit.GeolocationPermissions.Callback?
                        ) {
                            // Only Google Maps origins may receive location. A general browser page
                            // must never inherit the app's location permission automatically.
                            if (!WebViewSecurityPolicy.allowsMapGeolocation(origin)) {
                                callback?.invoke(origin, false, false)
                                return
                            }
                            val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) {
                                callback?.invoke(origin, true, false)
                            } else {
                                pendingGeoOrigin = origin
                                pendingGeoCallback = callback
                                geoPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        }

                        override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                            // Camera and microphone remain denied until a separate runtime-permission flow is added.
                            request?.deny()
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        @Suppress("DEPRECATION")
                        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                            if (url.isNullOrBlank()) return false
                            val target = Uri.parse(url)
                            if (target.scheme.equals("http", true) || target.scheme.equals("https", true)) return false
                            return runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, target))
                                true
                            }.getOrDefault(false)
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                            val target = request?.url ?: return false
                            if (target.scheme.equals("http", true) || target.scheme.equals("https", true)) return false
                            return runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, target))
                                true
                            }.getOrDefault(true)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            pageProgress = 0
                            pageError = false
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                                addressText = url
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageProgress = 100
                            pageError = false
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                                addressText = url
                            }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: android.webkit.WebResourceRequest?,
                            error: android.webkit.WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                pageError = true
                                pageTitle = error?.description?.toString() ?: "Không thể tải trang"
                                currentUrl = request?.url?.toString() ?: currentUrl
                            }
                        }

                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: android.webkit.SslErrorHandler?,
                            error: android.net.http.SslError?
                        ) {
                            // Never bypass TLS certificate validation; expose a useful browser error instead.
                            handler?.cancel()
                            pageError = true
                            pageTitle = "Lỗi chứng chỉ bảo mật HTTPS"
                        }

                        override fun onReceivedHttpError(
                            view: WebView?, request: android.webkit.WebResourceRequest?, response: android.webkit.WebResourceResponse?
                        ) {
                            if (request?.isForMainFrame == true && (response?.statusCode ?: 200) >= 400) {
                                pageError = true
                                pageTitle = "Lỗi HTTP ${response?.statusCode}"
                            }
                        }

                        override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                            pageError = true
                            pageTitle = "Tiến trình WebView bị dừng. Đang khởi tạo lại bản đồ…"
                            browserView = null
                            browserInstance += 1
                            return true
                        }
                    }
                    loadUrl(homeUrl)
                }
            },
            update = { view ->
                browserView = view
                pendingUrl?.let { target ->
                    pendingUrl = null
                    view.loadUrl(target)
                }
            }
        )
        }
        Text(
            currentUrl,
            color = Color(0xFF81919B),
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SpeedMonitorScreen(
    live: LiveRide,
    onStart: (String) -> Unit,
    onStop: () -> Unit,
    onPauseRide: () -> Unit,
    onResumeRide: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("motor_speed_settings", Context.MODE_PRIVATE) }
    val trafficPrefs = remember { context.getSharedPreferences("traffic_alert_settings", Context.MODE_PRIVATE) }
    val selectedVehiclePrefs = remember { context.getSharedPreferences("ride_vehicle_settings", Context.MODE_PRIVATE) }
    val activeProfile = when (selectedVehiclePrefs.getString("vehicle_mode", "Xe máy")) { "Xe đạp" -> "bicycle"; "Ô tô con", "Ô tô" -> "car"; "Xe lớn", "Xe tải" -> "large"; else -> "motorcycle" }
    var alertProfile by remember { mutableStateOf(activeProfile) }
    val profileLabels = listOf("bicycle" to "Xe đạp", "motorcycle" to "Xe máy", "car" to "Ô tô con", "large" to "Xe tải")
    val activeProfileDefaultLimit = when (activeProfile) { "bicycle" -> 25f; "car" -> 80f; "large" -> 60f; else -> prefs.getFloat("limit_kmh", 50f).coerceIn(20f, 120f) }
    var profileLimit by remember { mutableFloatStateOf(trafficPrefs.getFloat("${activeProfile}_limit_kmh", activeProfileDefaultLimit)) }
    val activeProfileDefaultTolerance = if (activeProfile == "motorcycle") prefs.getFloat("tolerance_kmh", 5f).coerceIn(0f, 20f) else 5f
    var profileTolerance by remember { mutableFloatStateOf(trafficPrefs.getFloat("${activeProfile}_tolerance_kmh", activeProfileDefaultTolerance)) }
    var profileSpeedEnabled by remember { mutableStateOf(trafficPrefs.getBoolean("${activeProfile}_speed_enabled", if (activeProfile == "motorcycle") prefs.getBoolean("alarm_enabled", true) else true)) }
    var mappedAlertsEnabled by remember { mutableStateOf(trafficPrefs.getBoolean("mapped_alerts_enabled", true)) }
    var cameraAlertsEnabled by remember { mutableStateOf(trafficPrefs.getBoolean("camera_enabled", true)) }
    var signAlertsEnabled by remember { mutableStateOf(trafficPrefs.getBoolean("sign_enabled", true)) }
    var hazardAlertsEnabled by remember { mutableStateOf(trafficPrefs.getBoolean("hazard_enabled", true)) }
    var limit by remember { mutableFloatStateOf(prefs.getFloat("limit_kmh", 50f).coerceIn(20f, 120f)) }
    var tolerance by remember { mutableFloatStateOf(prefs.getFloat("tolerance_kmh", 5f).coerceIn(0f, 20f)) }
    var alarmEnabled by remember { mutableStateOf(prefs.getBoolean("alarm_enabled", true)) }
    var autoLimitEnabled by remember { mutableStateOf(prefs.getBoolean("auto_limit_enabled", false)) }
    var soundUri by remember { mutableStateOf(prefs.getString("sound_uri", null)?.let(Uri::parse)) }
    var soundName by remember { mutableStateOf(prefs.getString("sound_name", "Âm báo mặc định") ?: "Âm báo mặc định") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            soundUri = uri
            soundName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            } ?: "Âm thanh đã chọn"
            prefs.edit().putString("sound_uri", uri.toString()).putString("sound_name", soundName).apply()
        }
    }
    fun playAlert() {
        try {
            if (soundUri != null) {
                val player = MediaPlayer()
                player.setDataSource(context, soundUri!!)
                player.setOnCompletionListener { mp -> try { mp.release() } catch (_: Exception) { } }
                player.setOnErrorListener { mp, _, _ -> try { mp.release() } catch (_: Exception) { }; true }
                player.prepare()
                player.start()
            } else {
                val tone = ToneGenerator(AudioManager.STREAM_ALARM, 85)
                tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 1100L)
            }
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Không phát được âm thanh đã chọn", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val effectiveLimit = if (autoLimitEnabled && live.autoSpeedLimit > 0f) live.autoSpeedLimit else profileLimit
        val effectiveTolerance = profileTolerance
        Text("GIÁM SÁT TỐC ĐỘ", color = Lime, fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text("Theo dõi độc lập xe đạp, xe máy, ô tô con và xe tải bằng GPS", color = Color.LightGray, fontSize = 11.sp)
        Surface(color = Panel, shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TỐC ĐỘ HIỆN TẠI", color = Color.LightGray, fontSize = 11.sp, letterSpacing = 1.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(String.format(Locale.US, "%.1f", live.speed), color = if (live.recording && live.speed > effectiveLimit + effectiveTolerance) Color(0xFFFF665C) else Color.White, fontSize = 64.sp, fontWeight = FontWeight.Black)
                    Text(" km/h", color = Lime, modifier = Modifier.padding(bottom = 12.dp))
                }
                Text(if (!live.recording) "CHƯA BẬT GPS" else if (live.speed > effectiveLimit + effectiveTolerance) "CẢNH BÁO · VƯỢT NGƯỠNG" else "ĐANG THEO DÕI", color = if (live.recording && live.speed > effectiveLimit + effectiveTolerance) Color(0xFFFF665C) else Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("${if (autoLimitEnabled && live.autoSpeedLimit > 0f) "Giới hạn tự nhận diện" else "Giới hạn ${profileLabels.first { it.first == alertProfile }.second}"} ${effectiveLimit.toInt()} km/h · báo khi vượt ${(effectiveLimit + effectiveTolerance).toInt()} km/h", color = Color.LightGray, fontSize = 10.sp)
                if (autoLimitEnabled) {
                    Text(live.autoSpeedStatus, color = if (live.autoSpeedLimit > 0f) Lime else Color(0xFFFFC857), fontSize = 10.sp)
                    if (live.autoSpeedRoad.isNotBlank() && live.autoSpeedLimit > 0f) Text("${live.autoSpeedRoad} · dữ liệu OpenStreetMap", color = Color.LightGray, fontSize = 10.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (!live.recording) Button(onClick = {
                val activityName = when (alertProfile) {
                    "bicycle" -> "Đạp xe"
                    "motorcycle" -> "Xe máy"
                    "car" -> "Ô tô"
                    "large" -> "Xe tải"
                    else -> "Xe máy"
                }
                onStart(activityName)
            }, modifier = Modifier.weight(1f)) { Text("BẮT ĐẦU GPS") }
            else {
                OutlinedButton(onClick = { if (live.paused) onResumeRide() else onPauseRide() }, modifier = Modifier.weight(1f)) { Text(if (live.paused) "TIẾP TỤC" else "TẠM DỪNG") }
                Button(onClick = onStop, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9D3939))) { Text("KẾT THÚC") }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CÀI ĐẶT GIỚI HẠN", color = Lime, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Tự nhận diện theo đường", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Tra cứu thẻ maxspeed của OpenStreetMap khi GPS di chuyển", color = Color.Gray, fontSize = 10.sp)
                    }
                    Switch(checked = autoLimitEnabled, onCheckedChange = {
                        autoLimitEnabled = it
                        prefs.edit().putBoolean("auto_limit_enabled", it).apply()
                    })
                }
                if (autoLimitEnabled && live.autoSpeedLimit <= 0f) Text("Chưa có dữ liệu cho vị trí này. Ứng dụng tạm dùng giới hạn thủ công bên dưới.", color = Color(0xFFFFC857), fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tốc độ giới hạn", color = Color.White)
                    Text("${limit.toInt()} km/h", color = Lime, fontWeight = FontWeight.Bold)
                }
                Slider(value = limit, onValueChange = { limit = it }, onValueChangeFinished = { prefs.edit().putFloat("limit_kmh", limit).apply() }, valueRange = 20f..120f, steps = 19)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Độ trễ cảnh báo", color = Color.White)
                    Text("+${tolerance.toInt()} km/h", color = Lime, fontWeight = FontWeight.Bold)
                }
                Slider(value = tolerance, onValueChange = { tolerance = it }, onValueChangeFinished = { prefs.edit().putFloat("tolerance_kmh", tolerance).apply() }, valueRange = 0f..20f, steps = 3)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Cảnh báo vượt tốc", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Nhắc lại sau khi tốc độ giảm xuống dưới ngưỡng", color = Color.Gray, fontSize = 10.sp)
                    }
                    Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it; prefs.edit().putBoolean("alarm_enabled", it).apply() })
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CẢNH BÁO TỐC ĐỘ THEO PHƯƠNG TIỆN", color = Lime, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profileLabels.forEach { (key, label) ->
                        FilterChip(selected = alertProfile == key, onClick = {
                            alertProfile = key
                            selectedVehiclePrefs.edit().putString("vehicle_mode", profileLabels.first { it.first == key }.second).apply()
                            val default = when (key) {
                                "motorcycle" -> prefs.getFloat("limit_kmh", 50f).coerceIn(20f, 120f)
                                "car" -> 80f
                                "large" -> 60f
                                else -> 25f
                            }
                            profileLimit = trafficPrefs.getFloat("${key}_limit_kmh", default)
                            val defaultTolerance = if (key == "motorcycle") prefs.getFloat("tolerance_kmh", 5f).coerceIn(0f, 20f) else 5f
                            profileTolerance = trafficPrefs.getFloat("${key}_tolerance_kmh", defaultTolerance)
                            profileSpeedEnabled = trafficPrefs.getBoolean("${key}_speed_enabled", if (key == "motorcycle") prefs.getBoolean("alarm_enabled", true) else true)
                        }, label = { Text(label, fontSize = 10.sp) })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Giới hạn ${profileLabels.first { it.first == alertProfile }.second}", color = Color.White)
                    Text("${profileLimit.toInt()} km/h", color = Lime, fontWeight = FontWeight.Bold)
                }
                Slider(value = profileLimit, onValueChange = { profileLimit = it }, onValueChangeFinished = { trafficPrefs.edit().putFloat("${alertProfile}_limit_kmh", profileLimit).apply() }, valueRange = 10f..160f, steps = 29)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dung sai cảnh báo", color = Color.White)
                    Text("+${profileTolerance.toInt()} km/h", color = Lime)
                }
                Slider(value = profileTolerance, onValueChange = { profileTolerance = it }, onValueChangeFinished = { trafficPrefs.edit().putFloat("${alertProfile}_tolerance_kmh", profileTolerance).apply() }, valueRange = 0f..25f, steps = 4)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bật cảnh báo tốc độ", color = Color.White)
                    Switch(checked = profileSpeedEnabled, onCheckedChange = { profileSpeedEnabled = it; trafficPrefs.edit().putBoolean("${alertProfile}_speed_enabled", it).apply() })
                }
                HorizontalDivider(color = SportLine)
                Text("CAMERA · BIỂN BÁO · NGUY HIỂM", color = Lime, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Tra cứu cảnh báo OpenStreetMap", color = Color.White, fontSize = 12.sp); Switch(checked = mappedAlertsEnabled, onCheckedChange = { mappedAlertsEnabled = it; trafficPrefs.edit().putBoolean("mapped_alerts_enabled", it).apply() }) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Camera giám sát tốc độ", color = Color.White, fontSize = 12.sp); Switch(checked = cameraAlertsEnabled, onCheckedChange = { cameraAlertsEnabled = it; trafficPrefs.edit().putBoolean("camera_enabled", it).apply() }) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Biển báo / điểm giao thông", color = Color.White, fontSize = 12.sp); Switch(checked = signAlertsEnabled, onCheckedChange = { signAlertsEnabled = it; trafficPrefs.edit().putBoolean("sign_enabled", it).apply() }) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Khu vực nguy hiểm / giao cắt", color = Color.White, fontSize = 12.sp); Switch(checked = hazardAlertsEnabled, onCheckedChange = { hazardAlertsEnabled = it; trafficPrefs.edit().putBoolean("hazard_enabled", it).apply() }) }
                Text("Cảnh báo chỉ dựa trên đối tượng đã được cộng đồng gắn thẻ trong OpenStreetMap; dữ liệu có thể thiếu hoặc cũ và không nhận diện biển báo bằng camera điện thoại.", color = Color(0xFFFFC857), fontSize = 10.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ÂM THANH CẢNH BÁO", color = Lime, fontWeight = FontWeight.Bold)
                Text(soundName, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) { Text("CHỌN ÂM THANH") }
                    OutlinedButton(onClick = { playAlert() }, modifier = Modifier.weight(1f)) { Text("NGHE THỬ") }
                }
                if (soundUri != null) TextButton(onClick = { soundUri = null; soundName = "Âm báo mặc định"; prefs.edit().remove("sound_uri").putString("sound_name", soundName).apply() }) { Text("Dùng lại âm báo mặc định") }
                Text("Nên chọn âm thanh ngắn, dễ nhận biết. Hãy cài đặt khi xe đang dừng.", color = Color.Gray, fontSize = 10.sp)
            }
        }
        Text("Lưu ý: giới hạn tự động lấy từ dữ liệu OpenStreetMap (thẻ maxspeed), không phải nhận diện biển báo bằng camera. Nhiều tuyến đường chưa có dữ liệu hoặc có thể chưa cập nhật; khi thiếu dữ liệu ứng dụng dùng giới hạn thủ công. Luôn ưu tiên biển báo thực tế. GPS có thể sai số ở hầm và khu nhà cao tầng.", color = Color(0xFF9EADB5), fontSize = 10.sp)
    }
}

@Composable
private fun HeartRateZoneCard(hr: Int) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("ride_settings", Context.MODE_PRIVATE)
    val maxHr = prefs.getInt("max_hr", 190).coerceIn(120, 230)
    val percent = (hr.toFloat() / maxHr * 100f).coerceIn(0f, 100f)
    val zone = when {
        percent < 60 -> 1
        percent < 70 -> 2
        percent < 80 -> 3
        percent < 90 -> 4
        else -> 5
    }
    val zoneText = listOf("Phục hồi", "Nền aerobic", "Tempo", "Ngưỡng", "Cao") [zone - 1]
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("HR ZONE $zone · $zoneText", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("${percent.toInt()}% HRmax", color = Color.LightGray, fontSize = 10.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (1..5).forEach { z ->
                    Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(if (z <= zone) listOf(Color(0xFF61B36A), Color(0xFFB7F36B), Color(0xFFFFD54F), Color(0xFFFF9800), Color(0xFFE53935))[z-1] else Color.DarkGray))
                }
            }
            Text("HRmax thiết lập: $maxHr bpm · Zone tính theo phần trăm HRmax ước lượng/cài đặt", color = Color.Gray, fontSize = 9.sp)
        }
    }
}

@Composable
private fun WeatherRideCard(location: GeoPoint?) {
    var weather by remember { mutableStateOf("Chưa có vị trí GPS") }
    var details by remember { mutableStateOf("") }
    var safetyAlert by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(location?.latitude?.let { (it * 100).toInt() }, location?.longitude?.let { (it * 100).toInt() }) {
        if (location == null) { weather = "Chưa có vị trí GPS"; details = "Bắt đầu ride để xem thời tiết tại vị trí hiện tại"; safetyAlert = ""; return@LaunchedEffect }
        while (true) {
        loading = true
        try {
            val result = withContext(Dispatchers.IO) {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&current=temperature_2m,wind_speed_10m,wind_direction_10m,precipitation,weather_code&hourly=precipitation_probability&forecast_hours=12&timezone=auto")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }); conn.disconnect()
                val cur = json.getJSONObject("current")
                val temp = cur.optDouble("temperature_2m", Double.NaN)
                val wind = cur.optDouble("wind_speed_10m", Double.NaN)
                val dir = cur.optInt("wind_direction_10m", 0)
                val rain = cur.optDouble("precipitation", 0.0)
                val hourly = json.optJSONObject("hourly")?.optJSONArray("precipitation_probability")
                val rainChance = if (hourly != null && hourly.length() > 0) (0 until hourly.length()).maxOfOrNull { hourly.optInt(it, 0) } ?: 0 else 0
                val code = cur.optInt("weather_code", -1)
                val desc = when(code) { 0 -> "Trời quang"; 1,2 -> "Ít mây"; 3 -> "Nhiều mây"; 45,48 -> "Sương mù"; 51,53,55 -> "Mưa phùn"; 61,63,65 -> "Mưa"; 71,73,75 -> "Tuyết"; 80,81,82 -> "Mưa rào"; 95,96,99 -> "Dông"; else -> "Thời tiết hiện tại" }
                val direction = when ((dir / 45) % 8) { 0 -> "Bắc"; 1 -> "Đông Bắc"; 2 -> "Đông"; 3 -> "Đông Nam"; 4 -> "Nam"; 5 -> "Tây Nam"; 6 -> "Tây"; else -> "Tây Bắc" }
                val alert = when {
                    code in listOf(95, 96, 99) -> "CẢNH BÁO: Có dông · nên hoãn hoạt động ngoài trời và tìm nơi trú an toàn."
                    rain >= 2.0 || rainChance >= 70 -> "LƯU Ý: Khả năng mưa cao · mang áo mưa và kiểm tra điều kiện đường."
                    wind >= 40.0 -> "LƯU Ý: Gió mạnh · giảm tốc độ và cẩn thận ở đoạn trống."
                    else -> "Điều kiện hiện tại chưa ghi nhận ngưỡng cảnh báo của ứng dụng."
                }
                Triple("$desc · ${temp.toInt()}°C", "Gió ${wind.toInt()} km/h $direction · Mưa hiện tại ${String.format(Locale.US, "%.1f", rain)} mm · Xác suất mưa 12h ${rainChance}%", alert)
            }
            weather = result.first; details = result.second; safetyAlert = result.third
        } catch (_: Exception) { weather = "Không lấy được thời tiết"; details = "Kiểm tra kết nối mạng"; safetyAlert = "Không có dữ liệu thời tiết để đánh giá." }
        loading = false
        kotlinx.coroutines.delay(20 * 60 * 1000L)
        }
    }
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("THỜI TIẾT TẠI VỊ TRÍ RIDE", color = Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(if (loading) "Đang cập nhật…" else weather, color = Lime, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(details, color = Color.LightGray, fontSize = 10.sp)
                if (safetyAlert.isNotBlank()) Text(safetyAlert, color = if (safetyAlert.startsWith("CẢNH BÁO")) SportOrange else Color(0xFFFFD166), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("Nguồn Open-Meteo · nhắc nhở theo ngưỡng tham khảo, không phải cảnh báo khí tượng chính thức.", color = Color.Gray, fontSize = 8.sp)
            }
            Text("☁", color = Lime, fontSize = 24.sp)
        }
    }
}

private fun parseGpxRoute(context: Context, uri: Uri): List<GeoPoint> {
    val parser = Xml.newPullParser()
    context.contentResolver.openInputStream(uri)?.use { input ->
        parser.setInput(input, "UTF-8")
        val result = mutableListOf<GeoPoint>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "trkpt" || event == XmlPullParser.START_TAG && parser.name == "rtept") {
                val lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                val lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                if (lat != null && lon != null) result.add(GeoPoint(lat, lon))
            }
            event = parser.next()
        }
        return result
    }
    return emptyList()
}

@Composable
private fun RideScreen(live: LiveRide, onStart: (String) -> Unit, onStop: () -> Unit, onPauseRide: () -> Unit, onResumeRide: () -> Unit, onResetRide: (String) -> Unit) {
    var selectedActivity by remember { mutableStateOf("Đạp xe") }
    var restClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(live.paused, live.recording) {
        while (live.paused && live.recording) {
            restClockMillis = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    val activities = listOf("Đạp xe", "Xe máy", "Ô tô", "Xe tải", "Đi bộ", "Đi bộ đường dài", "Chạy bộ", "Chạy địa hình", "Đi bộ nhanh", "Tập luyện ngoài trời")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PHƯƠNG TIỆN / HÌNH THỨC HOẠT ĐỘNG", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activities.forEach { activity ->
                        FilterChip(selected = selectedActivity == activity, onClick = { selectedActivity = activity },
                            label = { Text(activity, fontSize = 11.sp) })
                    }
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TỐC ĐỘ HIỆN TẠI", color = Color.LightGray, fontSize = 11.sp, letterSpacing = 1.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(String.format(Locale.US, "%.1f", live.speed), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                    Text(" km/h", color = Lime, modifier = Modifier.padding(bottom = 11.dp))
                }
                Text(when { live.autoPaused -> "TỰ TẠM DỪNG · ĐỨNG YÊN"; live.paused -> "ĐANG TẠM DỪNG"; live.recording -> "ĐANG GHI HÀNH TRÌNH GPS"; else -> "SẴN SÀNG CHO CHUYẾN ĐI" }, color = if (live.recording) Lime else Color.LightGray, fontSize = 10.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("QUÃNG ĐƯỜNG", String.format(Locale.US, "%.2f", live.distance), "km", Modifier.weight(1f))
            MetricCard("THỜI GIAN", formatDuration(live.elapsed), "", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("THỜI GIAN HÀNH TRÌNH & THỐNG KÊ NGHỈ", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                val timeFormat = remember { SimpleDateFormat("HH:mm:ss · dd/MM/yyyy", Locale("vi", "VN")) }
                val restEntries = remember(live.restLog) {
                    runCatching {
                        val array = org.json.JSONArray(live.restLog)
                        (0 until array.length()).mapNotNull { index -> array.optJSONObject(index) }
                    }.getOrDefault(emptyList())
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("BẮT ĐẦU", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(if (live.rideStartWallTime > 0L) timeFormat.format(Date(live.rideStartWallTime)) else "Chưa bắt đầu", color = Color.White, fontSize = 11.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("KẾT THÚC", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(if (live.rideEndWallTime > 0L) timeFormat.format(Date(live.rideEndWallTime)) else if (live.recording) "Đang thực hiện" else "—", color = Color.White, fontSize = 11.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard("TỔNG THỜI GIAN NGHỈ", formatDuration((live.totalRestMs + if (live.paused && live.activeBreakStartWallTime > 0L) (restClockMillis - live.activeBreakStartWallTime).coerceAtLeast(0L) else 0L) / 1000L), "", Modifier.weight(1f))
                    MetricCard("SỐ LẦN NGHỈ", (restEntries.size + if (live.paused && live.recording) 1 else 0).toString(), "lần", Modifier.weight(1f))
                }
                if (live.paused && live.recording) {
                    val currentRestMs = (restClockMillis - live.activeBreakStartWallTime).coerceAtLeast(0L)
                    Text("ĐANG NGHỈ: ${formatDuration(currentRestMs / 1000L)}", color = SportOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (restEntries.isNotEmpty()) {
                    Text("CHI TIẾT TỪNG LẦN NGHỈ", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    restEntries.forEachIndexed { index, entry ->
                        val start = entry.optLong("start", 0L)
                        val end = entry.optLong("end", 0L)
                        val minutes = entry.optLong("duration_ms", 0L) / 60000.0
                        val afterKm = entry.optDouble("distance_after_km", 0.0)
                        Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Lần ${index + 1} · ${String.format(Locale.getDefault(), "%.1f phút", minutes)}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            Text("${if (start > 0L) timeFormat.format(Date(start)) else "—"} → ${if (end > 0L) timeFormat.format(Date(end)) else "—"}", color = Color.LightGray, fontSize = 9.sp)
                            Text("Quãng đường đi được sau lần nghỉ: ${String.format(Locale.US, "%.2f km", afterKm)}", color = Lime, fontSize = 10.sp)
                        }
                        if (index != restEntries.lastIndex) HorizontalDivider(color = SportLine)
                    }
                } else {
                    Text("Chưa ghi nhận lần nghỉ nào. Dữ liệu sẽ được cập nhật khi bạn tạm dừng và tiếp tục chuyến đi.", color = Color.Gray, fontSize = 9.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("TỐC ĐỘ TB", String.format(Locale.US, "%.1f", live.avgSpeed), "km/h", Modifier.weight(1f))
            MetricCard("TỐC ĐỘ TỐI ĐA", String.format(Locale.US, "%.1f", live.maxSpeed), "km/h", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("ĐỘ CAO TĂNG", String.format(Locale.US, "%.0f", live.elevation), "m", Modifier.weight(1f))
            MetricCard("GPS TRACK", if (live.recording) "ON" else "OFF", "", Modifier.weight(1f))
        }
        val dashboardPrefs = LocalContext.current.getSharedPreferences("ride_settings", Context.MODE_PRIVATE)
        if (dashboardPrefs.getBoolean("show_cadence", true) || dashboardPrefs.getBoolean("show_hr", true)) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (dashboardPrefs.getBoolean("show_cadence", true)) MetricCard("CADENCE", live.cadence?.toString() ?: "—", "rpm", Modifier.weight(1f))
                if (dashboardPrefs.getBoolean("show_hr", true)) MetricCard("NHỊP TIM", live.heartRate?.toString() ?: "—", "bpm", Modifier.weight(1f))
            }
        }
        if (dashboardPrefs.getBoolean("show_hr", true)) live.heartRate?.let { hr -> HeartRateZoneCard(hr) }
        if (dashboardPrefs.getBoolean("show_weather", true)) WeatherRideCard(live.points.lastOrNull())
        var clockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) { while (true) { clockMillis = System.currentTimeMillis(); kotlinx.coroutines.delay(1000L) } }
        val heading = live.points.takeLast(2).let { if (it.size == 2) headingDegrees(it[0], it[1]) else null }
        if (dashboardPrefs.getBoolean("show_clock", true) || dashboardPrefs.getBoolean("show_heading", true)) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (dashboardPrefs.getBoolean("show_clock", true)) MetricCard("ĐỒNG HỒ", SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(clockMillis)), "", Modifier.weight(1f))
                if (dashboardPrefs.getBoolean("show_heading", true)) MetricCard("HƯỚNG", heading?.let { "${headingLabel(it)} · ${it.toInt()}°" } ?: "—", "", Modifier.weight(1f))
            }
        }
        // Performance analytics are additive: the original live dashboard and map remain unchanged.
        val analyticsContext = LocalContext.current
        val analyticsDb = remember(analyticsContext) { RideDatabase(analyticsContext) }
        var analyticsPoints by remember { mutableStateOf<List<RideDatabase.TrackPoint>>(emptyList()) }
        var recentRides by remember { mutableStateOf<List<RideDatabase.Ride>>(emptyList()) }
        var showAllHistory by remember { mutableStateOf(false) }
        LaunchedEffect(live.rideId, live.recording, (live.distance * 4.0).toInt()) {
            if (live.rideId > 0L) {
                kotlinx.coroutines.delay(250L)
                analyticsPoints = withContext(Dispatchers.IO) { runCatching { analyticsDb.getTrackPoints(live.rideId) }.getOrDefault(emptyList()) }
            }
        }
        LaunchedEffect(live.rideId, live.recording) {
            recentRides = withContext(Dispatchers.IO) { runCatching { analyticsDb.listRides().take(20) }.getOrDefault(emptyList()) }
        }
        val wallDurationSeconds = if (live.rideStartWallTime > 0L)
            (((if (live.rideEndWallTime > 0L) live.rideEndWallTime else System.currentTimeMillis()) - live.rideStartWallTime) / 1000L).coerceAtLeast(0L) else 0L
        val restDurationSeconds = (live.totalRestMs + if (live.paused && live.activeBreakStartWallTime > 0L) (restClockMillis - live.activeBreakStartWallTime).coerceAtLeast(0L) else 0L) / 1000L
        val splitRows = remember(analyticsPoints) { buildSportSplits(analyticsPoints) }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("PHÂN TÍCH HIỆU SUẤT", color = Lime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricCard("TỔNG THỜI GIAN", formatDuration(wallDurationSeconds), "", Modifier.weight(1f))
                    MetricCard("THỜI GIAN VẬN ĐỘNG", formatDuration(live.movingSeconds), "", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricCard("THỜI GIAN NGHỈ", formatDuration(restDurationSeconds), "", Modifier.weight(1f))
                    MetricCard("TỶ LỆ NGHỈ", if (wallDurationSeconds > 0L) String.format(Locale.US, "%.1f", restDurationSeconds * 100.0 / wallDurationSeconds) else "0.0", "%", Modifier.weight(1f))
                }
                Text("Tốc độ trung bình khi di chuyển: ${String.format(Locale.US, "%.1f", live.avgSpeed)} km/h", color = Color.White, fontSize = 11.sp)
                Text("Tổng leo cao: ${String.format(Locale.US, "%.0f", live.elevation)} m · Tốc độ tối đa: ${String.format(Locale.US, "%.1f", live.maxSpeed)} km/h", color = Color.LightGray, fontSize = 10.sp)
                HorizontalDivider(color = SportLine)
                Text("BIỂU ĐỒ TỐC ĐỘ GPS", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                if (analyticsPoints.size >= 2) {
                    val samples = analyticsPoints.takeLast(90).map { (it.speedMps * 3.6).coerceAtLeast(0.0) }
                    val peak = (samples.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                    Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                        samples.forEach { value ->
                            Box(Modifier.weight(1f).fillMaxHeight(value.div(peak).toFloat().coerceIn(0.04f, 1f)).clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)).background(if (value > live.avgSpeed * 1.5) SportOrange else Lime))
                        }
                    }
                    Text("Mẫu GPS gần nhất · đơn vị km/h · biểu đồ chỉ phản ánh dữ liệu GPS đã ghi", color = Color.Gray, fontSize = 9.sp)
                } else Text("Biểu đồ sẽ xuất hiện khi có ít nhất 2 điểm GPS hợp lệ.", color = Color.Gray, fontSize = 9.sp)
                HorizontalDivider(color = SportLine)
                Text("THÀNH TÍCH TỪNG CHẶNG 1 KM", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                if (splitRows.isNotEmpty()) {
                    splitRows.takeLast(10).forEach { split ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (split.isPartial) "Đoạn hiện tại · ${String.format(Locale.US, "%.2f km", split.distanceKm)}" else "Chặng ${split.index} · 1,00 km", color = Color.White, fontSize = 10.sp)
                            Text("${formatDuration(split.durationSeconds)} · ${String.format(Locale.US, "%.1f km/h", split.avgSpeedKmh)}", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else Text("Chưa đủ dữ liệu GPS để tính thành tích từng chặng.", color = Color.Gray, fontSize = 9.sp)
                Text("Nhịp tim và cadence tiếp tục lấy từ cảm biến đã kết nối; calories chưa hiển thị khi chưa có dữ liệu cá nhân/cảm biến đủ tin cậy.", color = Color.Gray, fontSize = 9.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LỊCH SỬ & BÁO CÁO CHUYẾN ĐI", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    TextButton(onClick = { showAllHistory = !showAllHistory }) { Text(if (showAllHistory) "THU GỌN" else "XEM TẤT CẢ", color = Lime, fontSize = 9.sp) }
                }
                val historyRows = if (showAllHistory) recentRides else recentRides.take(3)
                if (historyRows.isEmpty()) Text("Các chuyến đi đã kết thúc sẽ tự động xuất hiện tại đây.", color = Color.Gray, fontSize = 9.sp)
                historyRows.forEach { ride ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${ride.name} · ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")).format(Date(ride.startedAt))}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
                        Text("${String.format(Locale.US, "%.2f km", ride.distanceM / 1000.0)} · vận động ${formatDuration(ride.movingSeconds)} · TB ${String.format(Locale.US, "%.1f km/h", ride.avgSpeedKmh)} · tối đa ${String.format(Locale.US, "%.1f km/h", ride.maxSpeedKmh)} · leo ${ride.elevationGainM.toInt()} m", color = Color.LightGray, fontSize = 9.sp)
                    }
                    if (ride != historyRows.last()) HorizontalDivider(color = SportLine)
                }
            }
        }
        var mapExpanded by remember { mutableStateOf(true) }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { mapExpanded = !mapExpanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("BẢN ĐỒ HÀNH TRÌNH · OPENSTREETMAP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            IconButton(onClick = { mapExpanded = !mapExpanded }) {
                Icon(if (mapExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (mapExpanded) "Thu gọn bản đồ" else "Mở bản đồ", tint = Lime)
            }
        }
        val homeMapContext = LocalContext.current
        val homeMapPrefs = remember(homeMapContext) { homeMapContext.getSharedPreferences("ride_map_settings", Context.MODE_PRIVATE) }
        var homeMapLayer by remember { mutableStateOf(homeMapPrefs.getString("map_layer", "OSM") ?: "OSM") }
        var offlineMap by remember { mutableStateOf(homeMapPrefs.getBoolean("offline_mode", false)) }
        if (mapExpanded) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("OSM" to "Đường phố", "CYCLE" to "Xe đạp", "TERRAIN" to "Địa hình", "SATELLITE" to "Vệ tinh", "HOT" to "HOT").forEach { (key, label) ->
                    FilterChip(selected = homeMapLayer == key, onClick = {
                        homeMapLayer = key
                        homeMapPrefs.edit().putString("map_layer", key).apply()
                    }, label = { Text(label, fontSize = 9.sp) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    offlineMap = !offlineMap
                    homeMapPrefs.edit().putBoolean("offline_mode", offlineMap).apply()
                }) {
                    Text(if (offlineMap) "OFFLINE: BẬT · CHỈ DÙNG BẢN ĐỒ ĐÃ LƯU" else "ONLINE: BẬT · TẢI BẢN ĐỒ QUA MẠNG", color = Lime, fontSize = 10.sp)
                }
            }
            OSMRouteMap(live.points, Modifier.fillMaxWidth().height(340.dp)
                .clip(RoundedCornerShape(16.dp)).background(Ink), offlineMode = offlineMap, mapLayer = homeMapLayer,
                locationPermissionGranted = !live.recording)
            Text("Lớp bản đồ được đồng bộ với màn hình Điều hướng. Offline dùng MBTiles đã nhập và bộ nhớ tile; tải vùng trực tiếp chưa khả dụng.", color = Color.LightGray, fontSize = 9.sp)
        }
        if (!live.recording) {
            Button(onClick = { onStart(selectedActivity) }, modifier = Modifier.fillMaxWidth().height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(16.dp)) {
                Text("BẮT ĐẦU ${selectedActivity.uppercase(Locale.getDefault())}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (live.paused) onResumeRide() else onPauseRide() }, modifier = Modifier.weight(1f).height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(14.dp)) {
                    Icon(if (live.paused) Icons.Default.PlayArrow else Icons.Default.Pause, null, tint = Ink)
                    Spacer(Modifier.width(4.dp)); Text(if (live.paused) "TIẾP TỤC" else "TẠM DỪNG", color = Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                if (selectedActivity == "Đạp xe") {
                    OutlinedButton(onClick = { showResetConfirm = true }, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(14.dp)) {
                        Text("RESET", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
                Button(onClick = onStop, modifier = Modifier.weight(1f).height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB94B4B)), shape = RoundedCornerShape(14.dp)) {
                    Text("KẾT THÚC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
    if (showResetConfirm) {
        AlertDialog(onDismissRequest = { showResetConfirm = false }, title = { Text("Bắt đầu lại buổi đạp xe?") },
            text = { Text("Buổi hiện tại sẽ được lưu vào lịch sử, sau đó bộ đếm và GPS bắt đầu lại từ 0.") },
            confirmButton = { TextButton(onClick = { showResetConfirm = false; onResetRide(selectedActivity) }) { Text("RESET TỪ ĐẦU", color = Lime) } },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("HỦY") } })
    }
}


private data class SportSplit(val index: Int, val distanceKm: Double, val durationSeconds: Long, val avgSpeedKmh: Double, val isPartial: Boolean)

private fun buildSportSplits(points: List<RideDatabase.TrackPoint>): List<SportSplit> {
    if (points.size < 2) return emptyList()
    val result = mutableListOf<SportSplit>()
    var segmentMeters = 0.0
    var segmentStartTime = points.first().timestamp
    var segmentEndTime = segmentStartTime
    var segmentIndex = 1
    var previous = points.first()
    for (point in points.drop(1)) {
        val distance = FloatArray(1)
        android.location.Location.distanceBetween(previous.latitude, previous.longitude, point.latitude, point.longitude, distance)
        val delta = distance[0].toDouble().takeIf { it.isFinite() && it in 0.5..100.0 } ?: 0.0
        segmentMeters += delta; segmentEndTime = point.timestamp
        if (segmentMeters >= 1000.0) {
            val duration = ((segmentEndTime - segmentStartTime) / 1000L).coerceAtLeast(1L)
            result += SportSplit(segmentIndex++, 1.0, duration, 3600.0 / duration, false)
            segmentMeters -= 1000.0
            segmentStartTime = segmentEndTime
        }
        previous = point
    }
    if (segmentMeters >= 100.0) {
        val duration = ((segmentEndTime - segmentStartTime) / 1000L).coerceAtLeast(1L)
        result += SportSplit(segmentIndex, segmentMeters / 1000.0, duration, (segmentMeters / 1000.0) * 3600.0 / duration, true)
    }
    return result
}

private fun createRideTileSource(layer: String): ITileSource {
    // Respect provider attribution, rate limits and terms of use.
    return when (layer) {
        "CYCLE" -> XYTileSource("CyclOSM-HTTPS", 0, 19, 256, ".png",
            arrayOf("https://tile-cyclosm.openstreetmap.fr/cyclosm/"))
        "TERRAIN" -> XYTileSource("OpenTopoMap-HTTPS", 0, 17, 256, ".png",
            arrayOf("https://a.tile.opentopomap.org/", "https://b.tile.opentopomap.org/", "https://c.tile.opentopomap.org/"))
        "SATELLITE" -> object : OnlineTileSourceBase(
            "Esri-World-Imagery", 0, 19, 256, ".jpg",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")
        ) {
            // ArcGIS REST tile path is /{level}/{row}/{column}, unlike XYZ /z/x/y.
            override fun getTileURLString(pMapTileIndex: Long): String =
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/" +
                    "${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}"
        }
        "HOT" -> XYTileSource("OSM-HOT-HTTPS", 0, 19, 256, ".png",
            arrayOf("https://a.tile.openstreetmap.fr/hot/", "https://b.tile.openstreetmap.fr/hot/", "https://c.tile.openstreetmap.fr/hot/"))
        // Always use HTTPS: TileSourceFactory.MAPNIK may resolve to HTTP on
        // some osmdroid builds, which Android blocks (leaving a black tile canvas).
        else -> XYTileSource("OpenStreetMap-HTTPS", 0, 19, 256, ".png",
            arrayOf("https://a.tile.openstreetmap.org/", "https://b.tile.openstreetmap.org/", "https://c.tile.openstreetmap.org/"))
    }
}

@Composable
private fun OSMRouteMap(
    points: List<GeoPoint>,
    modifier: Modifier = Modifier,
    offlineMode: Boolean = false,
    routePoints: List<GeoPoint> = emptyList(),
    mapLayer: String = "OSM",
    locationPermissionGranted: Boolean? = null,
    focusLocation: GeoPoint? = null,
    focusToken: Int = 0
) {
    var mapView by remember { mutableStateOf<MapView?>(null) }
    // Non-snapshot holders avoid triggering recomposition from AndroidView.update.
    val lastAppliedFocusToken = remember { intArrayOf(-1) }
    val lastRouteBoundsHash = remember { intArrayOf(Int.MIN_VALUE) }
    val lastTrackCenter = remember { arrayOfNulls<String>(1) }
    AndroidView(modifier = modifier, factory = { ctx ->
        // Configure osmdroid's persistent cache and identify this app to the tile server.
        Configuration.getInstance().apply {
            load(ctx, ctx.getSharedPreferences("${ctx.packageName}_preferences", Context.MODE_PRIVATE))
            // Set the identifiable UA after load(): load() can overwrite the value.
            userAgentValue = "VutaRide/${BuildConfig.VERSION_NAME} (Android; ${ctx.packageName})"
            val cacheRoot = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "osmdroid")
            val tileCache = File(cacheRoot, "tiles")
            cacheRoot.mkdirs()
            tileCache.mkdirs()
            osmdroidBasePath = cacheRoot
            osmdroidTileCache = tileCache
            tileDownloadThreads = 2
            // OSM standard tile policy: keep concurrency low and reuse disk cache.
            tileFileSystemCacheMaxBytes = 256L * 1024L * 1024L
            tileFileSystemCacheTrimBytes = 192L * 1024L * 1024L
        }
        MapView(ctx).apply {
            mapView = this
            // MAPNIK's legacy source may resolve to HTTP on some osmdroid versions.
            // Android blocks cleartext traffic in this app, so use the official HTTPS endpoint.
            setTileSource(createRideTileSource(mapLayer))
            tag = mapLayer
            setUseDataConnection(true)
            setTilesScaledToDpi(false)
            setBackgroundColor(android.graphics.Color.rgb(27, 41, 51))
            setMultiTouchControls(true)
            // Keep the map north-up; GPS course is shown by the location overlay,
            // not by rotating the entire map canvas.
            mapOrientation = 0f
            setBuiltInZoomControls(true)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(12.5)
            controller.setCenter(GeoPoint(10.7769, 106.7009))
            onResume()
        }
    }, update = { map ->
        // Keep a stable north-up orientation even after lifecycle restoration.
        map.mapOrientation = 0f
        // Switch among street, cycling, terrain, satellite and HOT layers.
        if (map.tag != mapLayer) {
            map.setTileSource(createRideTileSource(mapLayer))
            map.tag = mapLayer
            map.invalidate()
            map.postInvalidate()
        }
        // Keep tile networking enabled unless the rider explicitly chooses offline mode.
        map.setUseDataConnection(!offlineMode)
        map.overlays.removeAll { it is Polyline }
        val hasLocationPermission = locationPermissionGranted ?: (
            ContextCompat.checkSelfPermission(map.context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(map.context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
        val locationOverlay = map.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()
        if (hasLocationPermission && locationOverlay == null) {
            val locationProvider = GpsMyLocationProvider(map.context).apply {
                // A network fix can locate the rider sooner while GPS warms up.
                addLocationSource(LocationManager.NETWORK_PROVIDER)
            }
            MyLocationNewOverlay(locationProvider, map).also { overlay ->
                map.overlays.add(overlay)
                overlay.enableMyLocation()
                overlay.runOnFirstFix {
                    map.post {
                        // Center once on the first real fix; do not keep forcing
                        // the camera after the rider manually pans the map.
                        overlay.myLocation?.let { fix ->
                            map.controller.animateTo(fix)
                            map.controller.setZoom(16.0)
                        }
                        map.invalidate()
                    }
                }
            }
        }
        if (points.isNotEmpty()) {
            val line = Polyline().apply { setPoints(points); outlinePaint.color = android.graphics.Color.rgb(183, 243, 107); outlinePaint.strokeWidth = 9f }
            map.overlays.add(line)
        }
        if (routePoints.isNotEmpty()) {
            val routeLine = Polyline().apply { setPoints(routePoints); outlinePaint.color = android.graphics.Color.rgb(70, 170, 255); outlinePaint.strokeWidth = 11f }
            map.overlays.add(routeLine)
            val routeHash = routePoints.hashCode()
            if (routeHash != lastRouteBoundsHash[0]) {
                map.zoomToBoundingBox(BoundingBox.fromGeoPoints(routePoints), true, 48)
                lastRouteBoundsHash[0] = routeHash
            }
        } else if (points.isNotEmpty()) {
            val latest = points.last()
            val latestKey = "${latest.latitude},${latest.longitude}"
            if (latestKey != lastTrackCenter[0]) {
                map.controller.setZoom(if (points.size > 1) 15.0 else 16.0)
                map.controller.setCenter(latest)
                lastTrackCenter[0] = latestKey
            }
        }
        map.overlays.filterIsInstance<MyLocationNewOverlay>().firstOrNull()?.let { overlay ->
            map.overlays.remove(overlay)
            map.overlays.add(overlay)
        }
        // Recenter only on the first available fix or an explicit user request.
        // Regular GPS updates must not fight manual map panning.
        if (focusLocation != null && focusToken != lastAppliedFocusToken[0]) {
            map.controller.animateTo(focusLocation)
            map.controller.setZoom(16.0)
            lastAppliedFocusToken[0] = focusToken
        }
        map.invalidate()
    })
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); mapView?.onPause(); mapView?.onDetach() }
    }
}

private fun rideCategory(name: String): String {
    val n = name.lowercase(Locale.ROOT)
    return when {
        n.contains("xe tải") || n.contains("xe tai") || n.contains("truck") -> "Xe tải"
        n.contains("ô tô") || n.contains("oto") || n.contains("ôto") || n.contains("car") -> "Ô tô"
        n.contains("xe máy") || n.contains("xe may") || n.contains("motor") || n.contains("moto") -> "Xe máy"
        n.contains("đạp xe") || n.contains("xe đạp") || n.contains("cycling") || n.contains("bicycle") || n.contains("bike") -> "Xe đạp"
        else -> "Khác" // walking/running/other activities are not cycling workouts
    }
}

@Composable
private fun RideHistoryScreen() {
    val context = LocalContext.current
    val db = remember { RideDatabase(context) }
    var rides by remember { mutableStateOf(db.listRides()) }
    var selectedTab by remember { mutableStateOf("Tổng hợp") }
    var selected by remember { mutableStateOf<RideDatabase.Ride?>(null) }
    var selectedPoints by remember { mutableStateOf(emptyList<RideDatabase.TrackPoint>()) }
    var editName by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteAll by remember { mutableStateOf(false) }
    val tabs = listOf("Tổng hợp", "Xe đạp", "Xe máy", "Ô tô", "Xe tải")
    val filteredRides = if (selectedTab == "Tổng hợp") rides else rides.filter { rideCategory(it.name) == selectedTab }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (selected == null) "LỊCH SỬ HÀNH TRÌNH" else "CHI TIẾT HÀNH TRÌNH", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selected = null; selectedTab = "Tổng hợp"; rides = db.listRides() }) { Text("RESET LỌC", color = Lime) }
                TextButton(onClick = { rides = db.listRides() }) { Text("LÀM MỚI", color = Lime) }
            }
        }
        if (selected == null) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEach { tab ->
                    FilterChip(selected = selectedTab == tab, onClick = { selectedTab = tab }, label = { Text(tab, fontSize = 11.sp) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { deleteAll = false; showDeleteDialog = true }, enabled = filteredRides.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Text(if (selectedTab == "Tổng hợp") "XÓA LỊCH SỬ" else "XÓA TAB NÀY", color = Color(0xFFFF8A80), fontSize = 10.sp)
                }
                OutlinedButton(onClick = { deleteAll = true; showDeleteDialog = true }, enabled = rides.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Text("XÓA TOÀN BỘ", color = Color(0xFFFF8A80), fontSize = 10.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${filteredRides.size} chuyến", color = Color.LightGray, fontSize = 11.sp)
                Text("${String.format(Locale.US, "%.1f", filteredRides.sumOf { it.distanceM } / 1000.0)} km", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (selected != null) {
            val ride = selected!!
            Text(ride.name, color = Color.White, fontWeight = FontWeight.Bold)
            val historyMapLayer = remember { context.getSharedPreferences("ride_map_settings", Context.MODE_PRIVATE).getString("map_layer", "OSM") ?: "OSM" }
            OSMRouteMap(selectedPoints.map { GeoPoint(it.latitude, it.longitude) }, Modifier.fillMaxWidth().height(250.dp), mapLayer = historyMapLayer)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("QUÃNG ĐƯỜNG", String.format(Locale.US, "%.2f", ride.distanceM / 1000), "km", Modifier.weight(1f))
                MetricCard("TỐC ĐỘ TB", String.format(Locale.US, "%.1f", ride.avgSpeedKmh), "km/h", Modifier.weight(1f))
            }
            Text("BIỂU ĐỒ TỐC ĐỘ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            SpeedGraph(selectedPoints.map { (it.speedMps * 3.6).toFloat() }, Modifier.fillMaxWidth().height(110.dp))
            Text("${selectedPoints.size} điểm GPS · Tối đa ${String.format(Locale.US, "%.1f", ride.maxSpeedKmh)} km/h · Leo cao ${ride.elevationGainM.toInt()} m", color = Color.LightGray, fontSize = 11.sp)
            if (!ride.gpxPath.isNullOrBlank()) {
                Text("GPX: ${File(ride.gpxPath).name}", color = Lime, fontSize = 11.sp)
                OutlinedButton(onClick = {
                    try {
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", File(ride.gpxPath))
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "application/gpx+xml"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }, "Xuất hành trình GPX"))
                    } catch (_: Exception) { android.widget.Toast.makeText(context, "Không thể chia sẻ tệp GPX", android.widget.Toast.LENGTH_LONG).show() }
                }) { Text("CHIA SẺ / XUẤT GPX") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editName = ride.name; showRenameDialog = true }) { Text("Đổi tên") }
                OutlinedButton(onClick = { db.deleteRide(ride.id); rides = db.listRides(); selected = null },) { Text("Xóa chuyến đi", color = Color(0xFFFF8A80)) }
            }
            if (showRenameDialog) {
                AlertDialog(onDismissRequest = { showRenameDialog = false }, title = { Text("Đổi tên chuyến đi") },
                    text = { OutlinedTextField(value = editName, onValueChange = { editName = it.take(80) }, label = { Text("Tên chuyến đi") }, singleLine = true) },
                    confirmButton = { TextButton(onClick = {
                        val newName = editName.trim()
                        if (newName.isNotEmpty()) { db.renameRide(ride.id, newName); selected = db.listRides().firstOrNull { it.id == ride.id }; rides = db.listRides() }
                        showRenameDialog = false
                    }) { Text("LƯU", color = Lime) } },
                    dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("HỦY") } })
            }
        } else if (filteredRides.isEmpty()) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, null, tint = Lime, modifier = Modifier.size(38.dp))
                    Text("Chưa có lịch sử ${if (selectedTab == "Tổng hợp") "hành trình" else selectedTab}", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Các chuyến đã kết thúc sẽ xuất hiện tại đây.", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(filteredRides, key = { it.id }) { ride ->
                    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(ride.name, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(rideCategory(ride.name), color = Lime, fontSize = 10.sp)
                                }
                                Text(SimpleDateFormat("dd/MM HH:mm", Locale("vi", "VN")).format(Date(ride.startedAt)), color = Color.LightGray, fontSize = 10.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                HistoryValue("Quãng đường", String.format(Locale.US, "%.2f km", ride.distanceM / 1000))
                                HistoryValue("Tốc độ TB", String.format(Locale.US, "%.1f km/h", ride.avgSpeedKmh))
                                HistoryValue("Tối đa", String.format(Locale.US, "%.1f km/h", ride.maxSpeedKmh))
                            }
                            TextButton(onClick = { selected = ride; selectedPoints = db.getTrackPoints(ride.id) }) { Text("Xem bản đồ & chi tiết  →", color = Lime) }
                        }
                    }
                }
            }
        }
    }
    if (showDeleteDialog) {
        val targetCount = if (deleteAll) rides.size else filteredRides.size
        AlertDialog(onDismissRequest = { showDeleteDialog = false }, title = { Text(if (deleteAll) "Xóa toàn bộ lịch sử?" else "Xóa lịch sử ${selectedTab.lowercase(Locale.ROOT)}?") },
            text = { Text("Sẽ xóa $targetCount chuyến và các điểm GPS liên quan. Thao tác này không thể hoàn tác.") },
            confirmButton = { TextButton(onClick = {
                val targets = if (deleteAll) rides else filteredRides
                targets.forEach { db.deleteRide(it.id) }
                rides = db.listRides(); selected = null; showDeleteDialog = false
            }) { Text("XÓA", color = Color(0xFFFF8A80)) } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("HỦY") } })
    }
}

private data class DeviceAudio(val uri: Uri, val title: String, val artist: String)

private fun loadDeviceAudio(context: Context): List<DeviceAudio> {
    val result = mutableListOf<DeviceAudio>()
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    try {
        context.contentResolver.query(collection, projection, selection, null, sort)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Bài hát không tên"
                val artist = cursor.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Nghệ sĩ không rõ"
                result += DeviceAudio(ContentUris.withAppendedId(collection, id), title, artist)
            }
        }
    } catch (_: SecurityException) { }
    return result
}

@Composable
private fun MusicScreen() {
    // Allow the entire Music tab to scroll vertically, matching SafetyScreen.
    val context = LocalContext.current
    var selectedName by remember { mutableStateOf("Chưa chọn bài hát") }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var meterTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { meterTick = VutaAudioMeter.sequence; delay(90) } }
    var appVolume by remember { mutableFloatStateOf(0.5f) }
    var audioPreset by remember { mutableStateOf(MusicPlaybackService.PRESET_BALANCED) }
    var wideEnabled by remember { mutableStateOf(false) }
    var reverbEnabled by remember { mutableStateOf(false) }
    var eqBandCount by remember { mutableIntStateOf(10) }
    var eqGains by remember { mutableStateOf(FloatArray(31)) }
    var crystalizerEnabled by remember { mutableStateOf(false) }
    var agcEnabled by remember { mutableStateOf(false) }
    var dspPreamp by remember { mutableFloatStateOf(0f) }
    var xBassEnabled by remember { mutableStateOf(false) }
    var xBassAmount by remember { mutableFloatStateOf(0f) }
    var paramFreq by remember { mutableStateOf(floatArrayOf(80f, 250f, 1000f, 4000f, 10000f)) }
    var paramGain by remember { mutableStateOf(FloatArray(5)) }
    var paramQ by remember { mutableStateOf(floatArrayOf(0.8f, 1f, 1f, 1f, 0.8f)) }
    var djWidth by remember { mutableFloatStateOf(1f) }
    var djDynamicBass by remember { mutableFloatStateOf(0f) }
    var djFadeMs by remember { mutableIntStateOf(0) }
    val eqFreqs31 = listOf("20", "25", "31.5", "40", "50", "63", "80", "100", "125", "160", "200", "250", "315", "400", "500", "630", "800", "1k", "1.25k", "1.6k", "2k", "2.5k", "3.15k", "4k", "5k", "6.3k", "8k", "10k", "12.5k", "16k", "20k")
    val eqIndices10 = listOf(2, 5, 8, 11, 14, 17, 20, 23, 26, 29)
    val eqIndices20 = listOf(2, 3, 5, 7, 8, 10, 12, 14, 16, 17, 18, 20, 21, 23, 24, 26, 27, 28, 29, 30)
    fun sendDsp() {
        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_UPDATE_DSP)
            .putExtra(MusicPlaybackService.EXTRA_EQ, eqGains)
            .putExtra(MusicPlaybackService.EXTRA_BANDS, eqBandCount)
            .putExtra(MusicPlaybackService.EXTRA_CRYSTAL, crystalizerEnabled)
            .putExtra(MusicPlaybackService.EXTRA_AGC, agcEnabled)
            .putExtra(MusicPlaybackService.EXTRA_PREAMP, dspPreamp)
            .putExtra(MusicPlaybackService.EXTRA_XBASS, xBassEnabled)
            .putExtra(MusicPlaybackService.EXTRA_XBASS_DB, xBassAmount)
            .putExtra(MusicPlaybackService.EXTRA_PARAM_FREQ, paramFreq)
            .putExtra(MusicPlaybackService.EXTRA_PARAM_GAIN, paramGain)
            .putExtra(MusicPlaybackService.EXTRA_PARAM_Q, paramQ))
    }
    var audioItems by remember { mutableStateOf(emptyList<DeviceAudio>()) }
    var detailAudio by remember { mutableStateOf<DeviceAudio?>(null) }
    var permissionGranted by remember {
        mutableStateOf(if (Build.VERSION.SDK_INT >= 33)
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED)
    }
    val audioPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) audioItems = loadDeviceAudio(context)
    }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri -> try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { } }
            val names = uris.mapIndexed { i, uri -> uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Bài ${i + 1}" }
            audioItems = uris.mapIndexed { i, uri -> DeviceAudio(uri, names[i], "Tệp đã chọn") }
            selectedIndex = 0
            selectedName = names.firstOrNull() ?: "Danh sách phát"
            ContextCompat.startForegroundService(context, Intent(context, MusicPlaybackService::class.java).apply {
                action = MusicPlaybackService.ACTION_PLAYLIST
                putStringArrayListExtra("uris", ArrayList(uris.map { it.toString() }))
                putStringArrayListExtra("titles", ArrayList(names))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
            playing = true
        }
    }
    fun startLibraryAt(index: Int) {
        if (audioItems.isEmpty()) return
        val safeIndex = ((index % audioItems.size) + audioItems.size) % audioItems.size
        selectedIndex = safeIndex
        selectedName = audioItems[safeIndex].title
        ContextCompat.startForegroundService(context, Intent(context, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_PLAYLIST
            putStringArrayListExtra("uris", ArrayList(audioItems.map { it.uri.toString() }))
            putStringArrayListExtra("titles", ArrayList(audioItems.map { it.title }))
            putExtra("start_index", safeIndex)
        })
        playing = true
    }
    LaunchedEffect(Unit) {
        val p = context.getSharedPreferences("music_audio", Context.MODE_PRIVATE)
        audioPreset = p.getString("preset", MusicPlaybackService.PRESET_BALANCED) ?: MusicPlaybackService.PRESET_BALANCED
        eqBandCount = p.getInt("bands", 10)
        val savedEq = p.getString("eq", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()
        eqGains = savedEq?.copyOf(31) ?: VutaAudioProfiles.curve(audioPreset)
        crystalizerEnabled = p.getBoolean("crystal", false)
        agcEnabled = p.getBoolean("agc", false)
        dspPreamp = p.getFloat("preamp", 0f)
        xBassEnabled = p.getBoolean("xbass", false)
        xBassAmount = p.getFloat("xbass_db", 0f)
        paramFreq = p.getString("param_freq", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()?.takeIf { it.size == 5 } ?: paramFreq
        paramGain = p.getString("param_gain", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()?.takeIf { it.size == 5 } ?: paramGain
        paramQ = p.getString("param_q", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()?.takeIf { it.size == 5 } ?: paramQ
        wideEnabled = p.getBoolean("wide", false)
        reverbEnabled = p.getBoolean("reverb", false)
        appVolume = p.getFloat("app_volume", 0.5f).coerceIn(0f, 1f)
        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_VOLUME)
            .putExtra(MusicPlaybackService.EXTRA_APP_VOLUME, appVolume))
        djWidth = p.getFloat("dj_width", 1f).coerceIn(0f, 1.5f)
        djDynamicBass = p.getFloat("dj_dynamic_bass", 0f).coerceIn(0f, 6f)
        djFadeMs = p.getInt("dj_fade_ms", 0).coerceIn(0, 8000)
    }
    LaunchedEffect(permissionGranted) { if (permissionGranted) audioItems = loadDeviceAudio(context) }
    val musicLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, musicLifecycleOwner, permissionGranted) {
        if (permissionGranted) {
            val refresh = { audioItems = loadDeviceAudio(context) }
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) { refresh() }
                override fun onChange(selfChange: Boolean, uri: Uri?) { refresh() }
            }
            try { context.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer) } catch (_: Exception) { }
            val lifecycleObserver = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) refresh()
            }
            musicLifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            onDispose {
                try { context.contentResolver.unregisterContentObserver(observer) } catch (_: Exception) { }
                musicLifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            }
        } else {
            onDispose { }
        }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                if (i?.action == MusicPlaybackService.ACTION_STATE) {
                    selectedName = i.getStringExtra("title") ?: selectedName
                    val currentIndex = audioItems.indexOfFirst { it.title == selectedName }
                    if (currentIndex >= 0) selectedIndex = currentIndex
                    playing = i.getBooleanExtra("playing", false)
                    audioPreset = i.getStringExtra("preset") ?: audioPreset
                    wideEnabled = i.getBooleanExtra(MusicPlaybackService.EXTRA_WIDE, wideEnabled)
                    reverbEnabled = i.getBooleanExtra(MusicPlaybackService.EXTRA_REVERB, reverbEnabled)
                    appVolume = i.getFloatExtra(MusicPlaybackService.EXTRA_APP_VOLUME, appVolume).coerceIn(0f, 1f)
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(MusicPlaybackService.ACTION_STATE), ContextCompat.RECEIVER_NOT_EXPORTED)
        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_QUERY))
        onDispose { context.unregisterReceiver(receiver) }
    }
    detailAudio?.let { item ->
        AlertDialog(
            onDismissRequest = { detailAudio = null },
            title = { Text("Thông tin bài hát") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, fontWeight = FontWeight.Bold)
                Text("Nghệ sĩ: ${item.artist}")
                Text("Nguồn: ${item.uri.lastPathSegment ?: "Tệp âm thanh"}", maxLines = 2, overflow = TextOverflow.Ellipsis)
            } },
            confirmButton = { TextButton(onClick = {
                val index = audioItems.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)
                detailAudio = null
                startLibraryAt(index)
            }) { Text("CHỌN & PHÁT") } },
            dismissButton = { TextButton(onClick = { detailAudio = null }) { Text("ĐÓNG") } }
        )
    }
    // One continuous scroll container keeps the Music tab's gesture/scroll behavior
    // consistent with the other destination tabs and avoids nested weighted scroll areas.
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("VUTARIDE MUSIC", color = Lime, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 1.1.sp)
                Text("YOUR RIDE. YOUR SOUND.", color = Color(0xFF91A4B0), fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
            TextButton(onClick = { if (permissionGranted) audioItems = loadDeviceAudio(context) else permissionLauncher.launch(audioPermission) }) {
                Text("↻  LÀM MỚI", color = Lime, fontWeight = FontWeight.Bold)
            }
        }
        Surface(
            color = Panel, shape = RoundedCornerShape(26.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF344752)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF3A3428), Color(0xFF202A32), Color(0xFF101820))))
                .padding(horizontal = 18.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0x3333D6B2), shape = RoundedCornerShape(50.dp)) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(if (playing) Lime else Color(0xFF8B9AA3)))
                            Text(if (playing) "NOW PLAYING" else "READY TO PLAY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                    Text("${audioItems.size} TRACKS", color = Color(0xFF9FB2BE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(116.dp).clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFE3C98E), Color(0xFF7D7562), Color(0xFF263B4A)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(66.dp))
                        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 9.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                            listOf(12, 20, 29, 17, 25, 14, 22).forEachIndexed { index, h ->
                                Box(Modifier.padding(horizontal = 2.dp).width(3.dp).height((if (playing) h else 7).dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .82f)))
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ĐANG CHỌN", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                        Text(selectedName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 22.sp)
                        Text(if (audioItems.getOrNull(selectedIndex)?.artist?.isNotBlank() == true) audioItems[selectedIndex].artist else "Local music library", color = Color(0xFFAFBDC5), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex - 1) else context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_PREVIOUS)) }) {
                        Icon(Icons.Default.SkipPrevious, "Bài trước", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    FilledTonalButton(onClick = { if (playing) context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_TOGGLE)) else if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex) else android.widget.Toast.makeText(context, "Hãy cấp quyền và chọn nhạc trước", android.widget.Toast.LENGTH_SHORT).show() },
                        enabled = selectedName != "Chưa chọn bài hát" || audioItems.isNotEmpty(),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Lime, contentColor = Ink),
                        modifier = Modifier.height(52.dp).widthIn(min = 142.dp), shape = RoundedCornerShape(18.dp)) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(25.dp)); Spacer(Modifier.width(7.dp)); Text(if (playing) "TẠM DỪNG" else "PHÁT NHẠC", fontWeight = FontWeight.Black)
                    }
                    IconButton(onClick = { if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex + 1) else context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_NEXT)) }) {
                        Icon(Icons.Default.SkipNext, "Bài tiếp", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_STOP)); playing = false }) {
                        Icon(Icons.Default.Stop, "Dừng hẳn", tint = Color(0xFFFF8A80))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedButton(onClick = { if (permissionGranted) audioItems = loadDeviceAudio(context) else permissionLauncher.launch(audioPermission) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.MusicNote, null); Spacer(Modifier.width(5.dp)); Text("Thư viện", maxLines = 1)
                    }
                    Button(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C444E))) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text("Thêm nhạc", maxLines = 1)
                    }
                }
            }
        }
        Surface(color = Color(0xFF17232E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("VOLUME RIÊNG VUTARIDE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("${(appVolume * 100).toInt()}%", color = Lime, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VolumeDown, contentDescription = "Giảm âm lượng ứng dụng", tint = Color.LightGray)
                    Slider(value = appVolume, onValueChange = { appVolume = it }, onValueChangeFinished = {
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_VOLUME)
                            .putExtra(MusicPlaybackService.EXTRA_APP_VOLUME, appVolume))
                    }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.VolumeUp, contentDescription = "Tăng âm lượng ứng dụng", tint = Lime)
                }
                Text("Điều chỉnh âm lượng phát của VutaRide độc lập với nút âm lượng điện thoại. Mức tối đa vẫn bị giới hạn bởi âm lượng hệ thống và phần cứng.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
            }
        }
        Surface(color = Color(0xFF17232E), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("VUTARIDE · AUDIO LAB", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("DSP ENGINE · REAL-TIME PCM · DJ MAX", color = Color.LightGray, fontSize = 9.sp)
                    }
                    TextButton(onClick = {
                        audioPreset = MusicPlaybackService.PRESET_BALANCED
                        eqBandCount = 10
                        eqGains = VutaAudioProfiles.curve(MusicPlaybackService.PRESET_BALANCED)
                        crystalizerEnabled = false
                        agcEnabled = false
                        dspPreamp = 0f
                        xBassEnabled = false
                        xBassAmount = 0f
                        appVolume = 1f
                        wideEnabled = false
                        reverbEnabled = false
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_RESET_AUDIO))
                    }) { Text("RESET MẶC ĐỊNH", color = Lime, fontSize = 10.sp) }
                }
                Text("SOUND SIGNATURE · CHỌN CHẤT ÂM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Chọn chất âm theo tai nghe, xe và thể loại nhạc; tinh chỉnh từ 10 đến 31 dải EQ.", color = Color.LightGray, fontSize = 9.sp)
                val presetCurves = mapOf(
                    MusicPlaybackService.PRESET_POWER to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_POWER),
                    MusicPlaybackService.PRESET_BASS to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_BASS),
                    MusicPlaybackService.PRESET_TREBLE to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_TREBLE),
                    MusicPlaybackService.PRESET_BRIGHT to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_BRIGHT),
                    MusicPlaybackService.PRESET_BALANCED to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_BALANCED),
                    MusicPlaybackService.PRESET_VOCAL to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_VOCAL),
                    MusicPlaybackService.PRESET_DEEP_BASS to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_DEEP_BASS),
                    MusicPlaybackService.PRESET_CRYSTAL to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_CRYSTAL),
                    MusicPlaybackService.PRESET_POWERFUL to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_POWERFUL),
                    MusicPlaybackService.PRESET_LIVE to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_LIVE),
                    MusicPlaybackService.PRESET_HEADPHONE to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_HEADPHONE),
                    MusicPlaybackService.PRESET_CAR to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_CAR),
                    MusicPlaybackService.PRESET_WARM to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_WARM),
                    MusicPlaybackService.PRESET_ORIGINAL to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_ORIGINAL),
                    MusicPlaybackService.PRESET_DJ_MAX to VutaAudioProfiles.curve(MusicPlaybackService.PRESET_DJ_MAX)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val presetRows = listOf(
                        listOf(MusicPlaybackService.PRESET_BALANCED, MusicPlaybackService.PRESET_DEEP_BASS, MusicPlaybackService.PRESET_CRYSTAL, MusicPlaybackService.PRESET_POWERFUL),
                        listOf(MusicPlaybackService.PRESET_LIVE, MusicPlaybackService.PRESET_HEADPHONE, MusicPlaybackService.PRESET_CAR, MusicPlaybackService.PRESET_WARM),
                        listOf(MusicPlaybackService.PRESET_BASS, MusicPlaybackService.PRESET_TREBLE, MusicPlaybackService.PRESET_BRIGHT, MusicPlaybackService.PRESET_VOCAL, MusicPlaybackService.PRESET_ORIGINAL, MusicPlaybackService.PRESET_POWER, MusicPlaybackService.PRESET_DJ_MAX)
                    )
                    val presetLabels = mapOf(
                        MusicPlaybackService.PRESET_BALANCED to "Cân bằng Hi-Fi", MusicPlaybackService.PRESET_DEEP_BASS to "Bass sâu",
                        MusicPlaybackService.PRESET_CRYSTAL to "Trong trẻo", MusicPlaybackService.PRESET_POWERFUL to "Mạnh mẽ",
                        MusicPlaybackService.PRESET_LIVE to "Live Concert", MusicPlaybackService.PRESET_HEADPHONE to "Tai nghe",
                        MusicPlaybackService.PRESET_CAR to "Âm thanh xe", MusicPlaybackService.PRESET_WARM to "Ấm áp",
                        MusicPlaybackService.PRESET_BASS to "Bass", MusicPlaybackService.PRESET_TREBLE to "Treble",
                        MusicPlaybackService.PRESET_BRIGHT to "Bass + Treble", MusicPlaybackService.PRESET_VOCAL to "Giọng hát",
                        MusicPlaybackService.PRESET_ORIGINAL to "Nguyên bản", MusicPlaybackService.PRESET_POWER to "Power Bass",
                        MusicPlaybackService.PRESET_DJ_MAX to "DJ MAX · SÂN KHẤU"
                    )
                    presetRows.forEach { presetRow ->
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presetRow.forEach { preset ->
                                FilterChip(
                                    selected = audioPreset == preset,
                                    onClick = {
                                        audioPreset = preset
                                        eqGains = presetCurves[preset]?.copyOf(31) ?: FloatArray(31)
                                        if (preset == MusicPlaybackService.PRESET_DEEP_BASS || preset == MusicPlaybackService.PRESET_POWER || preset == MusicPlaybackService.PRESET_POWERFUL || preset == MusicPlaybackService.PRESET_DJ_MAX) {
                                            xBassEnabled = true
                                            xBassAmount = when (preset) { MusicPlaybackService.PRESET_DEEP_BASS -> 1.5f; MusicPlaybackService.PRESET_POWERFUL -> 1f; MusicPlaybackService.PRESET_DJ_MAX -> 4.5f; else -> 2.5f }
                                        } else {
                                            xBassEnabled = false
                                            xBassAmount = 0f
                                        }
                                        if (preset == MusicPlaybackService.PRESET_DJ_MAX) {
                                            crystalizerEnabled = true
                                            agcEnabled = true
                                            wideEnabled = true
                                            reverbEnabled = false
                                            context.startService(Intent(context, MusicPlaybackService::class.java)
                                                .setAction(MusicPlaybackService.ACTION_SET_EFFECTS)
                                                .putExtra(MusicPlaybackService.EXTRA_WIDE, true)
                                                .putExtra(MusicPlaybackService.EXTRA_REVERB, false))
                                        }
                                        sendDsp()
                                        context.startService(Intent(context, MusicPlaybackService::class.java)
                                            .setAction(MusicPlaybackService.ACTION_SET_PRESET)
                                            .putExtra(MusicPlaybackService.EXTRA_PRESET, preset))
                                    },
                                    label = { Text(presetLabels[preset] ?: preset, fontSize = 10.sp, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PRECISION GRAPHIC EQ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { eqGains = FloatArray(31); dspPreamp = 0f; sendDsp() }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text("FLAT", color = Lime, fontSize = 9.sp) }
                        FilterChip(selected = eqBandCount == 10, onClick = { eqBandCount = 10; sendDsp() }, label = { Text("10B") })
                        FilterChip(selected = eqBandCount == 20, onClick = { eqBandCount = 20; sendDsp() }, label = { Text("20B") })
                        FilterChip(selected = eqBandCount == 31, onClick = { eqBandCount = 31; sendDsp() }, label = { Text("31B") })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("-12 dB", color = Color.LightGray, fontSize = 9.sp)
                    Text("0 dB", color = Lime, fontSize = 9.sp)
                    Text("+12 dB", color = Color.LightGray, fontSize = 9.sp)
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    val indices = when (eqBandCount) { 10 -> eqIndices10; 20 -> eqIndices20; else -> (0 until 31).toList() }
                    indices.forEach { actualIndex ->
                        val rowHeight = when (eqBandCount) { 31 -> 22.dp; 20 -> 25.dp; else -> 30.dp }
                        Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                            Text(eqFreqs31[actualIndex], color = Color.LightGray, fontSize = if (eqBandCount == 31) 8.sp else 9.sp, maxLines = 1, modifier = Modifier.width(if (eqBandCount == 31) 39.dp else 43.dp))
                            Slider(value = eqGains[actualIndex], onValueChange = { value ->
                                val next = eqGains.copyOf(); next[actualIndex] = value; eqGains = next
                            }, onValueChangeFinished = { sendDsp() }, valueRange = -12f..12f, modifier = Modifier.weight(1f).height(rowHeight))
                            Text(String.format(Locale.US, "%+.1f", eqGains[actualIndex]), color = Lime, fontSize = 8.sp, maxLines = 1, modifier = Modifier.width(34.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PREAMP", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%+.1f dB", dspPreamp), color = Lime, fontSize = 10.sp)
                }
                Slider(value = dspPreamp, onValueChange = { dspPreamp = it }, onValueChangeFinished = { sendDsp() }, valueRange = -12f..6f)
                Text("31 dải: 20 Hz–20 kHz · mỗi thanh chỉnh độc lập · thay đổi áp dụng khi thả thanh trượt.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
                HorizontalDivider(color = Color(0xFF344854))
                Text("AUDIO LAB STUDIO · LIVE ANALYZER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                val liveSpectrum = VutaAudioMeter.spectrum
                val liveRms = VutaAudioMeter.rms
                val livePeak = VutaAudioMeter.peak
                Surface(color = Color(0xFF071019), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("REAL-TIME FFT · 24 BANDS", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(if (playing) "LIVE" else "WAITING FOR AUDIO", color = if (playing) Color(0xFF75D69A) else Color.LightGray, fontSize = 8.sp)
                        }
                        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
                            val gap = 3.dp.toPx(); val barWidth = (size.width - gap * 23) / 24
                            liveSpectrum.forEachIndexed { i, level ->
                                val h = (level.coerceIn(0f, 1f) * size.height).coerceAtLeast(2f)
                                drawRoundRect(color = Color(0xFFD8BD82), topLeft = androidx.compose.ui.geometry.Offset(i * (barWidth + gap), size.height - h), size = androidx.compose.ui.geometry.Size(barWidth, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("30 Hz", color = Color.Gray, fontSize = 8.sp); Text("1 kHz", color = Color.Gray, fontSize = 8.sp); Text("18 kHz", color = Color.Gray, fontSize = 8.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("RMS  ${(20 * kotlin.math.log10(liveRms.coerceAtLeast(0.00001f))).toInt()} dBFS", color = Color.LightGray, fontSize = 9.sp)
                            Text("PEAK  ${(20 * kotlin.math.log10(livePeak.coerceAtLeast(0.00001f))).toInt()} dBFS", color = Lime, fontSize = 9.sp)
                        }
                        LinearProgressIndicator(progress = { liveRms.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp), color = Lime, trackColor = Color(0xFF263541))
                    }
                }
                HorizontalDivider(color = Color(0xFF344854))
                Text("DJ PERFORMANCE STUDIO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                val beatPulse = VutaAudioMeter.beatPulse
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BEAT PULSE · TRANSIENT ESTIMATE", color = Color.LightGray, fontSize = 9.sp)
                    Text(if (beatPulse > 0.25f) "PULSE" else "LISTENING", color = if (beatPulse > 0.25f) Lime else Color.Gray, fontSize = 9.sp)
                }
                LinearProgressIndicator(progress = { beatPulse }, modifier = Modifier.fillMaxWidth().height(4.dp), color = Lime, trackColor = Color(0xFF263541))
                Text("Hiệu ứng stereo và bass động; chuyển bài bằng fade-out/fade-in, không trộn chồng hai bài.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("STEREO WIDTH", color = Color.LightGray, fontSize = 10.sp)
                    Text(String.format(Locale.US, "%.0f%%", djWidth * 100f), color = Lime, fontSize = 10.sp)
                }
                Slider(value = djWidth, onValueChange = { djWidth = it }, onValueChangeFinished = {
                    context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_DJ)
                        .putExtra("dj_width", djWidth).putExtra("dj_dynamic_bass", djDynamicBass).putExtra("dj_fade_ms", djFadeMs))
                }, valueRange = 0f..1.5f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DYNAMIC BASS", color = Color.LightGray, fontSize = 10.sp)
                    Text(String.format(Locale.US, "+%.1f dB", djDynamicBass), color = Lime, fontSize = 10.sp)
                }
                Slider(value = djDynamicBass, onValueChange = { djDynamicBass = it }, onValueChangeFinished = {
                    context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_DJ)
                        .putExtra("dj_width", djWidth).putExtra("dj_dynamic_bass", djDynamicBass).putExtra("dj_fade_ms", djFadeMs))
                }, valueRange = 0f..6f)
                Text("NEXT TRACK FADE · ${if (djFadeMs == 0) "TẮT" else "${djFadeMs / 1000f}s"}", color = Color.LightGray, fontSize = 10.sp)
                Slider(value = djFadeMs.toFloat(), onValueChange = { djFadeMs = it.toInt() }, onValueChangeFinished = {
                    context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_DJ)
                        .putExtra("dj_width", djWidth).putExtra("dj_dynamic_bass", djDynamicBass).putExtra("dj_fade_ms", djFadeMs))
                }, valueRange = 0f..8000f, steps = 7)
                Text("Lưu ý: Stereo Width trên 100% có thể làm lệch pha/giảm tương thích mono. Dynamic Bass có giới hạn và limiter bảo vệ đỉnh tín hiệu.", color = Color(0xFF9FB2BE), fontSize = 8.sp)
                Text("DEVICE PROFILE SNAPSHOTS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("Lưu nhanh đường EQ 31-band hiện tại cho từng kiểu thiết bị.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("CAR" to "Xe hơi", "HEADPHONE" to "Tai nghe", "BT_SPEAKER" to "Loa BT", "DJ" to "DJ").forEach { (key, label) ->
                        OutlinedButton(onClick = {
                            val prefs = context.getSharedPreferences("music_audio", Context.MODE_PRIVATE)
                            val stored = prefs.getString("profile_$key", null)
                            if (stored == null) prefs.edit().putString("profile_$key", eqGains.joinToString(",")).apply()
                            else {
                                val parsed = stored.split(",").mapNotNull { it.toFloatOrNull() }
                                if (parsed.size == 31) { eqGains = parsed.toFloatArray(); sendDsp() }
                            }
                        }, modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(horizontal = 3.dp)) { Text(label, fontSize = 8.sp, maxLines = 1) }
                    }
                }
                Text("Mỗi nút: chạm lần đầu để lưu EQ hiện tại; chạm lần sau để nạp lại cấu hình đã lưu.", color = Color.Gray, fontSize = 8.sp)
                HorizontalDivider(color = Color(0xFF344854))
                Text("PARAMETRIC EQ · 5 BIQUAD BANDS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Tùy chỉnh Frequency, Gain và Q độc lập cho từng bộ lọc.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
                (0 until 5).forEach { band ->
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("BAND ${band + 1} · ${paramFreq[band].toInt()} Hz", color = Color.LightGray, fontSize = 9.sp)
                            Text(String.format(Locale.US, "%+.1f dB · Q %.1f", paramGain[band], paramQ[band]), color = Lime, fontSize = 9.sp)
                        }
                        Text("FREQUENCY", color = Color.Gray, fontSize = 8.sp)
                        Slider(value = paramFreq[band], onValueChange = { v -> val a=paramFreq.copyOf(); a[band]=v; paramFreq=a }, onValueChangeFinished = {
                            context.getSharedPreferences("music_audio", Context.MODE_PRIVATE).edit().putString("param_freq", paramFreq.joinToString(",")).apply(); sendDsp()
                        }, valueRange = 20f..20000f)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GAIN", color = Color.Gray, fontSize = 8.sp, modifier = Modifier.width(42.dp))
                            Slider(value = paramGain[band], onValueChange = { v -> val a=paramGain.copyOf(); a[band]=v; paramGain=a }, onValueChangeFinished = {
                                context.getSharedPreferences("music_audio", Context.MODE_PRIVATE).edit().putString("param_gain", paramGain.joinToString(",")).apply(); sendDsp()
                            }, valueRange = -12f..12f, modifier = Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Q", color = Color.Gray, fontSize = 8.sp, modifier = Modifier.width(42.dp))
                            Slider(value = paramQ[band], onValueChange = { v -> val a=paramQ.copyOf(); a[band]=v; paramQ=a }, onValueChangeFinished = {
                                context.getSharedPreferences("music_audio", Context.MODE_PRIVATE).edit().putString("param_q", paramQ.joinToString(",")).apply(); sendDsp()
                            }, valueRange = 0.3f..4f, modifier = Modifier.weight(1f))
                        }
                    }
                }
                TextButton(onClick = { paramFreq=floatArrayOf(80f,250f,1000f,4000f,10000f); paramGain=FloatArray(5); paramQ=floatArrayOf(0.8f,1f,1f,1f,0.8f); sendDsp() }) { Text("RESET PARAMETRIC EQ", color = Lime, fontSize = 9.sp) }
                HorizontalDivider(color = Color(0xFF344854))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text("X-BASS · DEEP LOW END", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Tăng dải trầm độc lập với EQ", color = Color.LightGray, fontSize = 9.sp) }
                    Switch(checked = xBassEnabled, onCheckedChange = { xBassEnabled = it; sendDsp() })
                }
                if (xBassEnabled) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("X-BASS LEVEL", color = Color.LightGray, fontSize = 9.sp); Text(String.format(Locale.US, "+%.1f dB", xBassAmount), color = Lime, fontSize = 9.sp) }
                    Slider(value = xBassAmount, onValueChange = { xBassAmount = it }, onValueChangeFinished = { sendDsp() }, valueRange = 0f..6f)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text("CRYSTALIZER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Tạo hài bậc cao, tăng độ rõ và độ lấp lánh", color = Color.LightGray, fontSize = 9.sp) }
                    Switch(checked = crystalizerEnabled, onCheckedChange = { crystalizerEnabled = it; sendDsp() })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text("SMART AGC + LIMITER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Tự cân bằng mức âm, bảo vệ đỉnh tín hiệu", color = Color.LightGray, fontSize = 9.sp) }
                    Switch(checked = agcEnabled, onCheckedChange = { agcEnabled = it; sendDsp() })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text("X-WIDE · STEREO", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Virtualizer theo hỗ trợ của thiết bị", color = Color.LightGray, fontSize = 9.sp) }
                    Switch(checked = wideEnabled, onCheckedChange = { wideEnabled = it
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_EFFECTS).putExtra(MusicPlaybackService.EXTRA_WIDE, wideEnabled).putExtra(MusicPlaybackService.EXTRA_REVERB, reverbEnabled)) })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text("REVERB", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Không gian vang nhỏ · nên dùng mức nhẹ", color = Color.LightGray, fontSize = 9.sp) }
                    Switch(checked = reverbEnabled, onCheckedChange = { reverbEnabled = it
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_EFFECTS).putExtra(MusicPlaybackService.EXTRA_WIDE, wideEnabled).putExtra(MusicPlaybackService.EXTRA_REVERB, reverbEnabled)) })
                }
                Text("DSP chạy trực tiếp trên PCM 16/32-bit trong pipeline Media3. AGC/limiter giúp kiểm soát đỉnh; âm lượng cuối vẫn phụ thuộc thiết bị và tai nghe.", color = Color(0xFF9FB2BE), fontSize = 9.sp)
            }
        }
        Text("NHẠC TRÊN THIẾT BỊ · ${audioItems.size} BÀI", color = Lime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        if (!permissionGranted) {
            Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cần quyền truy cập âm thanh để tự động đọc danh sách nhạc trong máy.", color = Color.White, fontSize = 12.sp)
                    Button(onClick = { permissionLauncher.launch(audioPermission) }) { Text("CẤP QUYỀN NHẠC") }
                }
            }
        } else if (audioItems.isEmpty()) {
            Text("Chưa tìm thấy nhạc. Hãy nhấn Làm mới hoặc chọn tệp âm thanh.", color = Color.LightGray, fontSize = 12.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                audioItems.forEach { item ->
                    Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable {
                        detailAudio = item
                    }) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, null, tint = Lime)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                Text(item.artist, color = Color.LightGray, fontSize = 10.sp, maxLines = 1)
                            }
                            IconButton(onClick = {
                                val tappedIndex = audioItems.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)
                                startLibraryAt(tappedIndex)
                            }) { Icon(Icons.Default.PlayArrow, "Chọn và phát bài hát", tint = Lime) }
                            IconButton(onClick = { detailAudio = item }) { Icon(Icons.Default.Info, "Xem bài hát", tint = Color.LightGray) }
                        }
                    }
                }
            }
        }
    }
}
private fun calculateRouteBetween(start: GeoPoint, end: GeoPoint, vehicle: RideVehicle, bikeType: String): CalculatedRoute {
    val url = if (vehicle == RideVehicle.BICYCLE) {
        val profile = if (bikeType == "E-bike") "fastbike" else bikeType.lowercase(Locale.ROOT)
        "https://brouter.de/brouter?lonlats=${start.longitude},${start.latitude}|${end.longitude},${end.latitude}&profile=$profile&alternativeidx=0&format=geojson"
    } else {
        // Public OSRM is a generic road-vehicle fallback; it cannot validate Vietnam
        // motorcycle prohibitions or heavy-vehicle height/weight/width restrictions.
        "https://router.project-osrm.org/route/v1/driving/${start.longitude},${start.latitude};${end.longitude},${end.latitude}?overview=full&geometries=geojson&steps=true"
    }
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 25000
    try {
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val points: List<GeoPoint>
        var duration: Int? = null
        if (vehicle == RideVehicle.BICYCLE) {
            val json = JSONObject(body)
            val features = json.optJSONArray("features") ?: error("BRouter không trả về tuyến")
            if (features.length() == 0) error("Không tìm thấy tuyến xe đạp")
            val coords = features.getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates")
            points = (0 until coords.length()).map { i -> val c = coords.getJSONArray(i); GeoPoint(c.getDouble(1), c.getDouble(0)) }
        } else {
            val json = JSONObject(body)
            if (json.optString("code") != "Ok") error("OSRM không tìm được tuyến thay thế")
            val route = json.getJSONArray("routes").getJSONObject(0)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            points = (0 until coords.length()).map { i -> val c = coords.getJSONArray(i); GeoPoint(c.getDouble(1), c.getDouble(0)) }
            if (route.has("duration")) duration = kotlin.math.ceil(route.getDouble("duration") / 60.0).toInt().coerceAtLeast(1)
        }
        if (points.size < 2) error("Tuyến thay thế không đủ dữ liệu")
        return CalculatedRoute(points, duration, if (vehicle == RideVehicle.BICYCLE) "BRouter" else "OSRM driving (shared fallback)", restrictionsVerified = false)
    } finally { connection.disconnect() }
}

@Composable
private fun RouteMapScreen(live: LiveRide) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var origin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var currentGeoPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapRefreshToken by remember { mutableIntStateOf(0) }
    var focusLocationToken by remember { mutableIntStateOf(0) }
    var route by remember { mutableStateOf(emptyList<GeoPoint>()) }
    var destinationPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var rerouting by remember { mutableStateOf(false) }
    val navigationEngine = remember { NavigationEngine() }
    var lastTrafficLookupAt by remember { mutableLongStateOf(0L) }
    var spokenTrafficAlertIds by remember { mutableStateOf(emptySet<String>()) }
    var trafficAlertStatus by remember { mutableStateOf("Cảnh báo đường bộ: chưa kiểm tra dữ liệu gần đây") }
    var routeDurationMinutes by remember { mutableStateOf<Int?>(null) }
    var fuelStations by remember { mutableStateOf(emptyList<FuelStation>()) }
    var fuelStationFilter by remember { mutableStateOf(FuelStationFilter.ALL) }
    var fuelStationLoading by remember { mutableStateOf(false) }
    var fuelStationMessage by remember { mutableStateOf("Chưa tìm trạm nhiên liệu") }
    var message by remember { mutableStateOf("Nhập điểm đi và điểm đến để tìm tuyến xe đạp.") }
    var loading by remember { mutableStateOf(false) }
    val mapPrefs = remember { context.getSharedPreferences("ride_map_settings", Context.MODE_PRIVATE) }
    var mapLayer by remember { mutableStateOf(mapPrefs.getString("map_layer", "OSM") ?: "OSM") }
    var offlineMode by remember { mutableStateOf(mapPrefs.getBoolean("offline_mode", false)) }
    var offlineMapLabel by remember { mutableStateOf("") }
    var offlinePacks by remember { mutableStateOf(emptyList<OfflineMapPack>()) }
    var packPendingDelete by remember { mutableStateOf<OfflineMapPack?>(null) }
    var gpsAccuracyMeters by remember { mutableFloatStateOf(0f) }
    var gpsLastFixElapsed by remember { mutableLongStateOf(0L) }
    var gpsAgeMillis by remember { mutableLongStateOf(Long.MAX_VALUE) }
    val guidanceEngine = remember { NavigationGuidanceEngine() }
    val arrivalPolicy = remember { RouteArrivalPolicy() }
    var destinationArrived by remember { mutableStateOf(false) }
    var lastSafetyVoiceAt by remember { mutableLongStateOf(0L) }
    var routeBikeType by remember { mutableStateOf("Trekking") }
    val vehiclePrefs = remember { context.getSharedPreferences("ride_vehicle_settings", Context.MODE_PRIVATE) }
    val savedVehicleMode = vehiclePrefs.getString("vehicle_mode", RideVehicle.BICYCLE.label) ?: RideVehicle.BICYCLE.label
    var vehicleMode by remember { mutableStateOf(if (savedVehicleMode == "Ô tô") RideVehicle.PASSENGER_CAR.label else savedVehicleMode) }
    val largeVehiclePrefs = remember { context.getSharedPreferences("large_vehicle_dimensions", Context.MODE_PRIVATE) }
    var largeVehicleHeight by remember { mutableStateOf(largeVehiclePrefs.getString("height_cm", "350") ?: "350") }
    var largeVehicleWidth by remember { mutableStateOf(largeVehiclePrefs.getString("width_cm", "250") ?: "250") }
    var largeVehicleWeight by remember { mutableStateOf(largeVehiclePrefs.getString("weight_kg", "12000") ?: "12000") }
    LaunchedEffect(mapRefreshToken) { offlinePacks = withContext(Dispatchers.IO) { OfflineMapPackManager.list(context) } }
    LaunchedEffect(route) {
        fuelStations = emptyList()
        fuelStationMessage = "Tuyến đã thay đổi · hãy tìm lại trạm nhiên liệu"
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    val routeLocationListener = remember {
        object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) {
                currentGeoPoint = GeoPoint(location.latitude, location.longitude)
                gpsAccuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f
                gpsLastFixElapsed = android.os.SystemClock.elapsedRealtime()
                if (origin.equals("Vị trí hiện tại", ignoreCase = true)) {
                    message = "Đã cập nhật vị trí · độ chính xác khoảng ${location.accuracy.toInt()} m"
                }
            }
        }
    }
    // While a ride is recording, RideTrackingService is the single GPS owner.
    // Reuse its live track instead of starting duplicate NETWORK + GPS listeners here.
    DisposableEffect(locationGranted, routeLocationListener, live.recording) {
        if (locationGranted && !live.recording) {
            try {
                @Suppress("MissingPermission")
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10_000L, 15f, routeLocationListener, Looper.getMainLooper())
            } catch (_: Exception) { }
            try {
                @Suppress("MissingPermission")
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5_000L, 10f, routeLocationListener, Looper.getMainLooper())
            } catch (_: Exception) { }
        }
        onDispose { try { locationManager.removeUpdates(routeLocationListener) } catch (_: Exception) { } }
    }
    LaunchedEffect(live.points.lastOrNull(), live.recording) {
        if (live.recording && live.points.isNotEmpty()) {
            gpsLastFixElapsed = android.os.SystemClock.elapsedRealtime()
            if (live.accuracyMeters > 0f) gpsAccuracyMeters = live.accuracyMeters
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            gpsAgeMillis = if (gpsLastFixElapsed > 0L) android.os.SystemClock.elapsedRealtime() - gpsLastFixElapsed else Long.MAX_VALUE
            kotlinx.coroutines.delay(1_000L)
        }
    }
    LaunchedEffect(locationGranted, live.points.lastOrNull()) {
        if (live.points.isNotEmpty()) {
            currentGeoPoint = live.points.last()
        } else if (locationGranted) {
            val last = try {
                @Suppress("MissingPermission")
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } catch (_: SecurityException) { null } catch (_: Exception) { null }
            if (last != null) currentGeoPoint = GeoPoint(last.latitude, last.longitude)
        }
    }
    var deviationMessage by remember { mutableStateOf("") }
    var lastVoiceAt by remember { mutableLongStateOf(0L) }
    var importedGpx by remember { mutableStateOf(false) }
    val navigationPrefs = context.getSharedPreferences("ride_settings", Context.MODE_PRIVATE)
    val gpxPicker = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try { route = parseGpxRoute(context, uri); navigationEngine.reset(); guidanceEngine.reset(); arrivalPolicy.reset(); destinationArrived = false; importedGpx = route.isNotEmpty(); message = if (route.size > 1) "Đã nhập GPX · ${route.size} điểm tuyến" else "GPX không có track/route point hợp lệ" } catch (e: Exception) { message = "Lỗi đọc GPX: ${e.message}" }
    }
    val mbTilesPicker = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message = "Đang nhập bản đồ ngoại tuyến…"
            try {
                val importedPack = withContext(Dispatchers.IO) { OfflineMapPackManager.import(context, uri) }
                val importedName = importedPack.fileName
                offlineMapLabel = importedName
                offlinePacks = withContext(Dispatchers.IO) { OfflineMapPackManager.list(context) }
                offlineMode = true
                mapRefreshToken++
                message = "Đã nhập $importedName · đang ưu tiên bản đồ ngoại tuyến"
            } catch (e: Exception) { message = "Không thể nhập MBTiles: ${e.message ?: "tệp không hợp lệ"}" }
        }
    }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember { TextToSpeech(context) { status -> ttsReady = status == TextToSpeech.SUCCESS } }
    LaunchedEffect(ttsReady) { if (ttsReady) try { tts.language = Locale("vi", "VN"); tts.setSpeechRate(0.92f) } catch (_: Exception) { } }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }
    LaunchedEffect(live.points.lastOrNull(), route) {
        val current = live.points.lastOrNull()
        if (current != null && route.size > 1) {
            val deviation = nearestRouteDistanceMeters(current, route)
            val threshold = navigationPrefs.getInt("route_deviation_m", 80).coerceIn(40, 200).toFloat()
            // Widen the tolerance by reported GPS uncertainty to reduce false off-route alerts.
            val effectiveThreshold = threshold + live.accuracyMeters.coerceIn(0f, 50f)
            if (deviation > effectiveThreshold) {
                deviationMessage = "Lệch tuyến khoảng ${deviation.toInt()} m · kiểm tra bản đồ"
                if (navigationPrefs.getBoolean("navigation_voice", true) && System.currentTimeMillis() - lastVoiceAt > 30_000L) {
                    lastVoiceAt = System.currentTimeMillis()
                    tts.speak("Bạn đang lệch khỏi tuyến đường", TextToSpeech.QUEUE_ADD, null, "route-deviation")
                }
            } else {
                deviationMessage = "Đang trên tuyến · sai lệch ${deviation.toInt()} m"
                if (live.recording && navigationPrefs.getBoolean("navigation_voice", true)) {
                    val announcement = guidanceEngine.update(upcomingTurn(current, route))
                    if (announcement != null) {
                        val phrase = when (announcement.stage) {
                            GuidanceStage.APPROACH -> "Phía trước khoảng ${announcement.distanceMeters} mét, có chỗ rẽ ${announcement.direction}."
                            GuidanceStage.PREPARE -> "Chuẩn bị rẽ ${announcement.direction}, còn khoảng ${announcement.distanceMeters} mét."
                            GuidanceStage.NOW -> "Rẽ ${announcement.direction} ngay."
                        }
                        val queueMode = if (announcement.stage == GuidanceStage.NOW) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                        tts.speak(phrase, queueMode, null, "turn-${announcement.routeIndex}-${announcement.stage.name}")
                    }
                }
            }
        }
    }
    LaunchedEffect(live.points.lastOrNull(), destinationPoint, live.recording) {
        val current = live.points.lastOrNull()
        val target = destinationPoint
        if (current != null && target != null && live.recording && !importedGpx && !destinationArrived) {
            if (arrivalPolicy.update(distanceBetween(current, target), live.accuracyMeters)) {
                destinationArrived = true
                message = "Đã đến điểm đích · hãy dừng xe ở vị trí an toàn."
                if (navigationPrefs.getBoolean("navigation_voice", true)) {
                    tts.speak("Bạn đã đến nơi. Hãy dừng xe ở vị trí an toàn.", TextToSpeech.QUEUE_FLUSH, null, "destination-arrived")
                }
            }
        } else if (target == null || !live.recording) {
            arrivalPolicy.reset()
            if (target == null || !live.recording) destinationArrived = false
        }
    }
    LaunchedEffect(live.points.lastOrNull(), route, destinationPoint, live.recording) {
        val current = live.points.lastOrNull()
        val target = destinationPoint
        if (current != null && target != null && route.size > 1 && live.recording && !importedGpx && !destinationArrived) {
            val deviation = nearestRouteDistanceMeters(current, route)
            val threshold = navigationPrefs.getInt("route_deviation_m", 80).coerceIn(40, 200).toFloat()
            val effectiveThreshold = threshold + live.accuracyMeters.coerceIn(0f, 50f)
            val now = System.currentTimeMillis()
            if (navigationEngine.shouldRequestReroute(deviation, effectiveThreshold, now, rerouting)) {
                rerouting = true
                message = "Đã lệch tuyến · đang tìm đường thay thế…"
                if (navigationPrefs.getBoolean("navigation_voice", true)) tts.speak("Bạn đã lệch tuyến. Đang tìm đường mới.", TextToSpeech.QUEUE_FLUSH, null, "reroute-start")
                try {
                    val updated = withContext(Dispatchers.IO) {
                        calculateRouteBetween(current, target, RideVehicle.fromLabel(vehicleMode), routeBikeType)
                    }
                    if (updated.points.size > 1) {
                        route = updated.points
                        routeDurationMinutes = updated.providerDurationMinutes
                        guidanceEngine.reset(); arrivalPolicy.reset(); destinationArrived = false
                        navigationEngine.resetProgress()
                        message = "Đã cập nhật tuyến mới · ${updated.points.size} điểm đường. Hãy quan sát biển báo."
                        if (navigationPrefs.getBoolean("navigation_voice", true)) tts.speak("Đã tìm được tuyến đường mới.", TextToSpeech.QUEUE_FLUSH, null, "reroute-done")
                    } else {
                        message = "Chưa tìm được tuyến thay thế · tiếp tục theo dõi vị trí."
                    }
                } catch (e: Exception) {
                    message = "Tự tìm lại tuyến chưa thành công: ${e.message ?: "lỗi kết nối"}"
                } finally {
                    rerouting = false
                    navigationEngine.resetProgress()
                }
            }
        }
    }
    LaunchedEffect(live.points.lastOrNull(), live.recording) {
        val current = live.points.lastOrNull()
        val now = System.currentTimeMillis()
        val trafficPrefs = context.getSharedPreferences("traffic_alert_settings", Context.MODE_PRIVATE)
        if (current != null && live.recording && trafficPrefs.getBoolean("mapped_alerts_enabled", true) && now - lastTrafficLookupAt >= 60_000L) {
            lastTrafficLookupAt = now
            try {
                val alerts = withContext(Dispatchers.IO) {
                    val query = TrafficAlertEngine.overpassQuery(current.latitude, current.longitude, 300)
                    val endpoints = listOf("https://overpass-api.de/api/interpreter", "https://overpass.kumi.systems/api/interpreter")
                    var result: List<TrafficAlertPoint> = emptyList()
                    for (endpoint in endpoints) {
                        var connection: HttpURLConnection? = null
                        try {
                            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"; doOutput = true
                                connectTimeout = 8000; readTimeout = 10000
                                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                                setRequestProperty("User-Agent", "VutaRide/4.5.0 (Android)")
                            }
                            connection.outputStream.use { it.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray(Charsets.UTF_8)) }
                            result = TrafficAlertEngine.parse(connection.inputStream.bufferedReader().use { it.readText() })
                            if (result.isNotEmpty() || connection.responseCode in 200..299) break
                        } catch (_: Exception) { } finally { connection?.disconnect() }
                    }
                    result
                }
                val nearby = alerts.filter { TrafficAlertEngine.distanceMeters(current.latitude, current.longitude, it.latitude, it.longitude) <= 180.0 }
                val actionable = nearby.filter {
                    (it.kind == TrafficAlertPoint.Kind.SPEED_CAMERA && trafficPrefs.getBoolean("camera_enabled", true)) ||
                        (it.kind == TrafficAlertPoint.Kind.HAZARD && trafficPrefs.getBoolean("hazard_enabled", true))
                }
                val fresh = actionable.filter { it.id !in spokenTrafficAlertIds }
                if (fresh.isNotEmpty() && navigationPrefs.getBoolean("navigation_voice", true)) {
                    val first = fresh.first()
                    val phrase = if (first.kind == TrafficAlertPoint.Kind.SPEED_CAMERA) "Phía trước có vị trí camera được ghi nhận trên bản đồ. Hãy chú ý tốc độ." else "Chú ý, phía trước có điểm nguy hiểm được ghi nhận trên bản đồ."
                    tts.speak(phrase, TextToSpeech.QUEUE_ADD, null, "traffic-${first.id}")
                    spokenTrafficAlertIds = (spokenTrafficAlertIds + fresh.map { it.id }).toList().takeLast(200).toSet()
                }
                trafficAlertStatus = if (alerts.isEmpty()) "Không có dữ liệu cảnh báo được ghi nhận gần vị trí này" else "Đã kiểm tra ${alerts.size} điểm bản đồ · dữ liệu OSM có thể thiếu hoặc cũ"
            } catch (_: Exception) {
                trafficAlertStatus = "Không tải được dữ liệu cảnh báo · vẫn cần quan sát biển báo thực tế"
            }
        }
    }
    LaunchedEffect(live.speed, live.recording, vehicleMode) {
        val profileKey = when (RideVehicle.fromLabel(vehicleMode)) {
            RideVehicle.BICYCLE -> "bicycle"
            RideVehicle.MOTORCYCLE -> "motorcycle"
            RideVehicle.PASSENGER_CAR -> "car"
            RideVehicle.LARGE_VEHICLE -> "large"
        }
        val speedPrefs = context.getSharedPreferences("traffic_alert_settings", Context.MODE_PRIVATE)
        val defaultLimit = when (profileKey) { "bicycle" -> 25f; "car" -> 80f; "large" -> 60f; else -> 50f }
        val speedLimit = speedPrefs.getFloat("${profileKey}_limit_kmh", defaultLimit) + speedPrefs.getFloat("${profileKey}_tolerance_kmh", 5f)
        val enabled = speedPrefs.getBoolean("${profileKey}_speed_enabled", true) && navigationPrefs.getBoolean("safety_speed_alert", true)
        if (live.recording && enabled && live.speed >= speedLimit && System.currentTimeMillis() - lastSafetyVoiceAt > 60_000L) {
            lastSafetyVoiceAt = System.currentTimeMillis()
            tts.speak("Chú ý, tốc độ đang vượt ngưỡng cảnh báo của phương tiện. Hãy kiểm soát và quan sát đường đi.", TextToSpeech.QUEUE_ADD, null, "safety-speed")
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("RIDE NAVIGATION · BẢN ĐỒ & DẪN ĐƯỜNG", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text("Chọn phương tiện để dùng cấu hình tuyến phù hợp", color = Color.LightGray, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(RideVehicle.BICYCLE.label, RideVehicle.MOTORCYCLE.label, RideVehicle.PASSENGER_CAR.label, RideVehicle.LARGE_VEHICLE.label).forEach { mode ->
                FilterChip(selected = vehicleMode == mode, onClick = { vehicleMode = mode; vehiclePrefs.edit().putString("vehicle_mode", mode).apply(); route = emptyList(); routeDurationMinutes = null; guidanceEngine.reset(); arrivalPolicy.reset(); destinationArrived = false; message = "Đã chọn $mode · hãy tính lại tuyến" }, label = { Text(mode, fontSize = 11.sp) })
            }
        }
        Text(when (RideVehicle.fromLabel(vehicleMode)) {
            RideVehicle.MOTORCYCLE -> "XE MÁY · tuyến tham khảo trên mạng đường cơ giới; dữ liệu hiện tại chưa xác minh đầy đủ đường cấm xe máy tại Việt Nam."
            RideVehicle.PASSENGER_CAR -> "Ô TÔ CON · tuyến đường bộ cơ giới tham khảo; cần tuân thủ biển báo, hạn chế tải trọng và phí đường bộ thực tế."
            RideVehicle.LARGE_VEHICLE -> "XE LỚN · đã tách cấu hình phương tiện; máy chủ tuyến công khai hiện chưa áp dụng kích thước/tải trọng vào phép tính."
            else -> "XE ĐẠP · BRouter Trekking / MTB / E-bike"
        }, color = if (vehicleMode == RideVehicle.LARGE_VEHICLE.label || vehicleMode == RideVehicle.MOTORCYCLE.label) Color(0xFFFFC857) else Lime, fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("OSM" to "Đường phố", "CYCLE" to "Xe đạp", "TERRAIN" to "Địa hình", "SATELLITE" to "Vệ tinh", "HOT" to "OSM HOT").forEach { (key, label) ->
                FilterChip(
                    selected = mapLayer == key,
                    onClick = { mapLayer = key; mapPrefs.edit().putString("map_layer", key).apply(); mapRefreshToken++ },
                    label = { Text(label, fontSize = 10.sp) }
                )
            }
        }
        // The map gets the largest part of the screen so the rider can inspect roads first.
        key(mapRefreshToken) {
            OSMRouteMap(
                live.points,
                Modifier.fillMaxWidth().weight(1.15f).clip(RoundedCornerShape(18.dp)).background(Ink),
                routePoints = route,
                offlineMode = offlineMode,
                mapLayer = mapLayer,
                // Avoid a second osmdroid GPS provider while the foreground ride service records.
                locationPermissionGranted = locationGranted && !live.recording,
                focusLocation = currentGeoPoint,
                focusToken = focusLocationToken
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { mapRefreshToken++ }) { Text("TẢI LẠI", color = Lime, fontSize = 10.sp) }
            TextButton(onClick = {
                val target = currentGeoPoint?.let { "https://www.google.com/maps/search/?api=1&query=${it.latitude},${it.longitude}" }
                    ?: "https://www.google.com/maps"
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
            }) { Text("GOOGLE MAPS", color = Lime, fontSize = 10.sp) }
            TextButton(onClick = { mbTilesPicker.launch(arrayOf("*/*")) }) { Text("NHẬP MBTILES", color = Lime, fontSize = 10.sp) }
            TextButton(onClick = { offlineMode = !offlineMode; mapPrefs.edit().putBoolean("offline_mode", offlineMode).apply(); mapRefreshToken++ }) { Text(if (offlineMode) "OFFLINE: BẬT" else "OFFLINE: TẮT", color = if (offlineMode) SportOrange else Lime, fontSize = 10.sp) }
        }
        if (offlineMapLabel.isNotBlank()) Text("Bản đồ ngoại tuyến: $offlineMapLabel", color = Lime, fontSize = 10.sp)
        Text(if (offlineMode) "Đang tắt kết nối tile mạng; chỉ hiển thị dữ liệu MBTiles/cache đã có." else "Có thể nhập tệp MBTiles hợp pháp để dùng bản đồ khi mất mạng.", color = Color.LightGray, fontSize = 9.sp)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("QUẢN LÝ BẢN ĐỒ OFFLINE", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    TextButton(onClick = { scope.launch { offlinePacks = withContext(Dispatchers.IO) { OfflineMapPackManager.list(context) } } }) {
                        Text("LÀM MỚI", color = Lime, fontSize = 9.sp)
                    }
                }
                if (offlinePacks.isEmpty()) {
                    Text("Chưa có gói MBTiles. Nhập tệp bản đồ được cấp phép để sử dụng khi mất mạng.", color = Color.LightGray, fontSize = 10.sp)
                } else {
                    offlinePacks.forEach { pack ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(pack.displayName?.takeIf { it.isNotBlank() } ?: pack.fileName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pack.sizeLabel()} · ${pack.tileCount} tiles · zoom ${pack.minZoom ?: "?"}–${pack.maxZoom ?: "?"}", color = Color.LightGray, fontSize = 9.sp)
                                pack.attribution?.takeIf { it.isNotBlank() }?.let { Text("Nguồn: $it", color = Color.Gray, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            }
                            TextButton(onClick = { packPendingDelete = pack }) { Text("XÓA", color = SportOrange, fontSize = 9.sp) }
                        }
                        HorizontalDivider(color = SportLine)
                    }
                }
                Text("osmdroid tự đọc các tệp .mbtiles trong thư mục bản đồ. Sau khi nhập/xóa, tải lại bản đồ. Chế độ OFFLINE chặn tải tile qua mạng.", color = Color.Gray, fontSize = 9.sp)
            }
        }
        if (vehicleMode == "Xe đạp") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Trekking", "Fastbike", "MTB", "E-bike").forEach { type ->
                    FilterChip(selected = routeBikeType == type, onClick = { routeBikeType = type }, label = { Text(type, fontSize = 10.sp) })
                }
            }
        } else if (vehicleMode == RideVehicle.LARGE_VEHICLE.label) {
            Text("KÍCH THƯỚC XE LỚN · lưu để chuẩn bị cho bộ định tuyến có hỗ trợ giới hạn phương tiện", color = Lime, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = largeVehicleHeight, onValueChange = { largeVehicleHeight = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Cao cm") }, singleLine = true)
                OutlinedTextField(value = largeVehicleWidth, onValueChange = { largeVehicleWidth = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), label = { Text("Rộng cm") }, singleLine = true)
                OutlinedTextField(value = largeVehicleWeight, onValueChange = { largeVehicleWeight = it.filter(Char::isDigit).take(5) }, modifier = Modifier.weight(1f), label = { Text("Tải kg") }, singleLine = true)
            }
            OutlinedButton(onClick = {
                val dimensions = LargeVehicleDimensions(largeVehicleHeight.toIntOrNull() ?: -1, largeVehicleWidth.toIntOrNull() ?: -1, largeVehicleWeight.toIntOrNull() ?: -1)
                if (dimensions.isValid()) {
                    largeVehiclePrefs.edit().putString("height_cm", largeVehicleHeight).putString("width_cm", largeVehicleWidth).putString("weight_kg", largeVehicleWeight).apply()
                    message = "Đã lưu kích thước xe lớn. Lưu ý: máy chủ định tuyến hiện tại chưa dùng các thông số này để loại đường."
                } else message = "Thông số chưa hợp lệ: cao 100–600 cm, rộng 100–300 cm, tải 500–60.000 kg."
            }, modifier = Modifier.fillMaxWidth()) { Text("LƯU THÔNG SỐ XE LỚN", color = Lime, fontSize = 10.sp) }
            Text("Cảnh báo an toàn: tuyến OSRM dự phòng chưa xác minh cầu thấp, đường hẹp, tải trọng hoặc đường cấm xe lớn. Không dùng tuyến này làm căn cứ duy nhất để lưu thông.", color = Color(0xFFFFC857), fontSize = 9.sp)
        } else {
            Text("Xe máy / ô tô con: dùng mạng đường cơ giới tham khảo. Hạn chế riêng theo loại xe tại Việt Nam chưa được xác minh đầy đủ.", color = Color(0xFFFFC857), fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                if (!locationGranted) {
                    locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                } else {
                    origin = "Vị trí hiện tại"
                    val fix = try {
                        @Suppress("MissingPermission")
                        locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                            ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    } catch (_: Exception) { null }
                    if (fix != null) {
                        currentGeoPoint = GeoPoint(fix.latitude, fix.longitude)
                        focusLocationToken++
                        message = "Đã lấy vị trí hiện tại · độ chính xác khoảng ${fix.accuracy.toInt()} m"
                    } else {
                        // Keep the live location listener active; the map will center
                        // automatically when the first fresh GPS/network fix arrives.
                        focusLocationToken++
                        message = "Đang tìm GPS… bản đồ sẽ tự căn giữa khi nhận được tín hiệu. Hãy bật Vị trí và ra nơi thoáng."
                    }
                }
            }, modifier = Modifier.weight(1f)) { Text(if (locationGranted) "LẤY VỊ TRÍ HIỆN TẠI" else "CẤP QUYỀN GPS", color = Lime, fontSize = 10.sp) }
            OutlinedButton(onClick = { gpxPicker.launch(arrayOf("application/gpx+xml", "application/xml", "text/xml", "*/*")) }, modifier = Modifier.weight(1f)) { Text(if (importedGpx) "ĐỔI GPX" else "NHẬP TUYẾN GPX", color = Lime, fontSize = 10.sp) }
        }
        if (deviationMessage.isNotBlank()) Text(deviationMessage, color = if (deviationMessage.startsWith("Lệch")) Color(0xFFFFB74D) else Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        if (gpsAccuracyMeters > 50f) Text("CẢNH BÁO GPS: sai số khoảng ${gpsAccuracyMeters.toInt()} m · hãy ra nơi thoáng", color = SportOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = origin, onValueChange = { origin = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Điểm đi / địa chỉ xuất phát") }, singleLine = true)
        OutlinedTextField(value = destination, onValueChange = { destination = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Điểm đến") }, singleLine = true)
        Button(onClick = {
            if (origin.isBlank() || destination.isBlank()) { message = "Vui lòng nhập đủ điểm đi và điểm đến."; return@Button }
            loading = true; message = "Đang tìm địa điểm và tính tuyến…"
            destinationPoint = null; arrivalPolicy.reset(); destinationArrived = false; guidanceEngine.reset()
            val routeOriginPoint = currentGeoPoint
            scope.launch {
                try {
                    var resolvedDestination: GeoPoint? = null
                    val calculated = withContext(Dispatchers.IO) {
                        fun geocode(q: String): Pair<Double, Double> {
                            if (q.equals("Vị trí hiện tại", ignoreCase = true) || q.equals("current location", ignoreCase = true)) {
                                val point = routeOriginPoint ?: error("Chưa có vị trí hiện tại. Hãy bấm LẤY VỊ TRÍ HIỆN TẠI trước.")
                                return point.latitude to point.longitude
                            }
                            val encoded = URLEncoder.encode(q, "UTF-8")
                            val conn = (URL("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=$encoded").openConnection() as HttpURLConnection)
                            conn.setRequestProperty("User-Agent", "VutaRide/1.2 (Android; com.vutaride.app)")
                            conn.connectTimeout = 12000; conn.readTimeout = 12000
                            val arr = org.json.JSONArray(conn.inputStream.bufferedReader().use { it.readText() }); conn.disconnect()
                            if (arr.length() == 0) error("Không tìm thấy địa chỉ: $q")
                            val item = arr.getJSONObject(0)
                            return item.getString("lat").toDouble() to item.getString("lon").toDouble()
                        }
                        val a = geocode(origin); val b = geocode(destination)
                        resolvedDestination = GeoPoint(b.first, b.second)
                        if (vehicleMode == "Xe đạp") {
                            val profile = if (routeBikeType == "E-bike") "fastbike" else routeBikeType.lowercase(Locale.ROOT)
                            val url = "https://brouter.de/brouter?lonlats=${a.second},${a.first}|${b.second},${b.first}&profile=$profile&alternativeidx=0&format=geojson"
                            val conn = URL(url).openConnection() as HttpURLConnection
                            conn.connectTimeout = 20000; conn.readTimeout = 30000
                            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }); conn.disconnect()
                            val coords = json.getJSONArray("features").getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates")
                            CalculatedRoute((0 until coords.length()).map { i -> val c = coords.getJSONArray(i); GeoPoint(c.getDouble(1), c.getDouble(0)) })
                        } else {
                            // Shared public OSRM driving graph is a fallback for motorized modes.
                            // It does NOT apply motorcycle-specific legality or large-vehicle dimensions.
                            val url = "https://router.project-osrm.org/route/v1/driving/${a.second},${a.first};${b.second},${b.first}?overview=full&geometries=geojson&steps=true"
                            val conn = URL(url).openConnection() as HttpURLConnection
                            conn.connectTimeout = 20000; conn.readTimeout = 30000
                            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }); conn.disconnect()
                            if (json.optString("code") != "Ok") error("Nhà cung cấp không tìm được tuyến phù hợp")
                            val routeObject = json.getJSONArray("routes").getJSONObject(0)
                            val coords = routeObject.getJSONObject("geometry").getJSONArray("coordinates")
                            val durationMinutes = if (routeObject.has("duration")) kotlin.math.ceil(routeObject.getDouble("duration") / 60.0).toInt().coerceAtLeast(1) else null
                            CalculatedRoute(
                                (0 until coords.length()).map { i -> val c = coords.getJSONArray(i); GeoPoint(c.getDouble(1), c.getDouble(0)) },
                                durationMinutes,
                                providerProfile = "OSRM driving (shared fallback)",
                                restrictionsVerified = false
                            )
                        }
                    }
                    destinationPoint = resolvedDestination
                    route = calculated.points; routeDurationMinutes = calculated.providerDurationMinutes; guidanceEngine.reset(); arrivalPolicy.reset(); destinationArrived = false; importedGpx = false; navigationEngine.reset()
                    message = if (calculated.points.isNotEmpty()) {
                        when (RideVehicle.fromLabel(vehicleMode)) {
                            RideVehicle.MOTORCYCLE -> "Đã có tuyến tham khảo · chưa xác minh toàn bộ đường cấm xe máy tại Việt Nam. Hãy kiểm tra biển báo."
                            RideVehicle.LARGE_VEHICLE -> "Đã có tuyến dự phòng · chưa áp dụng chiều cao/tải trọng xe lớn. Không xem đây là tuyến xe tải đã kiểm chứng."
                            RideVehicle.PASSENGER_CAR -> "Đã có tuyến ô tô con tham khảo · hãy kiểm tra biển báo và hạn chế thực tế."
                            else -> "Đã tìm thấy tuyến xe đạp · ${calculated.points.size} điểm đường."
                        }
                    } else "Không tìm thấy tuyến phù hợp."
                } catch (e: Exception) { route = emptyList(); routeDurationMinutes = null; message = "Không thể tìm tuyến: ${e.message ?: "lỗi kết nối"}" }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
            Text(if (loading) "ĐANG TÌM ĐƯỜNG…" else "TÌM ĐƯỜNG · $vehicleMode", color = Ink, fontWeight = FontWeight.Bold)
        }
        Text(message, color = if (route.isNotEmpty()) Lime else Color.LightGray, fontSize = 11.sp)
        if (rerouting) Text("ĐANG TỰ ĐỘNG TÌM LẠI TUYẾN…", color = Color(0xFFFFC857), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(trafficAlertStatus, color = Color(0xFFFFC857), fontSize = 9.sp)
        OutlinedButton(
            onClick = {
                val current = currentGeoPoint
                if (current == null) {
                    fuelStationMessage = "Chưa có GPS. Hãy bấm LẤY VỊ TRÍ HIỆN TẠI trước."
                } else {
                    fuelStationLoading = true
                    fuelStationMessage = if (route.size > 1) "Đang tìm trạm dọc hành lang tuyến…" else "Đang tìm trạm trong bán kính khoảng 6 km…"
                    val routeSnapshot = route.toList()
                    scope.launch {
                        try {
                            val found = withContext(Dispatchers.IO) {
                                val query = FuelStationEngine.overpassQuery(current, routeSnapshot)
                                val endpoints = listOf("https://overpass-api.de/api/interpreter", "https://overpass.kumi.systems/api/interpreter")
                                var lastError: Exception? = null
                                for (endpoint in endpoints) {
                                    var connection: HttpURLConnection? = null
                                    try {
                                        connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                                            requestMethod = "POST"
                                            connectTimeout = 12000
                                            readTimeout = 30000
                                            doOutput = true
                                            setRequestProperty("User-Agent", "VutaRide/${BuildConfig.VERSION_NAME} (Android; ${context.packageName})")
                                            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                                            setRequestProperty("Accept", "application/json")
                                        }
                                        connection.outputStream.use { output ->
                                            output.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray(Charsets.UTF_8))
                                        }
                                        val code = connection.responseCode
                                        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                                        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                                        if (code !in 200..299) throw IllegalStateException("Overpass HTTP $code")
                                        return@withContext FuelStationEngine.rank(FuelStationEngine.parse(body), current, routeSnapshot)
                                    } catch (e: Exception) {
                                        lastError = e
                                    } finally { connection?.disconnect() }
                                }
                                throw lastError ?: IllegalStateException("Không kết nối được dữ liệu trạm xăng/dầu")
                            }
                            fuelStations = found
                            fuelStationMessage = if (found.isEmpty()) {
                                "Không tìm thấy trạm được gắn thẻ trong vùng tìm kiếm. Dữ liệu OSM có thể chưa đầy đủ."
                            } else if (routeSnapshot.size > 1) {
                                "Tìm thấy ${found.size} trạm · ưu tiên trạm cách tuyến không quá 1,2 km. Khoảng cách là ước tính hình học."
                            } else "Tìm thấy ${found.size} trạm trong vùng tìm kiếm · khoảng cách đường chim bay, không phải đường đi thực tế."
                        } catch (e: Exception) {
                            fuelStations = emptyList()
                            fuelStationMessage = "Không tải được dữ liệu trạm: ${e.message ?: "lỗi mạng"}"
                        } finally { fuelStationLoading = false }
                    }
                }
            },
            enabled = !fuelStationLoading,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (fuelStationLoading) "ĐANG TÌM TRẠM…" else if (route.size > 1) "TÌM TRẠM XĂNG/DẦU TRÊN TUYẾN" else "TÌM TRẠM XĂNG/DẦU GẦN ĐÂY", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
        if (fuelStations.isNotEmpty() || fuelStationMessage != "Chưa tìm trạm nhiên liệu") {
            Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TRẠM NHIÊN LIỆU", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FuelStationFilter.values().forEach { option ->
                            FilterChip(selected = fuelStationFilter == option, onClick = { fuelStationFilter = option }, label = { Text(option.label, fontSize = 10.sp) })
                        }
                    }
                    Text(fuelStationMessage, color = Color.LightGray, fontSize = 10.sp)
                    val visibleStations = FuelStationEngine.filter(fuelStations, fuelStationFilter).take(12)
                    if (visibleStations.isEmpty() && fuelStations.isNotEmpty()) {
                        Text("Không có trạm khớp bộ lọc theo dữ liệu đã gắn thẻ.", color = Color.LightGray, fontSize = 10.sp)
                    }
                    visibleStations.forEachIndexed { index, station ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}. ${station.name}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Text(if (route.size > 1 && station.distanceFromRouteMeters <= 1200.0) "TRÊN TUYẾN" else "GẦN ĐÂY", color = if (route.size > 1 && station.distanceFromRouteMeters <= 1200.0) Lime else Color(0xFFFFC857), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(station.fuelDescription, color = Color.LightGray, fontSize = 9.sp)
                            val distanceLabel = if (route.size > 1 && station.distanceFromRouteMeters <= 1200.0) {
                                if (station.routeProgressKm >= -0.5) "Cách tuyến ${station.distanceFromRouteMeters.toInt()} m · phía trước khoảng %.1f km".format(Locale.US, station.routeProgressKm.coerceAtLeast(0.0))
                                else "Cách tuyến ${station.distanceFromRouteMeters.toInt()} m · có thể nằm phía sau khoảng %.1f km".format(Locale.US, kotlin.math.abs(station.routeProgressKm))
                            } else "Cách vị trí hiện tại khoảng %.1f km (đường chim bay)".format(Locale.US, station.distanceFromUserKm)
                            Text(distanceLabel, color = Lime, fontSize = 9.sp)
                            station.brand?.let { Text("Thương hiệu: $it", color = Color.Gray, fontSize = 9.sp) }
                            station.openingHours?.let { Text("Giờ hoạt động (OSM): $it", color = Color.Gray, fontSize = 9.sp) }
                            TextButton(onClick = {
                                val mapUrl = "https://www.google.com/maps/search/?api=1&query=${station.latitude},${station.longitude}"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapUrl))) }
                            }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)) {
                                Text("MỞ VỊ TRÍ TRÊN GOOGLE MAPS", color = Lime, fontSize = 9.sp)
                            }
                        }
                        if (index != visibleStations.lastIndex) HorizontalDivider(color = SportLine)
                    }
                    Text("Nguồn: OpenStreetMap / Overpass · dữ liệu cộng đồng, có thể thiếu hoặc cũ. Nhãn xăng/diesel chỉ hiện khi OSM ghi rõ. Khoảng cách không phải chỉ dẫn đường lái xe; hãy kiểm tra thực tế.", color = Color(0xFFFFC857), fontSize = 9.sp)
                }
            }
        }
        if (route.size > 1) {
            val navigationPosition = live.points.lastOrNull() ?: currentGeoPoint
            val nextTurn = navigationPosition?.let { upcomingTurn(it, route) }
            val remainingMeters = navigationPosition?.let { routeDistanceRemainingMeters(it, route) } ?: Double.NaN
            val remainingLabel = if (remainingMeters.isFinite()) {
                if (remainingMeters >= 1000.0) String.format(Locale.US, "%.1f km", remainingMeters / 1000.0)
                else "${remainingMeters.toInt()} m"
            } else "—"
            val turnGlyph = when (nextTurn?.direction) { "trái" -> "↰"; "phải" -> "↱"; else -> "↑" }
            Surface(
                color = Color(0xFF101A22),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (destinationArrived) Lime else SportLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("DẪN ĐƯỜNG TRỰC TIẾP", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(
                            when { destinationArrived -> "ĐÃ ĐẾN NƠI"; rerouting -> "ĐANG TÌM LẠI TUYẾN"; live.recording -> "ĐANG DI CHUYỂN"; else -> "ĐANG XEM TUYẾN" },
                            color = if (destinationArrived) Lime else Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(color = Color(0xFF20313D), shape = RoundedCornerShape(16.dp), modifier = Modifier.size(76.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (destinationArrived) "✓" else turnGlyph, color = Lime, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                when { destinationArrived -> "Bạn đã đến điểm đích"; nextTurn != null -> "Rẽ ${nextTurn.direction}"; else -> "Tiếp tục theo tuyến" },
                                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
                            )
                            Text(
                                when { destinationArrived -> "Hãy dừng xe ở vị trí an toàn."; nextTurn != null -> "Trong khoảng ${nextTurn.distanceMeters} m"; else -> "Chưa phát hiện khúc rẽ tiếp theo trong phạm vi hướng dẫn." },
                                color = Color.LightGray, fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = SportLine)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("CÒN LẠI", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(remainingLabel, color = Lime, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("GPS", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            val shownAccuracy = if (live.recording) live.accuracyMeters else gpsAccuracyMeters
                            Text(if (shownAccuracy > 0f) "±${shownAccuracy.toInt()} m" else "Chưa rõ", color = if (shownAccuracy > 35f) Color(0xFFFFC857) else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    val gpsStatus = GpsSignalPolicy.evaluate(if (live.recording) live.accuracyMeters else gpsAccuracyMeters, gpsAgeMillis)
                    Text(
                        gpsStatus.label,
                        color = when (gpsStatus) { GpsSignalStatus.GOOD -> Lime; GpsSignalStatus.WEAK -> Color(0xFFFFC857); else -> Color(0xFFFF8A80) },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            val distanceKm = route.zipWithNext().sumOf { (a, b) ->
                val r = 6371000.0
                val lat1 = Math.toRadians(a.latitude); val lat2 = Math.toRadians(b.latitude)
                val dLat = lat2 - lat1; val dLon = Math.toRadians(b.longitude - a.longitude)
                val h = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) + kotlin.math.cos(lat1) * kotlin.math.cos(lat2) * kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
                2 * r * kotlin.math.asin(kotlin.math.sqrt(h))
            } / 1000.0
            Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("QUÃNG ĐƯỜNG", color = Color.LightGray, fontSize = 9.sp); Text(String.format(Locale.US, "%.1f km", distanceKm), color = Lime, fontWeight = FontWeight.Bold) }
                    Column(horizontalAlignment = Alignment.End) { Text("THỜI GIAN ƯỚC TÍNH", color = Color.LightGray, fontSize = 9.sp); Text("${routeDurationMinutes ?: estimateRouteMinutes(distanceKm, RideVehicle.fromLabel(vehicleMode))} phút${if (routeDurationMinutes != null) " · từ máy chủ tuyến" else " · ước tính"}", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Text(
            when (mapLayer) {
                "CYCLE" -> "Bản đồ xe đạp CyclOSM · © OpenStreetMap contributors"
                "TERRAIN" -> "Địa hình OpenTopoMap · © OpenStreetMap contributors"
                "SATELLITE" -> "Ảnh vệ tinh Esri World Imagery · Esri và các nhà cung cấp dữ liệu"
                "HOT" -> "OSM Humanitarian · © OpenStreetMap contributors"
                else -> "© OpenStreetMap contributors"
            } + " · Tuyến tham khảo, luôn tuân thủ biển báo thực tế.",
            color = Color.LightGray, fontSize = 9.sp
        )
        }
    }
    packPendingDelete?.let { pack ->
        AlertDialog(
            onDismissRequest = { packPendingDelete = null },
            title = { Text("Xóa bản đồ offline?") },
            text = { Text("Bạn có chắc muốn xóa ${pack.fileName}? Hành động này không thể hoàn tác.") },
            confirmButton = {
                TextButton(onClick = {
                    packPendingDelete = null
                    scope.launch {
                        val removed = withContext(Dispatchers.IO) { OfflineMapPackManager.delete(context, pack.fileName) }
                        offlinePacks = withContext(Dispatchers.IO) { OfflineMapPackManager.list(context) }
                        mapRefreshToken++
                        message = if (removed) "Đã xóa gói ${pack.fileName}." else "Không thể xóa gói bản đồ này."
                    }
                }) { Text("XÓA", color = SportOrange) }
            },
            dismissButton = { TextButton(onClick = { packPendingDelete = null }) { Text("HỦY") } }
        )
    }
}

private data class FamilyContact(val id: String, val name: String, val destination: String)
private data class FamilyShare(val id: String, val contactName: String, val expiresAt: String, val revoked: Boolean, val accessCount: Int, val lastAccess: String)

private fun cloudApi(base: String, token: String, path: String, method: String = "GET", body: JSONObject? = null): JSONObject {
    require(base.startsWith("https://")) { "Chỉ hỗ trợ HTTPS" }
    val conn = (URL(base.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
        requestMethod = method; connectTimeout = 10000; readTimeout = 10000
        setRequestProperty("Authorization", "Bearer $token"); setRequestProperty("Accept", "application/json")
        if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8") }
    }
    try {
        if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: "{}"
        if (code !in 200..299) throw IllegalStateException("Máy chủ trả HTTP $code: $text")
        return JSONObject(text)
    } finally { conn.disconnect() }
}

@Composable
private fun CloudShareScreen(live: LiveRide, sessionId: String, sendStatus: String, accessToken: String, onAccessTokenChange: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("vutaride_cloud", Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "") ?: "") }
    var enabled by remember { mutableStateOf(prefs.getBoolean("share_enabled", false)) }
    var showContract by remember { mutableStateOf(false) }
    var shareLinkStatus by remember { mutableStateOf("Chưa tạo liên kết chia sẻ") }
    var familyName by remember { mutableStateOf("") }
    var familyDestination by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(emptyList<FamilyContact>()) }
    var shares by remember { mutableStateOf(emptyList<FamilyShare>()) }
    var accessLogStatus by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf(accessToken.ifBlank { CloudTokenVault.read(context) }) }
    val base = endpoint.trim().removeSuffix("/locations").trimEnd('/')
    LaunchedEffect(live.recording) { if (!live.recording) enabled = prefs.getBoolean("share_enabled", false) }

    fun refreshLists() {
        if (tokenInput.isBlank() || !base.startsWith("https://")) return
        scope.launch {
            loading = true
            try {
                val result = withContext(Dispatchers.IO) {
                    val c = cloudApi(base, tokenInput, "/contacts")
                    val sh = if (sessionId.isNotBlank()) cloudApi(base, tokenInput, "/sessions/$sessionId/shares") else JSONObject().put("shares", org.json.JSONArray())
                    Pair(c, sh)
                }
                val cArray = result.first.optJSONArray("contacts") ?: org.json.JSONArray()
                contacts = (0 until cArray.length()).map { i -> cArray.getJSONObject(i).let { FamilyContact(it.optString("id"), it.optString("name"), it.optString("destination")) } }
                val sArray = result.second.optJSONArray("shares") ?: org.json.JSONArray()
                shares = (0 until sArray.length()).map { i -> sArray.getJSONObject(i).let { FamilyShare(it.optString("share_id"), it.optString("contact_name", "Liên kết"), it.optString("expires_at"), !it.isNull("revoked_at"), it.optInt("access_count"), it.optString("last_access_at")) } }
                shareLinkStatus = "Đã tải danh sách người thân và liên kết"
            } catch (e: Exception) { shareLinkStatus = e.message ?: "Không tải được dữ liệu" }
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Share, null, tint = Lime, modifier = Modifier.size(25.dp))
                    Text("FAMILY SAFETY · LIVE TRACKING", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                Text("Theo dõi nền bằng dịch vụ GPS có thông báo thường trực. Máy chủ chỉ nhận vị trí khi bạn bật chia sẻ.", color = Color.LightGray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CẤU HÌNH MÁY CHỦ HTTPS", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, modifier = Modifier.fillMaxWidth(), singleLine = false, label = { Text("https://tenmien.vn/api/v1/locations") })
                OutlinedTextField(value = tokenInput, onValueChange = { tokenInput = it; onAccessTokenChange(it) }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text("Bearer token") }, supportingText = { Text("Token được mã hóa bằng Android Keystore trên thiết bị.") })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("CHO PHÉP CHIA SẺ VỊ TRÍ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Gửi tọa độ mỗi 15 giây ngay cả khi ứng dụng ở nền", color = Color.Gray, fontSize = 10.sp)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Button(onClick = {
                    if (enabled && (!endpoint.trim().startsWith("https://") || tokenInput.isBlank())) {
                        android.widget.Toast.makeText(context, "Cần endpoint HTTPS và Bearer token.", android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        prefs.edit().putString("endpoint", endpoint.trim()).putBoolean("share_enabled", enabled).apply()
                        CloudTokenVault.save(context, tokenInput)
                        android.widget.Toast.makeText(context, "Đã lưu cấu hình an toàn.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                    Text("LƯU CẤU HÌNH", color = Ink, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { refreshLists() }, enabled = !loading && tokenInput.isNotBlank() && base.startsWith("https://"), modifier = Modifier.fillMaxWidth()) {
                    Text(if (loading) "ĐANG TẢI…" else "TẢI NGƯỜI THÂN & NHẬT KÝ")
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("NGƯỜI THÂN ĐƯỢC PHÉP NHẬN LIÊN KẾT", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                OutlinedTextField(value = familyName, onValueChange = { familyName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Tên người thân") })
                OutlinedTextField(value = familyDestination, onValueChange = { familyDestination = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Số điện thoại hoặc email (ghi chú)") })
                Button(onClick = {
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { cloudApi(base, tokenInput, "/contacts", "POST", JSONObject().put("name", familyName).put("destination", familyDestination)) }
                            familyName = ""; familyDestination = ""; refreshLists()
                        } catch (e: Exception) { shareLinkStatus = e.message ?: "Không thêm được người thân" }
                    }
                }, enabled = familyName.isNotBlank() && familyDestination.isNotBlank() && tokenInput.isNotBlank() && base.startsWith("https://"), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                    Text("THÊM NGƯỜI THÂN", color = Ink, fontWeight = FontWeight.Bold)
                }
                contacts.forEach { contact ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(contact.name, color = Color.White, fontWeight = FontWeight.Bold); Text(contact.destination, color = Color.Gray, fontSize = 10.sp) }
                        TextButton(onClick = {
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) { cloudApi(base, tokenInput, "/sessions/$sessionId/share", "POST", JSONObject().put("expires_in_hours", 12).put("contact_id", contact.id)) }
                                    val link = result.optString("url")
                                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Liên kết theo dõi VutaRide: $link") }
                                    context.startActivity(Intent.createChooser(send, "Gửi cho ${contact.name}"))
                                    refreshLists()
                                } catch (e: Exception) { shareLinkStatus = e.message ?: "Không tạo được liên kết" }
                            }
                        }, enabled = live.recording && sessionId.isNotBlank()) { Text("TẠO LINK", color = Lime) }
                        TextButton(onClick = {
                            scope.launch { try { withContext(Dispatchers.IO) { cloudApi(base, tokenInput, "/contacts/${contact.id}", "DELETE") }; refreshLists() } catch (e: Exception) { shareLinkStatus = e.message ?: "Lỗi" } }
                        }) { Text("XÓA", color = SportOrange) }
                    }
                }
                if (contacts.isEmpty()) Text("Chưa có người thân. Thêm người thân trước khi tạo liên kết.", color = Color.Gray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LIÊN KẾT & NHẬT KÝ TRUY CẬP", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("${shares.size} liên kết trong phiên hiện tại", color = Color.Gray, fontSize = 10.sp)
                shares.forEach { share ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(share.contactName, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("${if (share.revoked) "Đã thu hồi" else "Còn hiệu lực / hết hạn theo thời gian"} · ${share.accessCount} lượt truy cập", color = if (share.revoked) SportOrange else Color.LightGray, fontSize = 10.sp)
                                if (share.lastAccess.isNotBlank()) Text("Truy cập gần nhất: ${share.lastAccess}", color = Color.Gray, fontSize = 9.sp)
                            }
                            TextButton(onClick = {
                                scope.launch { try { withContext(Dispatchers.IO) { cloudApi(base, tokenInput, "/shares/${share.id}/revoke", "POST", JSONObject()) }; refreshLists() } catch (e: Exception) { shareLinkStatus = e.message ?: "Lỗi thu hồi" } }
                            }, enabled = !share.revoked) { Text("THU HỒI", color = SportOrange) }
                            TextButton(onClick = {
                                scope.launch { try {
                                    val logs = withContext(Dispatchers.IO) { cloudApi(base, tokenInput, "/shares/${share.id}/access-logs") }
                                    val entries = logs.optJSONArray("logs") ?: org.json.JSONArray()
                                    val recent = (0 until minOf(entries.length(), 5)).joinToString("\n") { i ->
                                        val entry = entries.getJSONObject(i)
                                        "${entry.optString("accessed_at")} · ${entry.optString("user_agent", "Trình duyệt") .take(70)}"
                                    }
                                    accessLogStatus = "${share.contactName}: ${entries.length()} lượt mở trang\n$recent\nĐịa chỉ IP chỉ lưu dưới dạng mã băm."
                                } catch (e: Exception) { accessLogStatus = e.message ?: "Không đọc được nhật ký" } }
                            }) { Text("NHẬT KÝ", color = Lime) }
                        }
                    }
                    HorizontalDivider(color = SportLine)
                }
                Text(accessLogStatus, color = Color.LightGray, fontSize = 10.sp)
                Text(shareLinkStatus, color = Color.Gray, fontSize = 10.sp)
                Text("Mã phiên: ${if (sessionId.isBlank()) "Chưa có chuyến đi" else sessionId}", color = Color.Gray, fontSize = 9.sp)
            }
        }
        Surface(color = Color(0xFF352321), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportOrange)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("LƯU Ý QUYỀN RIÊNG TƯ", color = SportOrange, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                Text("• Người có liên kết có thể xem vị trí đến khi liên kết hết hạn hoặc bị thu hồi. Danh sách người thân chỉ là sổ quản lý người nhận; máy chủ không xác minh danh tính người mở liên kết.\n• Khi kết thúc chuyến đi, ứng dụng tắt chia sẻ và yêu cầu máy chủ thu hồi toàn bộ liên kết của phiên. Nếu mất mạng, máy chủ có thể chưa nhận được lệnh thu hồi.\n• GPS chạy nền bằng Foreground Service và hiển thị thông báo thường trực. Android vẫn có thể hạn chế nếu người dùng buộc dừng ứng dụng hoặc tắt quyền vị trí.", color = Color.LightGray, fontSize = 10.sp)
                TextButton(onClick = { showContract = !showContract }) { Text(if (showContract) "ẨN API CONTRACT" else "XEM API CONTRACT", color = Lime) }
                if (showContract) Text("POST /api/v1/locations · POST /api/v1/sessions/:id/share · GET /api/v1/sessions/:id/shares · POST /api/v1/shares/:id/revoke · POST /api/v1/sessions/:id/stop · GET /api/v1/shares/:id/access-logs", color = Color.White, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun EmergencyCenterScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vutaride_safety", Context.MODE_PRIVATE) }
    var contactName by remember { mutableStateOf(prefs.getString("contact_name", "") ?: "") }
    var contactPhone by remember { mutableStateOf(prefs.getString("contact_phone", "") ?: "") }
    var saved by remember { mutableStateOf(false) }
    var point by remember { mutableStateOf<GeoPoint?>(null) }
    var fixTime by remember { mutableLongStateOf(0L) }
    var accuracy by remember { mutableFloatStateOf(0f) }
    var locationStatus by remember { mutableStateOf("Chưa cập nhật vị trí. Hãy lấy GPS trước khi chia sẻ.") }
    var loadingLocation by remember { mutableStateOf(false) }
    var sosCountdown by remember { mutableIntStateOf(0) }

    fun openDial(number: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Thiết bị không mở được ứng dụng Điện thoại.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun shareLocation() {
        val p = point
        if (p == null) {
            android.widget.Toast.makeText(context, "Hãy cập nhật vị trí GPS trước.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val link = "https://maps.google.com/?q=${p.latitude},${p.longitude}"
        val message = "Vị trí hiện tại của tôi qua VutaRide: $link"
        try {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message) }
            context.startActivity(Intent.createChooser(send, "Gửi định vị khẩn cấp"))
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Không tìm thấy ứng dụng chia sẻ phù hợp.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun composeEmergencySms() {
        val phone = contactPhone.trim()
        if (phone.length < 6) {
            android.widget.Toast.makeText(context, "Hãy lưu số người liên hệ khẩn cấp hợp lệ.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val p = point
        val locationText = p?.let { "https://maps.google.com/?q=${it.latitude},${it.longitude}" }
            ?: "Chưa lấy được vị trí GPS. Vui lòng gọi lại cho tôi."
        val body = "SOS VUTARIDE: Tôi cần hỗ trợ khẩn cấp. Vị trí: $locationText"
        try {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phone, null)).putExtra("sms_body", body))
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Không tìm thấy ứng dụng SMS.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(sosCountdown) {
        if (sosCountdown > 0) {
            delay(1_000L)
            if (sosCountdown == 1) {
                sosCountdown = 0
                composeEmergencySms()
            } else sosCountdown -= 1
        }
    }

    fun requestLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationStatus = "Cần cấp quyền vị trí để lấy tọa độ khẩn cấp."
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            locationStatus = "GPS và vị trí mạng đang tắt. Hãy bật Dịch vụ vị trí rồi thử lại."
            loadingLocation = false
            return
        }
        loadingLocation = true
        locationStatus = "Đang yêu cầu vị trí mới từ $provider…"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                @Suppress("MissingPermission")
                manager.getCurrentLocation(provider, null, context.mainExecutor) { location ->
                    loadingLocation = false
                    if (location != null) {
                        point = GeoPoint(location.latitude, location.longitude)
                        fixTime = location.time
                        accuracy = if (location.hasAccuracy()) location.accuracy else 0f
                        locationStatus = "Đã nhận vị trí mới · độ chính xác ${if (accuracy > 0f) "${accuracy.toInt()} m" else "chưa rõ"}."
                    } else locationStatus = "Chưa nhận được GPS mới. Hãy ra nơi thoáng và thử lại."
                }
            } else {
                @Suppress("MissingPermission")
                manager.requestSingleUpdate(provider, object : android.location.LocationListener {
                    override fun onLocationChanged(location: Location) {
                        loadingLocation = false
                        point = GeoPoint(location.latitude, location.longitude)
                        fixTime = location.time
                        accuracy = if (location.hasAccuracy()) location.accuracy else 0f
                        locationStatus = "Đã nhận vị trí mới · độ chính xác ${if (accuracy > 0f) "${accuracy.toInt()} m" else "chưa rõ"}."
                    }
                    @Deprecated("Deprecated by Android") override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }, android.os.Looper.getMainLooper())
            }
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (loadingLocation) {
                    loadingLocation = false
                    locationStatus = "Chưa nhận được vị trí mới. Hãy kiểm tra GPS và thử lại."
                }
            }, 15_000L)
        } catch (_: SecurityException) {
            loadingLocation = false
            locationStatus = "Quyền vị trí chưa được cấp. Hãy cấp quyền trong Cài đặt Android."
        } catch (_: Exception) {
            loadingLocation = false
            locationStatus = "Không thể lấy vị trí lúc này. Hãy bật GPS và thử lại."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) requestLocation()
        else locationStatus = "Bạn chưa cấp quyền vị trí. Không thể tạo định vị khẩn cấp."
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Color(0xFF352321), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportOrange)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = SportOrange, modifier = Modifier.size(28.dp))
                    Column {
                        Text("TRUNG TÂM KHẨN CẤP", color = SportOrange, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text("Gọi trợ giúp · Gửi định vị · SOS", color = Color.LightGray, fontSize = 10.sp)
                    }
                }
                Text("Các nút gọi sẽ mở trình quay số để bạn xác nhận. Tin nhắn SOS mở ứng dụng SMS với nội dung soạn sẵn; VutaRide không tự gọi hoặc tự gửi tin.", color = Color(0xFFE1D6D0), fontSize = 10.sp)
            }
        }

        Surface(color = Color(0xFF3A2020), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF6B5E))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SOS NHANH · CÓ THỜI GIAN HỦY", color = Color(0xFFFF8A80), fontWeight = FontWeight.Black, fontSize = 13.sp)
                Text(if (sosCountdown > 0) "Đang chuẩn bị mở SMS SOS sau $sosCountdown giây. Nhấn HỦY nếu kích hoạt nhầm." else "Khi đã lưu người liên hệ và cập nhật GPS, kích hoạt SOS sẽ đếm ngược 5 giây để bạn kịp hủy. Ứng dụng chỉ mở màn hình soạn SMS, không tự gửi tin.", color = Color(0xFFEADADA), fontSize = 10.sp)
                Button(onClick = { sosCountdown = if (sosCountdown > 0) 0 else 5 }, enabled = sosCountdown > 0 || (contactPhone.trim().length >= 6 && point != null), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6B5E), contentColor = Color.White)) {
                    Text(if (sosCountdown > 0) "HỦY SOS · $sosCountdown" else "KÍCH HOẠT SOS 5 GIÂY", fontWeight = FontWeight.Black)
                }
                if (contactPhone.isBlank()) Text("Cần lưu số liên hệ khẩn cấp bên dưới trước khi dùng SOS.", color = Color(0xFFFFC7B3), fontSize = 9.sp)
                if (point == null) Text("Cần lấy GPS mới để đính kèm vị trí.", color = Color(0xFFFFC7B3), fontSize = 9.sp)
            }
        }

        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("GỌI SỐ KHẨN CẤP", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                Text("Chọn đúng dịch vụ cần hỗ trợ. Cuộc gọi chỉ được thực hiện sau khi bạn xác nhận trên ứng dụng Điện thoại.", color = Color.LightGray, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencyNumberCard("112", "Cứu nạn", Modifier.weight(1f)) { openDial("112") }
                    EmergencyNumberCard("113", "Công an", Modifier.weight(1f)) { openDial("113") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencyNumberCard("114", "Cứu hỏa", Modifier.weight(1f)) { openDial("114") }
                    EmergencyNumberCard("115", "Cấp cứu", Modifier.weight(1f)) { openDial("115") }
                }
            }
        }

        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("NGƯỜI LIÊN HỆ KHẨN CẤP", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Tên người thân / người hỗ trợ") }, singleLine = true)
                OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Số điện thoại có mã quốc gia nếu cần") }, singleLine = true)
                Button(onClick = {
                    val normalized = contactPhone.trim()
                    if (normalized.length < 6) android.widget.Toast.makeText(context, "Vui lòng nhập số điện thoại hợp lệ.", android.widget.Toast.LENGTH_LONG).show()
                    else {
                        prefs.edit().putString("contact_name", contactName.trim()).putString("contact_phone", normalized).apply()
                        saved = true
                    }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)) {
                    Text("LƯU NGƯỜI LIÊN HỆ", fontWeight = FontWeight.Bold)
                }
                if (saved) Text("Đã lưu trên thiết bị này.", color = Lime, fontSize = 10.sp)
                OutlinedButton(onClick = { if (contactPhone.isNotBlank()) openDial(contactPhone.trim()) else android.widget.Toast.makeText(context, "Chưa có số liên hệ.", android.widget.Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Phone, null, tint = Lime); Spacer(Modifier.width(7.dp)); Text("GỌI NGƯỜI LIÊN HỆ", color = Lime)
                }
            }
        }

        Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("GỬI ĐỊNH VỊ KHẨN CẤP", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                Text(locationStatus, color = Color.LightGray, fontSize = 10.sp)
                if (point != null) {
                    val p = point!!
                    Text("${String.format(Locale.US, "%.6f", p.latitude)}, ${String.format(Locale.US, "%.6f", p.longitude)} · ${if (fixTime > 0) SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault()).format(Date(fixTime)) else "thời gian không rõ"}", color = Color.White, fontSize = 10.sp)
                    if (accuracy > 0f) Text("Độ chính xác ước tính: ${accuracy.toInt()} m", color = Color(0xFFB8C6CE), fontSize = 9.sp)
                    OSMRouteMap(points = listOf(p), modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(12.dp)), mapLayer = "OSM")
                }
                Button(onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (!fine && !coarse) locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    else requestLocation()
                }, enabled = !loadingLocation, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)) {
                    Text(if (loadingLocation) "ĐANG LẤY GPS…" else "CẬP NHẬT VỊ TRÍ GPS MỚI", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { shareLocation() }, enabled = point != null, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Share, null, tint = Lime); Spacer(Modifier.width(7.dp)); Text("CHIA SẺ ĐỊNH VỊ QUA ỨNG DỤNG", color = Lime)
                }
                OutlinedButton(onClick = { composeEmergencySms() }, enabled = contactPhone.trim().length >= 6 && point != null, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Warning, null, tint = SportOrange); Spacer(Modifier.width(7.dp)); Text("SOẠN SMS SOS KÈM ĐỊNH VỊ", color = SportOrange)
                }
            }
        }
        Text("Lưu ý: số khẩn cấp và khả năng kết nối phụ thuộc quốc gia, nhà mạng và thiết bị. Nếu không có GPS mới, đừng coi tọa độ cũ là vị trí hiện tại. Hãy đọc vị trí cho tổng đài nếu cần.", color = Color.Gray, fontSize = 9.sp)
    }
}

@Composable
private fun EmergencyNumberCard(number: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = onClick), color = Color(0xFF352321), shape = RoundedCornerShape(13.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportOrange)) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(number, color = Color.White, fontWeight = FontWeight.Black, fontSize = 23.sp)
            Text(label, color = Color(0xFFFFC7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SafetyScreen(live: LiveRide) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vutaride_safety", Context.MODE_PRIVATE) }
    var contactName by remember { mutableStateOf(prefs.getString("contact_name", "") ?: "") }
    var contactPhone by remember { mutableStateOf(prefs.getString("contact_phone", "") ?: "") }
    var currentPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var locationStatus by remember { mutableStateOf("Chưa lấy vị trí. Hãy cập nhật trước khi chia sẻ SOS.") }
    var saved by remember { mutableStateOf(false) }
    var sosCountdown by remember { mutableIntStateOf(0) }
    val safetyMonitor = remember { SafetyEventPolicy() }
    var safetySnapshot by remember { mutableStateOf(SafetyMonitorSnapshot(false, 0L, false, false)) }
    var lastSafetyEvent by remember { mutableStateOf(prefs.getString("last_safety_event", "") ?: "") }
    var backgroundSafetyEnabled by remember { mutableStateOf(prefs.getBoolean("background_monitor_enabled", true)) }

    LaunchedEffect(live.recording, live.speed, live.accuracyMeters, backgroundSafetyEnabled) {
        safetySnapshot = safetyMonitor.update(
            recording = backgroundSafetyEnabled && live.recording && !live.paused && !live.autoPaused,
            speedKmh = live.speed,
            accuracyMeters = live.accuracyMeters,
            nowElapsedMillis = android.os.SystemClock.elapsedRealtime()
        )
        if (safetySnapshot.newlyDetected) {
            val eventText = "Dừng liên tục ít nhất 5 phút · ${java.text.SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault()).format(Date())}"
            lastSafetyEvent = eventText
            prefs.edit().putString("last_safety_event", eventText).apply()
        }
    }

    fun acquireLastLocation(): GeoPoint? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null
        return try {
            @Suppress("MissingPermission")
            val candidates = manager.getProviders(true).mapNotNull { provider -> manager.getLastKnownLocation(provider) }
            candidates.maxByOrNull { it.time }?.let { GeoPoint(it.latitude, it.longitude) }
        } catch (_: Exception) { null }
    }

    // A cancellable safety countdown gives the rider time to stop a false alarm.
    LaunchedEffect(sosCountdown) {
        if (sosCountdown > 0) {
            kotlinx.coroutines.delay(1_000)
            if (sosCountdown == 1) {
                val phone = prefs.getString("contact_phone", "")?.trim().orEmpty()
                if (phone.isNotBlank()) {
                    val point = currentPoint ?: acquireLastLocation()
                    val mapText = point?.let { "https://maps.google.com/?q=${it.latitude},${it.longitude}" }
                        ?: "Chưa lấy được GPS; vui lòng gọi cho tôi để xác định vị trí."
                    val body = "SOS - Tôi cần hỗ trợ. Vị trí VutaRide: $mapText"
                    try {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phone, null)).putExtra("sms_body", body))
                    } catch (_: Exception) {
                        android.widget.Toast.makeText(context, "Không tìm thấy ứng dụng nhắn tin trên thiết bị.", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                sosCountdown = 0
            } else sosCountdown -= 1
        }
    }

    val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            currentPoint = acquireLastLocation()
            locationStatus = currentPoint?.let { "Đã lấy tọa độ gần nhất: ${String.format(Locale.US, "%.5f", it.latitude)}, ${String.format(Locale.US, "%.5f", it.longitude)}" }
                ?: "Đã có quyền vị trí nhưng thiết bị chưa có tọa độ gần nhất. Hãy bật GPS và thử lại ngoài trời."
        } else locationStatus = "Chưa được cấp quyền vị trí. Bạn có thể cấp quyền trong Cài đặt Android."
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SmartSafetyPanel()
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Lime, modifier = Modifier.size(26.dp))
                    Text("TRUNG TÂM AN TOÀN", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                Text("Thiết lập người liên hệ khẩn cấp và chia sẻ vị trí khi cần. VutaRide không tự gọi hoặc tự gửi tin nhắn.", color = Color.LightGray, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("GIÁM SÁT AN TOÀN NỀN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Tiếp tục theo dõi khi chuyển tab trong lúc ghi hành trình", color = Color.LightGray, fontSize = 9.sp)
                    }
                    Switch(checked = backgroundSafetyEnabled, onCheckedChange = { enabled ->
                        backgroundSafetyEnabled = enabled
                        prefs.edit().putBoolean("background_monitor_enabled", enabled).apply()
                    })
                }
            }
        }
        Surface(color = Color(0xFF202F35), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (safetySnapshot.longStopDetected) SportOrange else SportLine)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = if (safetySnapshot.longStopDetected) SportOrange else Lime)
                    Text("GIÁM SÁT AN TOÀN CHUYẾN ĐI", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
                val monitorMessage = when {
                    !live.recording -> "Bắt đầu ghi hành trình để bật giám sát dừng lâu."
                    live.paused || live.autoPaused -> "Hành trình đang tạm dừng; giám sát dừng lâu tạm ngưng."
                    live.accuracyMeters <= 0f || live.accuracyMeters > 35f -> "GPS chưa đủ tin cậy; tạm ngưng tính thời gian dừng để tránh cảnh báo sai."
                    safetySnapshot.longStopDetected -> "Bạn đã dừng liên tục ít nhất 5 phút. Hãy kiểm tra tình trạng và môi trường xung quanh."
                    safetySnapshot.monitoring -> "Đang dừng · ${(safetySnapshot.stoppedDurationMillis / 60_000L)} phút. Ngưỡng nhắc: 5 phút."
                    else -> "Đang chờ mẫu GPS ổn định để giám sát."
                }
                Text(monitorMessage, color = if (safetySnapshot.longStopDetected) SportOrange else Color.LightGray, fontSize = 11.sp)
                if (lastSafetyEvent.isNotBlank()) {
                    Text("SỰ KIỆN GẦN NHẤT: $lastSafetyEvent", color = Color(0xFFB8C6CE), fontSize = 9.sp)
                }
                Text("Giám sát chạy trong dịch vụ GPS khi hành trình đang ghi, kể cả khi chuyển tab. Cảnh báo GPS mất tín hiệu và dừng lâu chỉ hiển thị trên thiết bị; không tự gửi SOS, gọi điện hoặc chia sẻ vị trí.", color = Color.Gray, fontSize = 9.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("NGƯỜI LIÊN HỆ KHẨN CẤP", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Tên người liên hệ") }, singleLine = true)
                OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Số điện thoại") }, singleLine = true)
                Button(onClick = {
                    val normalized = contactPhone.trim()
                    if (normalized.length < 6) {
                        android.widget.Toast.makeText(context, "Vui lòng nhập số điện thoại hợp lệ.", android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        prefs.edit().putString("contact_name", contactName.trim()).putString("contact_phone", normalized).apply()
                        saved = true
                    }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                    Text("LƯU NGƯỜI LIÊN HỆ", color = Ink, fontWeight = FontWeight.Bold)
                }
                if (saved) Text("Đã lưu người liên hệ trên thiết bị này.", color = Lime, fontSize = 10.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("VỊ TRÍ HIỆN TẠI", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(locationStatus, color = Color.LightGray, fontSize = 11.sp)
                currentPoint?.let { point ->
                    OSMRouteMap(
                        points = listOf(point),
                        modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)),
                        mapLayer = "OSM"
                    )
                }
                OutlinedButton(onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (!fine && !coarse) locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    else {
                        currentPoint = acquireLastLocation()
                        locationStatus = currentPoint?.let { "Đã lấy tọa độ gần nhất: ${String.format(Locale.US, "%.5f", it.latitude)}, ${String.format(Locale.US, "%.5f", it.longitude)}" }
                            ?: "Chưa có vị trí gần nhất. Hãy bật GPS và thử lại ngoài trời."
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("CẬP NHẬT VỊ TRÍ GPS", color = Lime) }
                if (currentPoint != null) {
                    OutlinedButton(onClick = {
                        val p = currentPoint!!
                        val link = "https://maps.google.com/?q=${p.latitude},${p.longitude}"
                        val share = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Vị trí hiện tại của tôi: $link") }
                        context.startActivity(Intent.createChooser(share, "Chia sẻ vị trí VutaRide"))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Share, null, tint = Lime); Spacer(Modifier.width(8.dp)); Text("CHIA SẺ VỊ TRÍ HIỆN TẠI", color = Lime)
                    }
                }
            }
        }
        Surface(color = Color(0xFF352321), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportOrange)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = SportOrange)
                    Text("SOS KHẨN CẤP", color = SportOrange, fontWeight = FontWeight.ExtraBold)
                }
                Text("Đếm ngược 10 giây có thể hủy. Hết giờ, VutaRide chỉ mở ứng dụng SMS đã điền nội dung; bạn vẫn phải tự kiểm tra và nhấn Gửi.", color = Color.LightGray, fontSize = 10.sp)
                if (sosCountdown > 0) {
                    Text("SOS được mở sau $sosCountdown giây. Bạn vẫn có thể hủy.", color = SportOrange, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { sosCountdown = 0 }, modifier = Modifier.fillMaxWidth()) {
                        Text("HỦY ĐẾM NGƯỢC", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(onClick = {
                        val phone = prefs.getString("contact_phone", "")?.trim().orEmpty()
                        if (phone.isBlank()) {
                            android.widget.Toast.makeText(context, "Hãy lưu người liên hệ khẩn cấp trước.", android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            // Do not send silently: after the countdown Android opens the SMS composer.
                            sosCountdown = 10
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SportOrange)) {
                        Text("BẮT ĐẦU SOS · ĐẾM NGƯỢC 10 GIÂY", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
                OutlinedButton(onClick = {
                    val phone = prefs.getString("contact_phone", "")?.trim().orEmpty()
                    if (phone.isBlank()) android.widget.Toast.makeText(context, "Chưa có số liên hệ khẩn cấp.", android.widget.Toast.LENGTH_LONG).show()
                    else try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))) } catch (_: Exception) { }
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Phone, null, tint = Color.White); Spacer(Modifier.width(8.dp)); Text("MỞ BÀN PHÍM GỌI", color = Color.White)
                }
            }
        }
        Text("Lưu ý: đây không phải theo dõi trực tiếp liên tục. Đếm ngược không tự gửi SMS hoặc tự gọi cứu hộ. Hãy liên hệ dịch vụ khẩn cấp tại địa phương khi cần.", color = Color.Gray, fontSize = 9.sp)
    }
}

@Composable
private fun BluetoothDevicesScreen() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager }
    val adapter = remember { manager.adapter }
    var scanning by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(listOf<BluetoothDevice>()) }
    var sensorStatus by remember { mutableStateOf("Chưa kết nối cảm biến") }
    var sensorSpeed by remember { mutableStateOf<Float?>(null) }
    var cadence by remember { mutableStateOf<Int?>(null) }
    var heartRate by remember { mutableStateOf<Int?>(null) }
    val sensor = remember {
        SensorGattManager(
            onStatus = { sensorStatus = it },
            onMetrics = { speed, rpm, bpm ->
                sensorSpeed = speed; cadence = rpm; heartRate = bpm
                context.getSharedPreferences("sensor_live", Context.MODE_PRIVATE).edit()
                    .putFloat("speed", speed ?: -1f).putInt("cadence", rpm ?: -1).putInt("heart_rate", bpm ?: -1).apply()
            }
        ).also { manager -> manager.setWheelCircumference(context.getSharedPreferences("bike_garage", Context.MODE_PRIVATE).getFloat("circumference", 2.105f).toDouble()) }
    }
    val permissions = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    val request = androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.all { it }) scanning = true
    }
    val callback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val found = result.device
                devices = (devices.filterNot { it.address == found.address } + found)
            }
            override fun onScanFailed(errorCode: Int) { sensorStatus = "Quét BLE thất bại ($errorCode)"; scanning = false }
        }
    }
    DisposableEffect(adapter, callback, sensor) {
        onDispose {
            try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: SecurityException) { /* Permission may be revoked while the screen is closing. */ }
            sensor.close()
        }
    }
    LaunchedEffect(scanning) {
        if (scanning) {
            try { adapter?.bluetoothLeScanner?.startScan(callback) } catch (_: SecurityException) { scanning = false }
            delay(15000)
            try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: SecurityException) { /* Permission may be revoked while the screen is closing. */ }
            scanning = false
        } else { try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: SecurityException) { /* Permission may be revoked while the screen is closing. */ } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("CẢM BIẾN BLUETOOTH LE", color = Color.White, fontWeight = FontWeight.Bold)
        Text("Kết nối cảm biến tốc độ/cadence chuẩn Bluetooth CSC và cảm biến nhịp tim BLE. Chọn thiết bị sau khi quét.", color = Color.LightGray, fontSize = 12.sp)
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(sensorStatus, color = Lime, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard("TỐC ĐỘ CẢM BIẾN", sensorSpeed?.let { String.format(Locale.US, "%.1f", it) } ?: "—", "km/h", Modifier.weight(1f))
                    MetricCard("CADENCE", cadence?.toString() ?: "—", "rpm", Modifier.weight(1f))
                    MetricCard("NHỊP TIM", heartRate?.toString() ?: "—", "bpm", Modifier.weight(1f))
                }
                OutlinedButton(onClick = { sensor.close(); sensorStatus = "Đã ngắt kết nối cảm biến" }, modifier = Modifier.fillMaxWidth()) { Text("NGẮT KẾT NỐI") }
            }
        }
        Button(onClick = {
            if (permissions.any { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }) request.launch(permissions)
            else { devices = emptyList(); scanning = true; sensorStatus = "Đang quét thiết bị…" }
        }, enabled = !scanning, colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
            Text(if (scanning) "ĐANG QUÉT…" else "QUÉT THIẾT BỊ", color = Ink)
        }
        if (devices.isEmpty()) Text(if (scanning) "Đang tìm thiết bị BLE…" else "Chưa tìm thấy thiết bị. Hãy quét để tìm cảm biến.", color = Color.LightGray, fontSize = 12.sp)
        devices.forEach { device ->
            val name = try { device.name?.takeIf { it.isNotBlank() } ?: "Cảm biến BLE" } catch (_: SecurityException) { "Cảm biến BLE" }
            Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable {
                try { sensor.connect(device) } catch (_: SecurityException) { sensorStatus = "Thiếu quyền Bluetooth Connect" }
            }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(device.address, color = Color.LightGray, fontSize = 10.sp)
                    }
                    Text("KẾT NỐI", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("Hỗ trợ dữ liệu tiêu chuẩn Bluetooth SIG: CSC Measurement (0x2A5B) và Heart Rate Measurement (0x2A37). Tốc độ bánh xe mặc định dùng chu vi 2,105 m; cadence và tốc độ chỉ xuất hiện khi cảm biến gửi dữ liệu hợp lệ.", color = Color.LightGray, fontSize = 10.sp)
    }
}

@Composable
private fun AnalyticsScreen() {
    val context = LocalContext.current
    val rides = remember { RideDatabase(context).listRides().filter { rideCategory(it.name) == "Xe đạp" } }
    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val weekStart = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    val monthStart = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    val yearStart = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.DAY_OF_YEAR, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    val prevMonthStart = java.util.Calendar.getInstance().apply { timeInMillis = monthStart; add(java.util.Calendar.MONTH, -1) }.timeInMillis
    val week = rides.filter { it.startedAt >= weekStart }
    val month = rides.filter { it.startedAt >= monthStart }
    val year = rides.filter { it.startedAt >= yearStart }
    val prevMonth = rides.filter { it.startedAt in prevMonthStart until monthStart }
    val km = { list: List<RideDatabase.Ride> -> list.sumOf { it.distanceM } / 1000.0 }
    val best = rides.maxByOrNull { it.distanceM }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("PHÂN TÍCH TẬP LUYỆN XE ĐẠP", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 0.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("TUẦN NÀY", String.format(Locale.US, "%.1f", km(week)), "km", Modifier.weight(1f))
            MetricCard("THÁNG NÀY", String.format(Locale.US, "%.1f", km(month)), "km", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("KHỐI LƯỢNG TẬP 7 NGÀY", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                WeeklyDistanceGraph(rides, Modifier.fillMaxWidth().height(118.dp))
                Text("Quãng đường theo ngày · dựa trên các chuyến đã lưu", color = Color.LightGray, fontSize = 10.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("NĂM NAY", String.format(Locale.US, "%.1f", km(year)), "km", Modifier.weight(1f))
            MetricCard("TỔNG TẤT CẢ", String.format(Locale.US, "%.1f", km(rides)), "km", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("SỐ CHUYẾN", rides.size.toString(), "", Modifier.weight(1f))
            MetricCard("TỔNG THỜI GIAN", String.format(Locale.US, "%.1f", rides.sumOf { it.movingSeconds } / 3600.0), "giờ", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard("TỔNG LEO CAO", String.format(Locale.US, "%.0f", rides.sumOf { it.elevationGainM }), "m", Modifier.weight(1f))
            MetricCard("LEO CAO THÁNG", String.format(Locale.US, "%.0f", month.sumOf { it.elevationGainM }), "m", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TỐC ĐỘ TỐI ĐA THEO CHUYẾN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                SpeedGraph(rides.take(20).reversed().map { it.maxSpeedKmh.toFloat() }, Modifier.fillMaxWidth().height(150.dp))
                Text("20 chuyến gần nhất", color = Color.LightGray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("KỶ LỤC CÁ NHÂN", color = Lime, fontWeight = FontWeight.Bold)
                HistoryValue("Chuyến dài nhất", best?.let { String.format(Locale.US, "%.2f km", it.distanceM / 1000) } ?: "—")
                HistoryValue("Tốc độ TB cao nhất", String.format(Locale.US, "%.1f km/h", rides.maxOfOrNull { it.avgSpeedKmh } ?: 0.0))
                HistoryValue("Tốc độ tối đa", String.format(Locale.US, "%.1f km/h", rides.maxOfOrNull { it.maxSpeedKmh } ?: 0.0))
                HistoryValue("Leo cao nhiều nhất", String.format(Locale.US, "%.0f m", rides.maxOfOrNull { it.elevationGainM } ?: 0.0))
                HistoryValue("Ride lâu nhất", formatDuration(rides.maxOfOrNull { it.movingSeconds } ?: 0L))
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SO SÁNH THÁNG", color = Lime, fontWeight = FontWeight.Bold)
                HistoryValue("Tháng trước", String.format(Locale.US, "%.1f km", km(prevMonth)))
                HistoryValue("Tháng này", String.format(Locale.US, "%.1f km", km(month)))
                val diff = km(month) - km(prevMonth)
                HistoryValue("Chênh lệch", (if (diff >= 0) "+" else "") + String.format(Locale.US, "%.1f km", diff))
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TỔNG KẾT TẬP LUYỆN XE ĐẠP", color = Lime, fontWeight = FontWeight.Bold)
                HistoryValue("Số buổi đạp xe", "${rides.size} buổi")
                HistoryValue("Tổng quãng đường", String.format(Locale.US, "%.1f km", km(rides)))
                HistoryValue("Tổng thời gian di chuyển", formatDuration(rides.sumOf { it.movingSeconds }))
                if (rides.isEmpty()) Text("Hoàn thành buổi đạp xe đầu tiên để xem phân tích.", color = Color.LightGray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CHỈ SỐ THỂ LỰC ƯỚC TÍNH", color = Lime, fontWeight = FontWeight.Bold)
                HistoryValue("Calo ghi nhận", String.format(Locale.US, "%,d kcal", rides.sumOf { it.calories }))
                HistoryValue("Calo trung bình/buổi", String.format(Locale.US, "%.0f kcal", rides.map { it.calories }.average().takeIf { it.isFinite() } ?: 0.0))
                HistoryValue("Thời lượng trung bình", formatDuration(if (rides.isEmpty()) 0 else rides.sumOf { it.movingSeconds } / rides.size))
                HistoryValue("Tần suất 30 ngày", "${rides.count { it.startedAt >= now - 30L * 24 * 60 * 60 * 1000 }} buổi")
                Text("Calo là ước tính từ dữ liệu chuyến tập, không phải phép đo y tế. Nhịp tim và vùng nhịp tim chưa được lưu thành chuỗi lịch sử.", color = Color.LightGray, fontSize = 10.sp)
            }
        }
        Text("Nhịp tim/cadence chỉ hiển thị khi cảm biến BLE kết nối; chưa có dữ liệu nhịp tim lịch sử để tính vùng tập luyện dài hạn.", color = Color.LightGray, fontSize = 10.sp)
    }
}

@Composable
private fun WeeklyDistanceGraph(rides: List<RideDatabase.Ride>, modifier: Modifier = Modifier) {
    val days = remember(rides) {
        val today = java.util.Calendar.getInstance()
        val start = (today.clone() as java.util.Calendar).apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            add(java.util.Calendar.DAY_OF_YEAR, -6)
        }
        (0..6).map { offset ->
            val day = (start.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, offset) }
            val from = day.timeInMillis
            val until = (day.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            rides.filter { it.startedAt in from until until }.sumOf { it.distanceM } / 1000.0
        }
    }
    Canvas(modifier) {
        val maxValue = (days.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
        val gap = 8.dp.toPx()
        val barWidth = ((size.width - gap * 6) / 7f).coerceAtLeast(2f)
        days.forEachIndexed { index, value ->
            val height = (value / maxValue * size.height * 0.82).toFloat()
            val left = index * (barWidth + gap)
            drawRoundRect(
                color = if (index == 6) Lime else SportOrange.copy(alpha = 0.72f),
                topLeft = androidx.compose.ui.geometry.Offset(left, size.height - height),
                size = androidx.compose.ui.geometry.Size(barWidth, height.coerceAtLeast(3.dp.toPx())),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }
    }
}

@Composable
private fun SpeedGraph(values: List<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val max = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = if (values.size == 1) size.width / 2 else i * size.width / (values.size - 1)
            val y = size.height - (v / max) * (size.height * 0.88f) - size.height * 0.05f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Lime, style = Stroke(width = 4.dp.toPx()))
    }
}

@Composable
private fun VehicleDashboardScreen(
    live: LiveRide,
    focusMode: Boolean,
    onToggleFocus: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenMusic: () -> Unit
) {
    val context = LocalContext.current
    val vehiclePrefs = remember { context.getSharedPreferences("ride_vehicle_settings", Context.MODE_PRIVATE) }
    var vehicle by remember { mutableStateOf(vehiclePrefs.getString("vehicle_mode", "Xe đạp") ?: "Xe đạp") }
    val vehicles = listOf("Xe đạp", "Xe máy", "Ô tô con", "Xe lớn")
    val fuelPrefs = remember { context.getSharedPreferences("vutaride_fuel_v1", Context.MODE_PRIVATE) }
    val fuelJson = remember(vehicle) { fuelPrefs.getString("profile_${if (vehicle == "Xe lớn") "Xe tải" else vehicle}", null) }
    val fuelInfo = remember(fuelJson) {
        try {
            val obj = org.json.JSONObject(fuelJson ?: "{}")
            val rows = obj.optJSONArray("entries") ?: org.json.JSONArray()
            var liters = 0.0; var cost = 0.0
            for (i in 0 until rows.length()) { val e = rows.optJSONObject(i) ?: continue; liters += e.optDouble("liters"); cost += e.optDouble("totalCost") }
            Triple(liters, cost, rows.length())
        } catch (_: Exception) { Triple(0.0, 0.0, 0) }
    }
    if (focusMode) {
        ConnectedCockpitFocusScreen(live, vehicle, onToggleFocus, onOpenMap, onOpenMusic)
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("VUTARIDE · VEHICLE DASHBOARD", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text("Bảng điều khiển độc lập theo phương tiện", color = Color.LightGray, fontSize = 11.sp)
            }
            OutlinedButton(onClick = onToggleFocus, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Tập trung", fontSize = 10.sp)
            }
        }
        SmartCockpitPanel(live = live, vehicle = vehicle)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            vehicles.forEach { item ->
                FilterChip(selected = vehicle == item, onClick = { vehicle = item; vehiclePrefs.edit().putString("vehicle_mode", item).apply() }, label = { Text(item, fontSize = 11.sp) })
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(vehicle.uppercase(Locale.ROOT), color = Lime, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Text(if (live.recording) if (live.paused) "ĐANG TẠM DỪNG" else "ĐANG GHI HÀNH TRÌNH" else "SẴN SÀNG", color = if (live.recording) Lime else Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("TỐC ĐỘ", String.format(Locale.US, "%.1f", live.speed), "km/h", Modifier.weight(1f))
                    DashboardMetric("QUÃNG ĐƯỜNG", String.format(Locale.US, "%.2f", live.distance), "km", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("THỜI GIAN", formatDuration(live.elapsed), "", Modifier.weight(1f))
                    DashboardMetric("TỐC ĐỘ TB", String.format(Locale.US, "%.1f", live.avgSpeed), "km/h", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("TỐC ĐỘ TỐI ĐA", String.format(Locale.US, "%.1f", live.maxSpeed), "km/h", Modifier.weight(1f))
                    DashboardMetric("TRẠNG THÁI", if (live.autoPaused) "Auto Pause" else if (live.paused) "Tạm dừng" else "Hoạt động", "", Modifier.weight(1f))
                }
            }
        }
        if (vehicle != "Xe đạp") {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("NHIÊN LIỆU & CHI PHÍ", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(if (fuelInfo.third > 0) "${fuelInfo.third} lần ghi · ${String.format(Locale.US, "%.1f", fuelInfo.first)} lít đã nhập" else "Chưa có dữ liệu đổ nhiên liệu", color = Color.White, fontSize = 12.sp)
                    Text(if (fuelInfo.third > 0) "Tổng chi phí đã ghi: ${String.format(Locale.US, "%,.0f", fuelInfo.second)} đ" else "Mức nhiên liệu và tầm hoạt động chưa thể ước tính khi thiếu dữ liệu đổ đầy/ODO.", color = Color.LightGray, fontSize = 10.sp)
                }
            }
        } else {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("CHẾ ĐỘ TẬP LUYỆN XE ĐẠP", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("Phân tích tập luyện, cadence và nhịp tim vẫn nằm trong tab Phân tích/Thiết bị.", color = Color.LightGray, fontSize = 11.sp)
                }
            }
        }
        Text("Lưu ý: dashboard hiển thị dữ liệu GPS của phiên đang chạy. Khi chưa ghi hành trình, tốc độ và quãng đường sẽ ở trạng thái chờ; số liệu nhiên liệu là dữ liệu nhập thủ công.", color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
private fun ConnectedCockpitFocusScreen(
    live: LiveRide,
    vehicle: String,
    onExit: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenMusic: () -> Unit
) {
    val gpsLabel = when {
        !live.recording -> "GPS CHƯA GHI HÀNH TRÌNH"
        live.accuracyMeters <= 0f -> "ĐANG CHỜ TÍN HIỆU GPS"
        live.accuracyMeters > 35f -> "GPS YẾU · ${live.accuracyMeters.toInt()} m"
        else -> "GPS ỔN ĐỊNH · ±${live.accuracyMeters.toInt()} m"
    }
    val gpsTint = when {
        !live.recording || live.accuracyMeters <= 0f -> Color(0xFFB8C6CE)
        live.accuracyMeters > 35f -> Color(0xFFFFB15C)
        else -> Color(0xFF91D69B)
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("VUTARIDE CONNECTED", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text(vehicle.uppercase(Locale.ROOT), color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onExit) { Text("THOÁT CHẾ ĐỘ", color = Color.White, fontSize = 10.sp) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(String.format(Locale.US, "%.1f", live.speed), color = Color.White, fontSize = 88.sp, lineHeight = 92.sp, fontWeight = FontWeight.Black)
            Text("KM/H", color = Lime, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Surface(color = gpsTint.copy(alpha = 0.14f), shape = RoundedCornerShape(30.dp)) {
                Text(gpsLabel, color = gpsTint, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DashboardMetric("QUÃNG ĐƯỜNG", String.format(Locale.US, "%.2f", live.distance), "km", Modifier.weight(1f))
            DashboardMetric("THỜI GIAN", formatDuration(live.elapsed), "", Modifier.weight(1f))
            DashboardMetric("TỐC ĐỘ TB", String.format(Locale.US, "%.1f", live.avgSpeed), "km/h", Modifier.weight(1f))
        }
        Surface(color = Color(0xFF182833), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(if (live.recording) if (live.paused) "ĐANG TẠM DỪNG" else "ĐANG GHI HÀNH TRÌNH" else "CHƯA BẮT ĐẦU", color = if (live.recording) Lime else Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Tốc độ tối đa ${String.format(Locale.US, "%.1f", live.maxSpeed)} km/h", color = Color(0xFFB8C6CE), fontSize = 10.sp)
                }
                Text("${live.elevation.toInt()} m ↑", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onOpenMap, modifier = Modifier.weight(1f).height(58.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.Map, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("BẢN ĐỒ", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onOpenMusic, modifier = Modifier.weight(1f).height(58.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.MusicNote, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("NHẠC", fontWeight = FontWeight.Bold)
            }
        }
        Text("Ưu tiên quan sát đường thực tế. Không thao tác khi phương tiện đang di chuyển.", color = Color(0xFF9EADB5), fontSize = 9.sp)
    }
}

@Composable
private fun SmartCockpitPanel(live: LiveRide, vehicle: String) {
    val maxScale = when (vehicle) {
        "Xe đạp" -> 60f
        "Xe lớn" -> 140f
        "Ô tô con" -> 220f
        else -> 180f
    }
    val heading = live.points.takeLast(2).let {
        if (it.size == 2) headingDegrees(it[0], it[1]) else null
    }
    val gpsLabel = when {
        !live.recording -> "GPS CHƯA BẬT"
        live.accuracyMeters <= 0f -> "ĐANG CHỜ ĐỘ CHÍNH XÁC"
        live.accuracyMeters > 35f -> "GPS YẾU"
        else -> "GPS ỔN ĐỊNH"
    }
    val gpsColor = when {
        !live.recording || live.accuracyMeters <= 0f -> Color(0xFFB8C6CE)
        live.accuracyMeters > 35f -> Color(0xFFFFA45B)
        else -> Color(0xFF91D69B)
    }
    Surface(
        color = Color(0xFF101B24),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF52616B))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SMART COCKPIT", color = Lime, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 1.2.sp)
                Surface(color = gpsColor.copy(alpha = 0.14f), shape = RoundedCornerShape(30.dp)) {
                    Text(gpsLabel, color = gpsColor, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(Modifier.size(218.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 13.dp.toPx()
                        drawArc(Color(0xFF34414D), -210f, 240f, false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        val ratio = (live.speed / maxScale).coerceIn(0f, 1f)
                        drawArc(Lime, -210f, 240f * ratio, false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        val angle = Math.toRadians((-210f + 240f * ratio).toDouble())
                        val radius = size.minDimension * 0.36f
                        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                        val end = androidx.compose.ui.geometry.Offset(
                            center.x + kotlin.math.cos(angle).toFloat() * radius,
                            center.y + kotlin.math.sin(angle).toFloat() * radius
                        )
                        drawLine(Lime, center, end, strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(Lime, radius = 5.dp.toPx(), center = center)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(String.format(Locale.US, "%.1f", live.speed), color = Color.White, fontSize = 43.sp, fontWeight = FontWeight.Black)
                        Text("KM/H", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("GIỚI HẠN THANG ${maxScale.toInt()}", color = Color(0xFF8FA0AA), fontSize = 8.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardMetric("HƯỚNG DI CHUYỂN", heading?.let { "${headingLabel(it)} · ${it.toInt()}°" } ?: "CHƯA CÓ", "", Modifier.weight(1f))
                DashboardMetric("SAI SỐ GPS", if (live.accuracyMeters > 0f) String.format(Locale.US, "%.0f", live.accuracyMeters) else "—", if (live.accuracyMeters > 0f) "m" else "", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardMetric("ĐỘ CAO TĂNG", String.format(Locale.US, "%.0f", live.elevation), "m", Modifier.weight(1f))
                DashboardMetric("THỜI GIAN", formatDuration(live.elapsed), "", Modifier.weight(1f))
            }
            Text(
                if (live.recording && live.accuracyMeters > 35f)
                    "Tín hiệu định vị chưa ổn định. Hãy quan sát đường thực tế và không phụ thuộc hoàn toàn vào tốc độ GPS."
                else "Thông tin buồng lái được cập nhật từ dữ liệu chuyến đi hiện tại.",
                color = Color(0xFF9EADB5), fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun DashboardMetric(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Color(0xFF1A2B36), shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(horizontal = 11.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color(0xFF9EADB5), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = Color.White, fontSize = if (value.length > 8) 14.sp else 20.sp, fontWeight = FontWeight.Black, maxLines = 1)
                if (unit.isNotBlank()) Text(" $unit", color = Lime, fontSize = 9.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

@Composable
private fun BikeGarageScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("bike_garage", Context.MODE_PRIVATE)
    var bikeName by remember { mutableStateOf(prefs.getString("name", "Road Bike") ?: "Road Bike") }
    var bikeType by remember { mutableStateOf(prefs.getString("type", "Road") ?: "Road") }
    var circumference by remember { mutableFloatStateOf(prefs.getFloat("circumference", 2.105f)) }
    var odometer by remember { mutableFloatStateOf(prefs.getFloat("odometer_km", 0f)) }
    var serviceAt by remember { mutableFloatStateOf(prefs.getFloat("service_interval_km", 1000f)) }
    var lastService by remember { mutableFloatStateOf(prefs.getFloat("last_service_km", 0f)) }
    var saved by remember { mutableStateOf(false) }
    val distanceSinceService = (odometer - lastService).coerceAtLeast(0f)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("BIKE GARAGE", color = Lime, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(bikeName, { bikeName = it }, label = { Text("Tên xe") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Road", "Gravel", "MTB", "City", "E-bike").forEach { t -> FilterChip(selected = bikeType == t, onClick = { bikeType = t }, label = { Text(t) }) } }
                Text("Chu vi bánh: ${String.format(Locale.US, "%.3f", circumference)} m", color = Lime, fontSize = 12.sp)
                Slider(circumference, { circumference = it }, valueRange = 1.0f..3.0f, onValueChangeFinished = { prefs.edit().putFloat("circumference", circumference).apply() })
                Text("ODO tổng: ${odometer.toInt()} km", color = Lime, fontSize = 12.sp)
                Slider(odometer, { odometer = it }, valueRange = 0f..50000f, steps = 499, onValueChangeFinished = { prefs.edit().putFloat("odometer_km", odometer).apply() })
                Text("Nhắc bảo dưỡng sau mỗi ${serviceAt.toInt()} km", color = Color.White, fontSize = 12.sp)
                Slider(serviceAt, { serviceAt = it }, valueRange = 100f..5000f, steps = 48, onValueChangeFinished = { prefs.edit().putFloat("service_interval_km", serviceAt).apply() })
                Text("Đã đi sau bảo dưỡng: ${distanceSinceService.toInt()} / ${serviceAt.toInt()} km", color = if (distanceSinceService >= serviceAt) Color(0xFFFFB74D) else Color.LightGray, fontSize = 12.sp)
                if (distanceSinceService >= serviceAt) Text("ĐẾN HẠN BẢO DƯỠNG · hãy kiểm tra xích, phanh, lốp và truyền động", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Button(onClick = { lastService = odometer; prefs.edit().putFloat("last_service_km", lastService).apply(); saved = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) { Text("ĐÁNH DẤU ĐÃ BẢO DƯỠNG", color = Ink) }
                Button(onClick = { prefs.edit().putString("name", bikeName).putString("type", bikeType).putFloat("circumference", circumference).putFloat("odometer_km", odometer).putFloat("service_interval_km", serviceAt).apply(); saved = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF35505F)) ) { Text("LƯU CẤU HÌNH XE", color = Color.White) }
                if (saved) Text("Đã lưu trên thiết bị", color = Lime, fontSize = 11.sp)
            }
        }
        Text("Bản này quản lý một hồ sơ xe đang sử dụng. Chu vi bánh được lưu riêng để dùng làm cấu hình cảm biến; chưa tự cộng ODO từ GPS ride.", color = Color.LightGray, fontSize = 10.sp)
    }
}

@Composable
private fun InfoScreen(title: String, body: String) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(body, color = Color.LightGray, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HistoryValue(label: String, value: String) {
    Column { Text(label, color = Color.LightGray, fontSize = 9.sp); Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun MetricCard(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(15.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SportLine),
        modifier = modifier
    ) {
        Column(Modifier.padding(13.dp)) {
            Text(label, color = Color.LightGray, fontSize = 9.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                if (unit.isNotEmpty()) Text(" $unit", color = Lime, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

private fun formatDuration(seconds: Long): String = String.format(Locale.US, "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)

@Composable
fun RideSettingsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ride_settings", Context.MODE_PRIVATE) }
    var autoPause by remember { mutableStateOf(prefs.getBoolean("auto_pause", true)) }
    var pauseDelay by remember { mutableFloatStateOf(prefs.getInt("auto_pause_delay", 8).toFloat()) }
    var gpsAccuracy by remember { mutableFloatStateOf(prefs.getFloat("max_gps_accuracy", 35f)) }
    var stopSpeed by remember { mutableFloatStateOf(prefs.getFloat("auto_pause_speed", 1.0f)) }
    var resumeSpeed by remember { mutableFloatStateOf(prefs.getFloat("auto_resume_speed", 1.1f)) }
    var deviationThreshold by remember { mutableFloatStateOf(prefs.getInt("route_deviation_m", 80).toFloat()) }
    var voiceGuidance by remember { mutableStateOf(prefs.getBoolean("navigation_voice", true)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("CÀI ĐẶT SMART RIDE", color = Lime, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto Pause / Resume", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Áp dụng cho xe đạp, xe máy, ô tô và xe tải: tự tạm dừng khi đứng yên, tự ghi tiếp khi di chuyển.", color = Color.LightGray, fontSize = 12.sp)
                    }
                    Switch(checked = autoPause, onCheckedChange = {
                        autoPause = it; prefs.edit().putBoolean("auto_pause", it).apply()
                    })
                }
                Text("Thời gian xác nhận dừng: ${pauseDelay.toInt()} giây", color = Lime, fontSize = 12.sp)
                Slider(value = pauseDelay, onValueChange = { pauseDelay = it }, valueRange = 3f..30f,
                    steps = 26, enabled = autoPause, onValueChangeFinished = {
                        prefs.edit().putInt("auto_pause_delay", pauseDelay.toInt()).apply()
                    })
                Text("Ngưỡng đứng yên: ${String.format(Locale.US, "%.1f", stopSpeed)} m/s", color = Lime, fontSize = 11.sp)
                Slider(stopSpeed, { stopSpeed = it }, valueRange = 0.3f..2.0f, steps = 16, enabled = autoPause, onValueChangeFinished = { prefs.edit().putFloat("auto_pause_speed", stopSpeed).apply() })
                Text("Ngưỡng tiếp tục: ${String.format(Locale.US, "%.1f", resumeSpeed)} m/s", color = Lime, fontSize = 11.sp)
                Slider(resumeSpeed, { resumeSpeed = it }, valueRange = 0.5f..3.0f, steps = 24, enabled = autoPause, onValueChangeFinished = { prefs.edit().putFloat("auto_resume_speed", resumeSpeed).apply() })
                Text("Tốc độ thấp được xem là đứng yên; cần đạt ngưỡng di chuyển trong 2 mẫu GPS để tự tiếp tục.", color = Color.Gray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LỌC ĐỘ CHÍNH XÁC GPS", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Chỉ nhận vị trí có sai số tối đa khoảng ${gpsAccuracy.toInt()} m", color = Lime, fontSize = 12.sp)
                Slider(value = gpsAccuracy, onValueChange = { gpsAccuracy = it }, valueRange = 10f..100f,
                    steps = 17, onValueChangeFinished = { prefs.edit().putFloat("max_gps_accuracy", gpsAccuracy).apply() })
                Text("Giá trị thấp giúp lọc điểm GPS kém nhưng có thể bỏ qua dữ liệu ở khu vực nhiều nhà cao tầng hoặc tín hiệu yếu.", color = Color.Gray, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var maxHr by remember { mutableFloatStateOf(prefs.getInt("max_hr", 190).toFloat()) }
                Text("HEART RATE ZONES", color = Color.White, fontWeight = FontWeight.Bold)
                Text("HRmax cá nhân: ${maxHr.toInt()} bpm", color = Lime, fontSize = 12.sp)
                Slider(value = maxHr, onValueChange = { maxHr = it }, valueRange = 120f..230f, steps = 109, onValueChangeFinished = { prefs.edit().putInt("max_hr", maxHr.toInt()).apply() })
                Text("Zone 1 <60% · Zone 2 60–70% · Zone 3 70–80% · Zone 4 80–90% · Zone 5 ≥90% HRmax. Đây là vùng tham khảo, nên điều chỉnh theo test/khuyến nghị cá nhân.", color = Color.LightGray, fontSize = 10.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TÙY CHỈNH DASHBOARD", color = Color.White, fontWeight = FontWeight.Bold)
                listOf("show_cadence" to "Hiện Cadence", "show_hr" to "Hiện Heart Rate / HR Zone", "show_weather" to "Hiện thời tiết", "show_clock" to "Hiện đồng hồ", "show_heading" to "Hiện hướng di chuyển").forEach { (key, label) ->
                    var checked by remember { mutableStateOf(prefs.getBoolean(key, true)) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, color = Color.LightGray, fontSize = 12.sp)
                        Switch(checked, onCheckedChange = { checked = it; prefs.edit().putBoolean(key, it).apply() })
                    }
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DẪN ĐƯỜNG & CẢNH BÁO", color = Color.White, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Thông báo lệch tuyến bằng giọng nói", color = Color.LightGray, fontSize = 12.sp)
                    Switch(voiceGuidance, onCheckedChange = { voiceGuidance = it; prefs.edit().putBoolean("navigation_voice", it).apply() })
                }
                Text("Ngưỡng cảnh báo lệch tuyến: ${deviationThreshold.toInt()} m", color = Lime, fontSize = 12.sp)
                Slider(deviationThreshold, { deviationThreshold = it }, valueRange = 40f..200f, steps = 15, onValueChangeFinished = { prefs.edit().putInt("route_deviation_m", deviationThreshold.toInt()).apply() })
                Text("Đã hỗ trợ nhắc rẽ trái/phải theo hình học tuyến GPX/đường đã tính khi đang ghi hành trình; đây là hướng dẫn tham khảo, không thay thế biển báo.", color = Color.Gray, fontSize = 10.sp)
                var safetyAlert by remember { mutableStateOf(prefs.getBoolean("safety_speed_alert", true)) }
                var safetySpeed by remember { mutableFloatStateOf(prefs.getInt("safety_speed_alert_kmh", 45).toFloat()) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Cảnh báo tốc độ cao", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Nhắc bằng giọng nói khi tốc độ vượt ngưỡng cài đặt.", color = Color.LightGray, fontSize = 10.sp)
                    }
                    Switch(safetyAlert, onCheckedChange = { safetyAlert = it; prefs.edit().putBoolean("safety_speed_alert", it).apply() })
                }
                Text("Ngưỡng nhắc: ${safetySpeed.toInt()} km/h", color = Lime, fontSize = 11.sp)
                Slider(safetySpeed, { safetySpeed = it }, valueRange = 10f..100f, steps = 17, enabled = safetyAlert, onValueChangeFinished = { prefs.edit().putInt("safety_speed_alert_kmh", safetySpeed.toInt()).apply() })
                Text("Cảnh báo GPS yếu được hiển thị khi sai số vượt 50 m. Tốc độ cảnh báo là ngưỡng do người dùng đặt, không phải giới hạn tốc độ đường bộ.", color = Color.Gray, fontSize = 10.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BẢO VỆ DỮ LIỆU CHUYẾN ĐI", color = Color.White, fontWeight = FontWeight.Bold)
                Text("VutaRide lưu từng GPS point vào cơ sở dữ liệu trên máy. Khi tiến trình bị hệ thống đóng, app sẽ cố khôi phục chuyến chưa hoàn tất và cho phép tiếp tục hoặc kết thúc.", color = Color.LightGray, fontSize = 12.sp)
                Text("GPX được xuất khi bạn kết thúc chuyến đi. Không cần tài khoản hoặc đồng bộ cloud.", color = Lime, fontSize = 11.sp)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("LƯU Ý GPS", color = Color.White, fontWeight = FontWeight.Bold)
                Text("GPS cần quyền vị trí và quyền chạy foreground service. Kết quả vẫn phụ thuộc tín hiệu vệ tinh, thiết bị và chế độ tiết kiệm pin.", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}
