package com.vutaride.app

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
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
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import android.speech.tts.TextToSpeech
import android.location.Location
import android.location.LocationManager
import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.content.ContentUris
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import androidx.core.content.FileProvider

private val Ink = Color(0xFF101820)
private val Panel = Color(0xFF1B2933)
private val Lime = Color(0xFFC6FF4D)
private val SportOrange = Color(0xFFFF7138)
private val SportLine = Color(0xFF30414B)

private data class LiveRide(
    val speed: Float = 0f, val distance: Double = 0.0, val maxSpeed: Float = 0f,
    val elevation: Double = 0.0, val elapsed: Long = 0L, val recording: Boolean = false,
    val paused: Boolean = false, val avgSpeed: Double = 0.0, val autoPaused: Boolean = false, val points: List<GeoPoint> = emptyList(),
    val cadence: Int? = null, val heartRate: Int? = null, val sensorSpeed: Float? = null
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
        setContent { VutaRideHome(onStart = { activityName -> startRide(activityName) }, onStop = { stopRide() }, onPauseRide = { pauseRide() }, onResumeRide = { resumeRide() }) }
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
    private fun stopRide() {
        try {
            startService(Intent(this, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_STOP))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Không thể kết thúc chuyến đi. Vui lòng thử lại.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun VutaRideHome(onStart: (String) -> Unit, onStop: () -> Unit, onPauseRide: () -> Unit, onResumeRide: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var live by remember { mutableStateOf(LiveRide()) }
    val context = LocalContext.current
    var cloudSessionId by remember { mutableStateOf(context.getSharedPreferences("vutaride_cloud", Context.MODE_PRIVATE).getString("session_id", "") ?: "") }
    var cloudSendStatus by remember { mutableStateOf("Chưa bật chia sẻ trực tiếp") }
    var cloudAccessToken by remember { mutableStateOf("") }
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
                    context.getSharedPreferences("sensor_live", Context.MODE_PRIVATE).getFloat("speed", -1f).takeIf { it >= 0f }
                )
            }
        }
        val filter = IntentFilter(RideTrackingService.ACTION_LIVE_UPDATE)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        try { context.startService(Intent(context, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_QUERY_STATE)) } catch (_: Exception) { }
        onDispose { context.unregisterReceiver(receiver) }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Lime, secondary = Color(0xFF63D6C6), tertiary = Color(0xFFFFC857),
        background = Ink, surface = Panel, onPrimary = Ink, onSurface = Color.White)) {
        Scaffold(containerColor = Ink, bottomBar = {
            NavigationBar(containerColor = Panel) {
                val labels = listOf("Thể thao", "Bản đồ", "Phân tích", "Lịch sử", "Xe đạp", "Nhạc", "YouTube", "Thiết bị", "Tài khoản", "An toàn", "Đồng bộ")
                val icons = listOf(Icons.Default.DirectionsBike, Icons.Default.Navigation, Icons.Default.Bolt, Icons.Default.History, Icons.Default.Map, Icons.Default.MusicNote, Icons.Default.PlayArrow, Icons.Default.Person, Icons.Default.Bolt, Icons.Default.Shield, Icons.Default.Share)
                // Keep every destination reachable on narrow phones without compressing labels/icons.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    labels.forEachIndexed { i, label ->
                        NavigationBarItem(
                            modifier = Modifier.widthIn(min = 76.dp),
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icons[i], null) },
                            label = { Text(label, fontSize = 10.sp, maxLines = 1, softWrap = false, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lime,
                                selectedTextColor = Lime,
                                indicatorColor = Color(0xFF35472A),
                                unselectedIconColor = Color(0xFF9EADB5),
                                unselectedTextColor = Color(0xFF9EADB5)
                            )
                        )
                    }
                }
            }
        }) { padding ->
            // Keep the YouTube WebView composed while other tabs are selected.
            // Moving it outside the visible bounds preserves its media session;
            // conditionally composing it would destroy the WebView and stop audio.
            Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tab != 1) {
                    Surface(
                        color = Panel,
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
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
                            Surface(
                                color = if (live.recording) Color(0xFF35472A) else Color(0xFF263640),
                                shape = RoundedCornerShape(30.dp)
                            ) {
                                Column(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                                    Text(if (live.recording) "● LIVE GPS" else "● READY", color = if (live.recording) Lime else Color(0xFFB8C6CE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    if (live.recording) Text(String.format(Locale.US, "%.2f KM", live.distance), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                when (tab) {
                    0 -> RideScreen(live, onStart, onStop, onPauseRide, onResumeRide)
                    1 -> RouteMapScreen(live)
                    2 -> AnalyticsScreen()
                    3 -> RideHistoryScreen()
                    4 -> BikeGarageScreen()
                    5 -> MusicScreen()
                    6 -> Spacer(Modifier.weight(1f))
                    7 -> BluetoothDevicesScreen()
                    8 -> FitnessAccountScreen()
                    9 -> SafetyScreen()
                    else -> CloudShareScreen(live, cloudSessionId, cloudSendStatus, cloudAccessToken, { cloudAccessToken = it })
                }
            }
            YouTubeScreen(
                modifier = Modifier.fillMaxSize().offset(x = if (tab == 6) 0.dp else 10000.dp)
            )
            }
        }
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

private fun headingDegrees(a: GeoPoint, b: GeoPoint): Double {
    val lat1 = Math.toRadians(a.latitude); val lat2 = Math.toRadians(b.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val y = kotlin.math.sin(dLon) * kotlin.math.cos(lat2)
    val x = kotlin.math.cos(lat1) * kotlin.math.sin(lat2) - kotlin.math.sin(lat1) * kotlin.math.cos(lat2) * kotlin.math.cos(dLon)
    return (Math.toDegrees(kotlin.math.atan2(y, x)) + 360.0) % 360.0
}
private fun headingLabel(degrees: Double): String = listOf("Bắc", "Đông Bắc", "Đông", "Đông Nam", "Nam", "Tây Nam", "Tây", "Tây Bắc")[( ((degrees + 22.5) % 360) / 45).toInt()]

private fun nearestRouteDistanceMeters(point: GeoPoint, route: List<GeoPoint>): Float {
    if (route.isEmpty()) return Float.MAX_VALUE
    val user = Location("user").apply { latitude = point.latitude; longitude = point.longitude }
    return route.minOf { p -> Location("route").apply { latitude = p.latitude; longitude = p.longitude }.distanceTo(user) }
}

@Composable
private fun RideScreen(live: LiveRide, onStart: (String) -> Unit, onStop: () -> Unit, onPauseRide: () -> Unit, onResumeRide: () -> Unit) {
    var selectedActivity by remember { mutableStateOf("Đạp xe") }
    val activities = listOf("Đạp xe", "Đi bộ", "Đi bộ đường dài", "Chạy bộ", "Chạy địa hình", "Đi bộ nhanh", "Tập luyện ngoài trời")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CHỌN HOẠT ĐỘNG", color = Lime, fontWeight = FontWeight.Bold, fontSize = 11.sp)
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
                    Text(if (offlineMap) "OFFLINE: BẬT · DÙNG LẠI MẠNG" else "CHỈ DÙNG TILE ĐÃ LƯU", color = Lime, fontSize = 10.sp)
                }
            }
            OSMRouteMap(live.points, Modifier.fillMaxWidth().height(340.dp)
                .clip(RoundedCornerShape(16.dp)).background(Ink), offlineMode = offlineMap, mapLayer = homeMapLayer)
            Text("Lớp bản đồ được đồng bộ với màn hình Điều hướng. Offline dùng MBTiles đã nhập và bộ nhớ tile; tải vùng trực tiếp chưa khả dụng.", color = Color.LightGray, fontSize = 9.sp)
        }
        if (!live.recording) {
            Button(onClick = { onStart(selectedActivity) }, modifier = Modifier.fillMaxWidth().height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(16.dp)) {
                Text("BẮT ĐẦU ${selectedActivity.uppercase(Locale.getDefault())}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { if (live.paused) onResumeRide() else onPauseRide() }, modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(14.dp)) {
                    Icon(if (live.paused) Icons.Default.PlayArrow else Icons.Default.Pause, null, tint = Ink)
                    Spacer(Modifier.width(6.dp)); Text(if (live.paused) "TIẾP TỤC" else "TẠM DỪNG", color = Ink, fontWeight = FontWeight.Bold)
                }
                Button(onClick = onStop, modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB94B4B)), shape = RoundedCornerShape(14.dp)) {
                    Text("KẾT THÚC", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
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
        else -> TileSourceFactory.MAPNIK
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
            load(ctx, android.preference.PreferenceManager.getDefaultSharedPreferences(ctx))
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
            setBuiltInZoomControls(true)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(12.5)
            controller.setCenter(GeoPoint(10.7769, 106.7009))
            onResume()
        }
    }, update = { map ->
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

@Composable
private fun RideHistoryScreen() {
    val context = LocalContext.current
    val db = remember { RideDatabase(context) }
    var rides by remember { mutableStateOf(db.listRides()) }
    var selected by remember { mutableStateOf<RideDatabase.Ride?>(null) }
    var selectedPoints by remember { mutableStateOf(emptyList<RideDatabase.TrackPoint>()) }
    var editName by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (selected == null) "LỊCH SỬ CHUYẾN ĐI" else "CHI TIẾT HÀNH TRÌNH", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            TextButton(onClick = { if (selected != null) selected = null else rides = db.listRides() }) { Text(if (selected != null) "Quay lại" else "Làm mới", color = Lime) }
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
                OutlinedButton(onClick = { db.deleteRide(ride.id); rides = db.listRides(); selected = null }) { Text("Xóa chuyến đi", color = Color(0xFFFF8A80)) }
            }
            if (showRenameDialog) {
                AlertDialog(
                    onDismissRequest = { showRenameDialog = false },
                    title = { Text("Đổi tên chuyến đi") },
                    text = {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it.take(80) },
                            label = { Text("Tên chuyến đi") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val newName = editName.trim()
                            if (newName.isNotEmpty()) {
                                db.renameRide(ride.id, newName)
                                selected = db.listRides().firstOrNull { it.id == ride.id }
                                rides = db.listRides()
                            }
                            showRenameDialog = false
                        }) { Text("LƯU", color = Lime) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRenameDialog = false }) { Text("HỦY") }
                    }
                )
            }
        } else if (rides.isEmpty()) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, null, tint = Lime, modifier = Modifier.size(38.dp))
                    Text("Chưa có chuyến đi nào", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Các chuyến đi đã kết thúc sẽ xuất hiện tại đây.", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(rides, key = { it.id }) { ride ->
                    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ride.name, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(SimpleDateFormat("dd/MM HH:mm", Locale("vi", "VN")).format(Date(ride.startedAt)), color = Color.LightGray, fontSize = 10.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                HistoryValue("Quãng đường", String.format(Locale.US, "%.2f km", ride.distanceM / 1000))
                                HistoryValue("Tốc độ TB", String.format(Locale.US, "%.1f km/h", ride.avgSpeedKmh))
                                HistoryValue("Tối đa", String.format(Locale.US, "%.1f km/h", ride.maxSpeedKmh))
                            }
                            TextButton(onClick = { selected = ride; selectedPoints = db.getTrackPoints(ride.id) }) { Text("Xem bản đồ & phân tích  →", color = Lime) }
                        }
                    }
                }
            }
        }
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
    val context = LocalContext.current
    var selectedName by remember { mutableStateOf("Chưa chọn bài hát") }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var audioPreset by remember { mutableStateOf(MusicPlaybackService.PRESET_ORIGINAL) }
    var wideEnabled by remember { mutableStateOf(false) }
    var reverbEnabled by remember { mutableStateOf(false) }
    var eqBandCount by remember { mutableIntStateOf(10) }
    var eqGains by remember { mutableStateOf(FloatArray(20)) }
    var crystalizerEnabled by remember { mutableStateOf(false) }
    var agcEnabled by remember { mutableStateOf(false) }
    var dspPreamp by remember { mutableFloatStateOf(0f) }
    var xBassEnabled by remember { mutableStateOf(false) }
    var xBassAmount by remember { mutableFloatStateOf(0f) }
    val eqFreqs20 = listOf("31", "44", "63", "90", "125", "180", "250", "355", "500", "710", "1k", "1.4k", "2k", "2.8k", "4k", "5.6k", "8k", "11k", "14k", "16k")
    val eqFreqs10 = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    fun sendDsp() {
        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_UPDATE_DSP)
            .putExtra(MusicPlaybackService.EXTRA_EQ, eqGains)
            .putExtra(MusicPlaybackService.EXTRA_BANDS, eqBandCount)
            .putExtra(MusicPlaybackService.EXTRA_CRYSTAL, crystalizerEnabled)
            .putExtra(MusicPlaybackService.EXTRA_AGC, agcEnabled)
            .putExtra(MusicPlaybackService.EXTRA_PREAMP, dspPreamp)
            .putExtra(MusicPlaybackService.EXTRA_XBASS, xBassEnabled)
            .putExtra(MusicPlaybackService.EXTRA_XBASS_DB, xBassAmount))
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
        audioPreset = p.getString("preset", MusicPlaybackService.PRESET_POWER) ?: MusicPlaybackService.PRESET_POWER
        eqBandCount = p.getInt("bands", 10)
        val savedEq = p.getString("eq", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()
        eqGains = savedEq?.copyOf(20) ?: when (audioPreset) {
            MusicPlaybackService.PRESET_POWER -> floatArrayOf(4f,4.5f,5f,4f,3f,1.5f,0f,-1f,-1f,0f,.5f,1f,2f,2.5f,3f,3f,2.5f,2f,1f,0f)
            MusicPlaybackService.PRESET_BRIGHT -> floatArrayOf(2f,2.5f,3f,2.5f,1.5f,.5f,0f,0f,0f,.5f,1f,1.5f,2f,2.5f,3f,3.5f,4f,4f,3.5f,3f)
            MusicPlaybackService.PRESET_VOCAL -> floatArrayOf(-2f,-2f,-1.5f,-1f,-.5f,.5f,1.5f,2f,2.5f,3f,3f,3f,2.5f,2f,1.5f,1f,0f,-.5f,-1f,-1f)
            else -> FloatArray(20)
        }
        crystalizerEnabled = p.getBoolean("crystal", false)
        agcEnabled = p.getBoolean("agc", false)
        dspPreamp = p.getFloat("preamp", 0f)
        xBassEnabled = p.getBoolean("xbass", false)
        xBassAmount = p.getFloat("xbass_db", 0f)
        wideEnabled = p.getBoolean("wide", false)
        reverbEnabled = p.getBoolean("reverb", false)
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
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("VUTARIDE MUSIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            TextButton(onClick = { if (permissionGranted) audioItems = loadDeviceAudio(context) else permissionLauncher.launch(audioPermission) }) {
                Text("LÀM MỚI", color = Lime)
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = Color(0xFF243B55), shape = RoundedCornerShape(22.dp), modifier = Modifier.size(92.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.MusicNote, null, tint = Lime, modifier = Modifier.size(52.dp)) }
                }
                Text(selectedName, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (playing) "ĐANG PHÁT" else "ĐÃ DỪNG / TẠM DỪNG", color = Lime, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex - 1) else context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_PREVIOUS)) }) { Icon(Icons.Default.SkipPrevious, "Bài trước", tint = Lime) }
                    FilledTonalButton(onClick = { if (playing) context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_TOGGLE)) else if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex) else android.widget.Toast.makeText(context, "Hãy cấp quyền và chọn nhạc trước", android.widget.Toast.LENGTH_SHORT).show() }, enabled = selectedName != "Chưa chọn bài hát" || audioItems.isNotEmpty()) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text(if (playing) "TẠM DỪNG" else "PHÁT")
                    }
                    IconButton(onClick = { if (audioItems.isNotEmpty()) startLibraryAt(selectedIndex + 1) else context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_NEXT)) }) { Icon(Icons.Default.SkipNext, "Bài tiếp", tint = Lime) }
                    IconButton(onClick = { context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_STOP)); playing = false }) { Icon(Icons.Default.Stop, "Dừng hẳn", tint = Color(0xFFFF8A80)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { if (permissionGranted) audioItems = loadDeviceAudio(context) else permissionLauncher.launch(audioPermission) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.MusicNote, null); Spacer(Modifier.width(6.dp)); Text("Thư viện nhạc", maxLines = 1)
                    }
                    Button(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Thêm tệp nhạc", maxLines = 1)
                    }
                }
            }
        }
        Surface(color = Color(0xFF15232E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp).heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("VUTARIDE · AUDIO LAB", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("DSP ENGINE · REAL-TIME PCM", color = Color.LightGray, fontSize = 9.sp)
                    }
                    TextButton(onClick = {
                        audioPreset = MusicPlaybackService.PRESET_ORIGINAL
                        eqBandCount = 10
                        eqGains = FloatArray(20)
                        crystalizerEnabled = false
                        agcEnabled = false
                        dspPreamp = 0f
                        xBassEnabled = false
                        xBassAmount = 0f
                        wideEnabled = false
                        reverbEnabled = false
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_RESET_AUDIO))
                    }) { Text("RESET MẶC ĐỊNH", color = Lime, fontSize = 10.sp) }
                }
                Text("SOUND SIGNATURE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(MusicPlaybackService.PRESET_POWER, MusicPlaybackService.PRESET_BRIGHT,
                        MusicPlaybackService.PRESET_VOCAL, MusicPlaybackService.PRESET_ORIGINAL).forEach { preset ->
                        if (preset == audioPreset) Button(onClick = {
                            audioPreset = preset
                            eqGains = when (preset) {
                                MusicPlaybackService.PRESET_POWER -> floatArrayOf(4f,4.5f,5f,4f,3f,1.5f,0f,-1f,-1f,0f,.5f,1f,2f,2.5f,3f,3f,2.5f,2f,1f,0f)
                                MusicPlaybackService.PRESET_BRIGHT -> floatArrayOf(2f,2.5f,3f,2.5f,1.5f,.5f,0f,0f,0f,.5f,1f,1.5f,2f,2.5f,3f,3.5f,4f,4f,3.5f,3f)
                                MusicPlaybackService.PRESET_VOCAL -> floatArrayOf(-2f,-2f,-1.5f,-1f,-.5f,.5f,1.5f,2f,2.5f,3f,3f,3f,2.5f,2f,1.5f,1f,0f,-.5f,-1f,-1f)
                                else -> FloatArray(20)
                            }
                            sendDsp()
                            context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_PRESET).putExtra(MusicPlaybackService.EXTRA_PRESET, preset))
                        }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) { Text(preset, fontSize = 10.sp, maxLines = 1) }
                        else OutlinedButton(onClick = {
                            audioPreset = preset
                            eqGains = when (preset) {
                                MusicPlaybackService.PRESET_POWER -> floatArrayOf(4f,4.5f,5f,4f,3f,1.5f,0f,-1f,-1f,0f,.5f,1f,2f,2.5f,3f,3f,2.5f,2f,1f,0f)
                                MusicPlaybackService.PRESET_BRIGHT -> floatArrayOf(2f,2.5f,3f,2.5f,1.5f,.5f,0f,0f,0f,.5f,1f,1.5f,2f,2.5f,3f,3.5f,4f,4f,3.5f,3f)
                                MusicPlaybackService.PRESET_VOCAL -> floatArrayOf(-2f,-2f,-1.5f,-1f,-.5f,.5f,1.5f,2f,2.5f,3f,3f,3f,2.5f,2f,1.5f,1f,0f,-.5f,-1f,-1f)
                                else -> FloatArray(20)
                            }
                            sendDsp()
                            context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_SET_PRESET).putExtra(MusicPlaybackService.EXTRA_PRESET, preset))
                        }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) { Text(preset, fontSize = 10.sp, maxLines = 1) }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PRECISION EQUALIZER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        FilterChip(selected = eqBandCount == 10, onClick = { eqBandCount = 10; sendDsp() }, label = { Text("10 BAND") })
                        FilterChip(selected = eqBandCount == 20, onClick = { eqBandCount = 20; sendDsp() }, label = { Text("20 BAND") })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("-12 dB", color = Color.LightGray, fontSize = 9.sp)
                    Text("0 dB", color = Lime, fontSize = 9.sp)
                    Text("+12 dB", color = Color.LightGray, fontSize = 9.sp)
                }
                Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    val labels = if (eqBandCount == 20) eqFreqs20 else eqFreqs10
                    val indices = if (eqBandCount == 20) (0 until 20).toList() else listOf(0,2,4,6,8,10,12,14,16,19)
                    indices.forEachIndexed { visibleIndex, actualIndex ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(labels[visibleIndex], color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.width(38.dp))
                            Slider(value = eqGains[actualIndex], onValueChange = { value ->
                                val next = eqGains.copyOf(); next[actualIndex] = value; eqGains = next
                            }, onValueChangeFinished = { sendDsp() }, valueRange = -12f..12f, modifier = Modifier.weight(1f).height(28.dp))
                            Text(String.format(Locale.US, "%+.1f", eqGains[actualIndex]), color = Lime, fontSize = 9.sp, modifier = Modifier.width(38.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PREAMP", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%+.1f dB", dspPreamp), color = Lime, fontSize = 10.sp)
                }
                Slider(value = dspPreamp, onValueChange = { dspPreamp = it }, onValueChangeFinished = { sendDsp() }, valueRange = -12f..6f)
                Divider(color = Color(0xFF344854))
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
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(audioItems, key = { it.uri.toString() }) { item ->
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
private data class UpcomingTurn(val routeIndex: Int, val direction: String, val distanceMeters: Int)

private fun distanceBetween(a: GeoPoint, b: GeoPoint): Float {
    val from = Location("vutaride-route").apply { latitude = a.latitude; longitude = a.longitude }
    val to = Location("vutaride-route").apply { latitude = b.latitude; longitude = b.longitude }
    return from.distanceTo(to)
}

private fun upcomingTurn(current: GeoPoint, route: List<GeoPoint>): UpcomingTurn? {
    if (route.size < 3) return null
    val nearest = route.indices.minByOrNull { distanceBetween(current, route[it]) } ?: return null
    val end = minOf(route.lastIndex - 1, nearest + 45)
    for (i in (nearest + 1)..end) {
        val a = Location("vutaride-bearing").apply { latitude = route[i - 1].latitude; longitude = route[i - 1].longitude }
        val b = Location("vutaride-bearing").apply { latitude = route[i].latitude; longitude = route[i].longitude }
        val c = Location("vutaride-bearing").apply { latitude = route[i + 1].latitude; longitude = route[i + 1].longitude }
        val incoming = a.bearingTo(b)
        val outgoing = b.bearingTo(c)
        val delta = ((outgoing - incoming + 540f) % 360f) - 180f
        if (kotlin.math.abs(delta) >= 38f) {
            val meters = distanceBetween(current, route[i])
            if (meters in 35f..350f) return UpcomingTurn(i, if (delta > 0f) "phải" else "trái", meters.toInt())
        }
    }
    return null
}

private fun importMbTiles(context: Context, uri: Uri): String {
    val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: "offline-map.mbtiles"
    require(displayName.lowercase(Locale.ROOT).endsWith(".mbtiles")) { "Chỉ hỗ trợ tệp bản đồ .mbtiles." }
    val base = Configuration.getInstance().osmdroidBasePath ?: File(context.filesDir, "osmdroid")
    if (!base.exists()) base.mkdirs()
    val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(90).ifBlank { "offline-map.mbtiles" }
    val target = File(base, safeName)
    val temp = File(base, "$safeName.part")
    context.contentResolver.openInputStream(uri).use { input -> requireNotNull(input) { "Không đọc được tệp bản đồ." }; temp.outputStream().buffered().use { output -> input.copyTo(output) } }
    try {
        val db = android.database.sqlite.SQLiteDatabase.openDatabase(temp.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='tiles'", null).use { c ->
                require(c.moveToFirst() && c.getInt(0) > 0) { "Tệp không đúng định dạng MBTiles (thiếu bảng tiles)." }
            }
            val columns = mutableSetOf<String>()
            db.rawQuery("PRAGMA table_info(tiles)", null).use { c ->
                val nameColumn = c.getColumnIndex("name")
                while (c.moveToNext()) if (nameColumn >= 0) columns += c.getString(nameColumn)
            }
            require(setOf("zoom_level", "tile_column", "tile_row", "tile_data").all { it in columns }) {
                "Bảng tiles không đủ các cột theo chuẩn MBTiles."
            }
        } finally { db.close() }
        if (target.exists()) target.delete()
        check(temp.renameTo(target)) { "Không thể lưu bản đồ vào bộ nhớ ứng dụng." }
    } catch (e: Exception) { temp.delete(); throw e }
    return target.name
}

@Composable
private fun RouteMapScreen(live: LiveRide) {
    val context = LocalContext.current
    var origin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var currentGeoPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var mapRefreshToken by remember { mutableIntStateOf(0) }
    var focusLocationToken by remember { mutableIntStateOf(0) }
    var route by remember { mutableStateOf(emptyList<GeoPoint>()) }
    var message by remember { mutableStateOf("Nhập điểm đi và điểm đến để tìm tuyến xe đạp.") }
    var loading by remember { mutableStateOf(false) }
    val mapPrefs = remember { context.getSharedPreferences("ride_map_settings", Context.MODE_PRIVATE) }
    var mapLayer by remember { mutableStateOf(mapPrefs.getString("map_layer", "OSM") ?: "OSM") }
    var offlineMode by remember { mutableStateOf(mapPrefs.getBoolean("offline_mode", false)) }
    var offlineMapLabel by remember { mutableStateOf("") }
    var offlinePacks by remember { mutableStateOf(emptyList<OfflineMapPack>()) }
    var packPendingDelete by remember { mutableStateOf<OfflineMapPack?>(null) }
    var gpsAccuracyMeters by remember { mutableFloatStateOf(0f) }
    var lastAnnouncedTurnIndex by remember { mutableIntStateOf(-1) }
    var lastSafetyVoiceAt by remember { mutableLongStateOf(0L) }
    var routeBikeType by remember { mutableStateOf("Trekking") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(mapRefreshToken) { offlinePacks = withContext(Dispatchers.IO) { OfflineMapPackManager.list(context) } }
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
                if (origin.equals("Vị trí hiện tại", ignoreCase = true)) {
                    message = "Đã cập nhật vị trí · độ chính xác khoảng ${location.accuracy.toInt()} m"
                }
            }
        }
    }
    DisposableEffect(locationGranted, routeLocationListener) {
        if (locationGranted) {
            try {
                @Suppress("MissingPermission")
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 5f, routeLocationListener, Looper.getMainLooper())
            } catch (_: Exception) { }
            try {
                @Suppress("MissingPermission")
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 3f, routeLocationListener, Looper.getMainLooper())
            } catch (_: Exception) { }
        }
        onDispose { try { locationManager.removeUpdates(routeLocationListener) } catch (_: Exception) { } }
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
        if (uri != null) try { route = parseGpxRoute(context, uri); lastAnnouncedTurnIndex = -1; importedGpx = route.isNotEmpty(); message = if (route.size > 1) "Đã nhập GPX · ${route.size} điểm tuyến" else "GPX không có track/route point hợp lệ" } catch (e: Exception) { message = "Lỗi đọc GPX: ${e.message}" }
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
            if (deviation > threshold) {
                deviationMessage = "Lệch tuyến khoảng ${deviation.toInt()} m · kiểm tra bản đồ"
                if (navigationPrefs.getBoolean("navigation_voice", true) && System.currentTimeMillis() - lastVoiceAt > 30_000L) {
                    lastVoiceAt = System.currentTimeMillis()
                    tts.speak("Bạn đang lệch khỏi tuyến đường", TextToSpeech.QUEUE_ADD, null, "route-deviation")
                }
            } else {
                deviationMessage = "Đang trên tuyến · sai lệch ${deviation.toInt()} m"
                if (live.recording && navigationPrefs.getBoolean("navigation_voice", true)) {
                    val cue = upcomingTurn(current, route)
                    if (cue != null && cue.routeIndex != lastAnnouncedTurnIndex && cue.distanceMeters <= 250) {
                        lastAnnouncedTurnIndex = cue.routeIndex
                        tts.speak("Sau khoảng ${cue.distanceMeters} mét, rẽ ${cue.direction}", TextToSpeech.QUEUE_ADD, null, "turn-${cue.routeIndex}")
                    }
                }
            }
        }
    }
    LaunchedEffect(live.speed, live.recording) {
        val speedLimit = navigationPrefs.getInt("safety_speed_alert_kmh", 45).coerceIn(10, 100).toFloat()
        if (live.recording && navigationPrefs.getBoolean("safety_speed_alert", true) && live.speed >= speedLimit && System.currentTimeMillis() - lastSafetyVoiceAt > 60_000L) {
            lastSafetyVoiceAt = System.currentTimeMillis()
            tts.speak("Chú ý, tốc độ đang cao. Hãy kiểm soát và quan sát đường đi.", TextToSpeech.QUEUE_ADD, null, "safety-speed")
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("RIDE NAVIGATION · BẢN ĐỒ & DẪN ĐƯỜNG", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text("Bản đồ nhiều lớp · GPS · MTB · đường xe đạp", color = Color.LightGray, fontSize = 11.sp)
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
                locationPermissionGranted = locationGranted,
                focusLocation = currentGeoPoint,
                focusToken = focusLocationToken
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { mapRefreshToken++ }) { Text("TẢI LẠI", color = Lime, fontSize = 10.sp) }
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
                        Divider(color = SportLine)
                    }
                }
                Text("osmdroid tự đọc các tệp .mbtiles trong thư mục bản đồ. Sau khi nhập/xóa, tải lại bản đồ. Chế độ OFFLINE chặn tải tile qua mạng.", color = Color.Gray, fontSize = 9.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Trekking", "Fastbike", "MTB", "E-bike").forEach { type ->
                FilterChip(selected = routeBikeType == type, onClick = { routeBikeType = type }, label = { Text(type, fontSize = 10.sp) })
            }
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
            val routeOriginPoint = currentGeoPoint
            scope.launch {
                try {
                    val points = withContext(Dispatchers.IO) {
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
                        val url = "https://brouter.de/brouter?lonlats=${a.second},${a.first}|${b.second},${b.first}&profile=${if (routeBikeType == "E-bike") "fastbike" else routeBikeType.lowercase(Locale.ROOT)}&alternativeidx=0&format=geojson"
                        val conn = URL(url).openConnection() as HttpURLConnection
                        conn.connectTimeout = 20000; conn.readTimeout = 30000
                        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }); conn.disconnect()
                        val coords = json.getJSONArray("features").getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates")
                        (0 until coords.length()).map { i -> val c = coords.getJSONArray(i); GeoPoint(c.getDouble(1), c.getDouble(0)) }
                    }
                    route = points; lastAnnouncedTurnIndex = -1; importedGpx = false
                    message = if (points.isNotEmpty()) "Đã tìm thấy tuyến · ${points.size} điểm đường. Hãy kiểm tra biển báo và điều kiện thực tế." else "Không tìm thấy tuyến phù hợp."
                } catch (e: Exception) { route = emptyList(); message = "Không thể tìm tuyến: ${e.message ?: "lỗi kết nối"}" }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
            Text(if (loading) "ĐANG TÌM ĐƯỜNG…" else "TÌM ĐƯỜNG XE ĐẠP", color = Ink, fontWeight = FontWeight.Bold)
        }
        Text(message, color = if (route.isNotEmpty()) Lime else Color.LightGray, fontSize = 11.sp)
        if (route.size > 1) {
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
                    Column(horizontalAlignment = Alignment.End) { Text("THỜI GIAN ƯỚC TÍNH", color = Color.LightGray, fontSize = 9.sp); Text("${(distanceKm / 15.0 * 60).toInt()} phút · 15 km/h", color = Color.White, fontWeight = FontWeight.Bold) }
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
    val scope = rememberCoroutineScope()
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
                    Divider(color = SportLine)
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
private fun SafetyScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vutaride_safety", Context.MODE_PRIVATE) }
    var contactName by remember { mutableStateOf(prefs.getString("contact_name", "") ?: "") }
    var contactPhone by remember { mutableStateOf(prefs.getString("contact_phone", "") ?: "") }
    var currentPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var locationStatus by remember { mutableStateOf("Chưa lấy vị trí. Hãy cập nhật trước khi chia sẻ SOS.") }
    var saved by remember { mutableStateOf(false) }
    var sosCountdown by remember { mutableIntStateOf(0) }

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
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, SportLine)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Lime, modifier = Modifier.size(26.dp))
                    Text("TRUNG TÂM AN TOÀN", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                Text("Thiết lập người liên hệ khẩn cấp và chia sẻ vị trí khi cần. VutaRide không tự gọi hoặc tự gửi tin nhắn.", color = Color.LightGray, fontSize = 11.sp)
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
            try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: Exception) { }
            sensor.close()
        }
    }
    LaunchedEffect(scanning) {
        if (scanning) {
            try { adapter?.bluetoothLeScanner?.startScan(callback) } catch (_: SecurityException) { scanning = false }
            delay(15000)
            try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: Exception) { }
            scanning = false
        } else { try { adapter?.bluetoothLeScanner?.stopScan(callback) } catch (_: Exception) { } }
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
    val rides = remember { RideDatabase(context).listRides() }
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
        Text("SPORT PERFORMANCE · TỔNG QUAN", color = Lime, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 0.5.sp)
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
                Text("PHÂN TÍCH THEO LOẠI HOẠT ĐỘNG", color = Lime, fontWeight = FontWeight.Bold)
                val grouped = rides.groupBy { it.name.substringBefore(" •").substringBefore(" - ").ifBlank { "Khác" } }
                grouped.entries.sortedByDescending { it.value.sumOf { r -> r.distanceM } }.forEach { (activity, items) ->
                    val kmTotal = items.sumOf { it.distanceM } / 1000.0
                    HistoryValue(activity, String.format(Locale.US, "%d buổi • %.1f km • %d kcal", items.size, kmTotal, items.sumOf { it.calories }))
                }
                if (rides.isEmpty()) Text("Hoàn thành buổi tập đầu tiên để xem phân tích.", color = Color.LightGray, fontSize = 11.sp)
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
                        Text("Tự tạm dừng khi đứng yên và tự ghi tiếp khi di chuyển.", color = Color.LightGray, fontSize = 12.sp)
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
