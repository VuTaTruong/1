package com.vutaride.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.MediaPlayer
import android.net.Uri
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import androidx.work.ExistingWorkPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.Executors
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import android.util.Log
import org.json.JSONArray
import java.net.URLEncoder

/** Durable GPS recorder with accuracy filtering, auto-pause and unfinished-ride recovery. */
class RideTrackingService : Service(), LocationListener {
    companion object {
        const val ACTION_START = "com.vutaride.app.START_RIDE"
        const val ACTION_STOP = "com.vutaride.app.STOP_RIDE"
        const val ACTION_RESET = "com.vutaride.app.RESET_RIDE"
        const val ACTION_PAUSE = "com.vutaride.app.PAUSE_RIDE"
        const val ACTION_RESUME = "com.vutaride.app.RESUME_RIDE"
        const val ACTION_LIVE_UPDATE = "com.vutaride.app.LIVE_UPDATE"
        const val ACTION_QUERY_STATE = "com.vutaride.app.QUERY_STATE"
        private const val CHANNEL_ID = "vutaride_tracking"
        private const val NOTIFICATION_ID = 4101
        private const val SAFETY_NOTIFICATION_ID = 4102
        private const val SAFETY_CHANNEL_ID = "vutaride_safety_alerts"
        private const val PREFS = "ride_recovery"
    }

    private lateinit var locationManager: LocationManager
    private var lastLocation: Location? = null
    private var distanceMeters = 0.0
    private var maxSpeed = 0f
    private var startedAt = 0L // elapsedRealtime anchor for the current boot
    private var rideStartWallTime = 0L
    private var rideEndWallTime = 0L
    private var activeBreakStartWallTime = 0L
    private var activeBreakStartedDistanceKm = 0.0
    private var distanceAfterBreakAnchorKm = 0.0
    private var breakLog = JSONArray()
    private var elapsedBaseMs = 0L // active time accumulated before the current anchor
    private var paused = false
    private var autoPaused = false
    private var pausedAt = 0L
    private var pausedTotalMs = 0L
    private var lowSpeedSince = 0L
    private var resumeSamples = 0
    private var rideId = -1L
    private var currentActivityName = "Đạp xe"
    private var fuelLowAlertSent = false
    private var sessionId = ""
    private var lastCloudSendElapsed = 0L
    private var lastGpsFixElapsed = 0L
    private var gpsLost = false
    private val backgroundSafetyMonitor = SafetyEventPolicy()
    private var speedAlertArmed = true
    private var lastSpeedAlertElapsed = 0L
    private var lastSpeedLimitLookupElapsed = 0L
    private var lastSpeedLimitLookupLocation: Location? = null
    private var lastTrafficLookupElapsed = 0L
    private var lastTrafficLookupLocation: Location? = null
    private var lastTrafficAlertElapsed = 0L
    private val seenTrafficAlerts = LinkedHashMap<String, Long>()
    private val speedLimitExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "VutaRide-SpeedLimit").apply { isDaemon = true } }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cloudExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "VutaRide-CloudSync").apply { isDaemon = true } }
    private val gpsWatchdog = object : Runnable {
        override fun run() {
            if (startedAt == 0L || paused && !autoPaused) return
            if (SystemClock.elapsedRealtime() - lastGpsFixElapsed >= 20_000L && !gpsLost) {
                gpsLost = true
                notifyText("Mất tín hiệu GPS · đang chờ khôi phục")
                if (backgroundSafetyEnabled()) notifySafetyAlert("Mất tín hiệu GPS kéo dài · hãy kiểm tra quyền vị trí và tín hiệu vệ tinh.")
                sendCloudStatus("Mất tín hiệu GPS")
            }
            mainHandler.postDelayed(this, 5_000L)
        }
    }
    private var elevationGain = 0.0
    private var movingSeconds = 0L
    private lateinit var rideDb: RideDatabase
    private var gpxPath: String? = null
    // Serialize GPS persistence away from the LocationListener callback thread.
    private val trackWriter = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "VutaRide-TrackWriter").apply { isDaemon = true }
    }

    private fun enqueueTrackPoint(location: Location, speed: Float) {
        if (rideId <= 0L) return
        val ride = rideId
        val lat = location.latitude; val lon = location.longitude
        val altitude = if (location.hasAltitude()) location.altitude else null
        val accuracy = if (location.hasAccuracy()) location.accuracy else null
        val timestamp = location.time
        trackWriter.execute {
            try { rideDb.addPoint(ride, lat, lon, altitude, speed, accuracy, timestamp) }
            catch (e: Exception) { Log.e("VutaRide", "Unable to persist GPS sample", e) }
        }
    }

    private fun flushTrackWrites() {
        val latch = CountDownLatch(1)
        try {
            trackWriter.execute { latch.countDown() }
            if (!latch.await(10, TimeUnit.SECONDS)) Log.w("VutaRide", "Timed out waiting for GPS writes")
        } catch (e: Exception) { Log.e("VutaRide", "Unable to flush GPS writer", e) }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        rideDb = RideDatabase(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra("session_id")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{8,80}")) }?.let {
            sessionId = it
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("session_id", it).apply()
        }
        when (intent?.action) {
            ACTION_STOP -> { stopRecording(); return START_NOT_STICKY }
            ACTION_RESET -> { stopRecording(intent?.getStringExtra("activity_name") ?: currentActivityName); return START_STICKY }
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_QUERY_STATE -> if (startedAt != 0L) broadcastState() else restoreIfNeededOrIdle()
            ACTION_START, null -> if (startedAt == 0L) restoreOrStart(intent?.getStringExtra("activity_name")) else { refreshNotification(); broadcastState() }
        }
        return START_STICKY
    }

    private fun restoreIfNeededOrIdle() {
        val unfinished = rideDb.getUnfinishedRide()
        val savedId = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("ride_id", -1L)
        if (unfinished != null && unfinished.id == savedId) restoreOrStart() else {
            sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).putExtra("recording", false).putExtra("paused", false))
            stopSelf()
        }
    }

    private fun restoreOrStart(activityName: String? = null) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val unfinished = rideDb.getUnfinishedRide()
        if (unfinished != null && prefs.getLong("ride_id", -1L) == unfinished.id) {
            rideId = unfinished.id
            currentActivityName = unfinished.name
            fuelLowAlertSent = prefs.getBoolean("fuel_low_alert_sent", false)
            sessionId = prefs.getString("session_id", sessionId) ?: sessionId
            distanceMeters = prefs.getFloat("distance_m", unfinished.distanceM.toFloat()).toDouble()
            maxSpeed = prefs.getFloat("max_speed", unfinished.maxSpeedKmh.toFloat() / 3.6f)
            elevationGain = prefs.getFloat("elevation_gain", unfinished.elevationGainM.toFloat()).toDouble()
            movingSeconds = prefs.getLong("moving_seconds", unfinished.movingSeconds)
            val nowElapsed = SystemClock.elapsedRealtime()
            val savedStartedElapsed = prefs.getLong("started_elapsed", 0L)
            val savedElapsedMs = prefs.getLong("elapsed_ms", 0L)
            val savedElapsedBaseMs = prefs.getLong("elapsed_base_ms", 0L)
            val savedBootCount = prefs.getInt("boot_count", -1)
            val currentBootCount = try { Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1) } catch (_: Exception) { -1 }
            pausedTotalMs = prefs.getLong("paused_total", 0L)
            rideStartWallTime = prefs.getLong("ride_start_wall_time", prefs.getLong("ride_wall_start", System.currentTimeMillis()))
            activeBreakStartWallTime = prefs.getLong("active_break_start_wall_time", 0L)
            activeBreakStartedDistanceKm = prefs.getFloat("active_break_distance_km", 0f).toDouble()
            distanceAfterBreakAnchorKm = prefs.getFloat("distance_after_break_anchor_km", 0f).toDouble()
            breakLog = try { JSONArray(prefs.getString("rest_log", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
            paused = prefs.getBoolean("paused", false)
            autoPaused = prefs.getBoolean("auto_paused", false)
            // elapsedRealtime resets after a device reboot. Rebase the ride clock while
            // preserving the already accumulated active duration; downtime is not counted.
            val rebooted = savedStartedElapsed > 0L && (
                (savedBootCount >= 0 && currentBootCount >= 0 && savedBootCount != currentBootCount) ||
                    savedStartedElapsed > nowElapsed
                )
            startedAt = if (rebooted || savedStartedElapsed <= 0L) nowElapsed else savedStartedElapsed
            elapsedBaseMs = if (rebooted) savedElapsedMs.coerceAtLeast(0L) else savedElapsedBaseMs.coerceAtLeast(0L)
            if (rebooted) pausedTotalMs = 0L
            pausedAt = if (paused) nowElapsed else 0L
            lastLocation = rideDb.getLastTrackPoint(rideId)?.let { point ->
                Location("vutaride-recovery").apply {
                    latitude = point.latitude; longitude = point.longitude
                    point.altitude?.let { altitude = it }
                    speed = point.speedMps.toFloat(); time = point.timestamp
                }
            }
            startForeground(NOTIFICATION_ID, notification(if (paused) "Đã khôi phục · đang tạm dừng" else "Đã khôi phục chuyến đi GPS"))
            if (!paused || autoPaused) requestGps()
            broadcastState()
            return
        }
        startRecording(activityName)
    }

    private fun startRecording(activityName: String? = null) {
        startForeground(NOTIFICATION_ID, notification("Đang ghi hành trình GPS"))
        if (startedAt != 0L) return
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            stopSelf(); return
        }
        lastLocation = null
        currentActivityName = activityName ?: "Đạp xe"
        fuelLowAlertSent = false
        distanceMeters = 0.0; maxSpeed = 0f; elevationGain = 0.0; movingSeconds = 0L; gpxPath = null
        rideStartWallTime = System.currentTimeMillis(); rideEndWallTime = 0L
        activeBreakStartWallTime = 0L; activeBreakStartedDistanceKm = 0.0
        distanceAfterBreakAnchorKm = 0.0; breakLog = JSONArray()
        startedAt = SystemClock.elapsedRealtime()
        backgroundSafetyMonitor.update(false, 0f, Float.NaN, SystemClock.elapsedRealtime())
        elapsedBaseMs = 0L
        paused = false; autoPaused = false; pausedAt = 0L; pausedTotalMs = 0L; lowSpeedSince = 0L; resumeSamples = 0
        rideId = rideDb.createRide(System.currentTimeMillis(), currentActivityName)
        if (sessionId.isBlank()) sessionId = UUID.randomUUID().toString()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("session_id", sessionId).apply()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putLong("ride_wall_start", System.currentTimeMillis()).apply()
        saveRecoveryState()
        broadcastState()
        requestGps()
    }

    private fun requestGps() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        try {
            lastGpsFixElapsed = SystemClock.elapsedRealtime()
            gpsLost = false
            mainHandler.removeCallbacks(gpsWatchdog)
            mainHandler.postDelayed(gpsWatchdog, 20_000L)
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this)
        } catch (_: SecurityException) {
            if (!autoPaused) stopRecording()
        }
    }

    private fun pauseRecording() {
        if (startedAt == 0L || paused) return
        closeDistanceAfterPreviousBreak()
        paused = true; autoPaused = false; pausedAt = SystemClock.elapsedRealtime()
        activeBreakStartWallTime = System.currentTimeMillis()
        activeBreakStartedDistanceKm = distanceMeters / 1000.0
        lastLocation = null
        backgroundSafetyMonitor.update(false, 0f, Float.NaN, SystemClock.elapsedRealtime())
        try { locationManager.removeUpdates(this) } catch (_: Exception) { }
        saveRecoveryState(); broadcastState()
        notifyText("Đã tạm dừng · chờ tiếp tục")
    }

    private fun resumeRecording() {
        if (startedAt == 0L || !paused) return
        val resumedAt = System.currentTimeMillis()
        val restStart = activeBreakStartWallTime.takeIf { it > 0L } ?: (resumedAt - (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L))
        val durationMs = (resumedAt - restStart).coerceAtLeast(0L)
        pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
        breakLog.put(JSONObject().put("start", restStart).put("end", resumedAt).put("duration_ms", durationMs)
            .put("distance_after_km", 0.0).put("distance_at_resume_km", distanceMeters / 1000.0))
        distanceAfterBreakAnchorKm = distanceMeters / 1000.0
        activeBreakStartWallTime = 0L
        paused = false; autoPaused = false; pausedAt = 0L; lastLocation = null; lowSpeedSince = 0L; resumeSamples = 0
        saveRecoveryState(); requestGps(); broadcastState()
    }

    override fun onLocationChanged(location: Location) {
        if (startedAt == 0L || (paused && !autoPaused)) return
        // Ignore low-confidence fixes and implausible jumps; this helps avoid GPS spikes.
        if (location.hasAccuracy() && location.accuracy > maxGpsAccuracyMeters()) return
        lastGpsFixElapsed = SystemClock.elapsedRealtime()
        if (gpsLost) { gpsLost = false; notifyText("GPS đã khôi phục · tiếp tục ghi") }
        val previous = lastLocation
        val rawSpeed: Float = if (location.hasSpeed()) location.speed else if (previous != null) {
            val dt = ((location.time - previous.time).coerceAtLeast(1L)) / 1000.0
            (previous.distanceTo(location) / dt).toFloat()
        } else 0f
        if (previous != null) {
            val dtSec = ((location.time - previous.time).coerceAtLeast(1L)) / 1000.0
            val segment = previous.distanceTo(location).toDouble()
            // Reject points that imply an impossible jump; keep last accepted fix as anchor.
            if (dtSec > 0 && segment / dtSec > 45.0) return
        }
        updateBackgroundSafety(rawSpeed * 3.6f, location)

        if (autoPauseEnabled()) {
            if (rawSpeed < autoPauseSpeedMps()) {
                if (lowSpeedSince == 0L) lowSpeedSince = SystemClock.elapsedRealtime()
                val lowDuration = SystemClock.elapsedRealtime() - lowSpeedSince
                if (!autoPaused && lowDuration >= autoPauseDelayMs()) enterAutoPause()
                if (autoPaused) {
                    lastLocation = Location(location)
                    enqueueTrackPoint(location, rawSpeed)
                    return
                }
            } else {
                lowSpeedSince = 0L
                if (autoPaused) {
                    if (rawSpeed >= autoResumeSpeedMps()) resumeSamples++ else resumeSamples = 0
                    lastLocation = Location(location)
                    if (resumeSamples < 2) return
                    exitAutoPause()
                }
            }
        }

        if (previous != null) {
            val segment = previous.distanceTo(location).toDouble()
            val dt = ((location.time - previous.time).coerceAtLeast(0L) / 1000L).coerceAtMost(10L)
            if (segment in 2.0..150.0 && rawSpeed > 0.8f) distanceMeters += segment
            if (location.hasAltitude() && previous.hasAltitude()) {
                val delta = location.altitude - previous.altitude
                if (delta in 3.0..30.0) elevationGain += delta
            }
            if (rawSpeed > 1.0f) movingSeconds += dt
        }
        val speed = rawSpeed.coerceIn(0f, 45f)
        maybeLookupRoadSpeedLimit(location)
        maybeLookupTrafficAlerts(location)
        checkVehicleSpeedAlert(speed * 3.6f)
        maybeAlertLowFuel()
        if (speed > maxSpeed) maxSpeed = speed
        lastLocation = Location(location)
        enqueueTrackPoint(location, speed)
        uploadCloudLocation(location, speed)
        saveRecoveryState()
        val elapsed = elapsedSeconds()
        val avgSpeed = if (movingSeconds > 0) distanceMeters / movingSeconds * 3.6 else 0.0
        sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).apply {
            putExtra("latitude", location.latitude); putExtra("longitude", location.longitude)
            putExtra("speed_kmh", speed * 3.6f); putExtra("distance_km", distanceMeters / 1000.0)
            putExtra("max_speed_kmh", maxSpeed * 3.6f); putExtra("avg_speed_kmh", avgSpeed)
            putExtra("elevation_gain_m", elevationGain); putExtra("elapsed_seconds", elapsed)
            putExtra("recording", true); putExtra("paused", false); putExtra("auto_paused", false)
            putExtra("gps_accuracy_m", if (location.hasAccuracy()) location.accuracy else -1f)
            val speedPrefs = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
            putExtra("auto_speed_limit_kmh", speedPrefs.getFloat("auto_limit_kmh", -1f))
            putExtra("auto_speed_limit_road", speedPrefs.getString("auto_limit_road", "") ?: "")
            putExtra("auto_speed_limit_status", speedPrefs.getString("auto_limit_status", "Chưa có dữ liệu giới hạn tốc độ") ?: "Chưa có dữ liệu giới hạn tốc độ")
        })
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION_ID,
            notification(String.format(Locale.getDefault(), "%.2f km · %02d:%02d", distanceMeters / 1000, elapsed / 60, elapsed % 60)))
    }

    /** Look up OSM maxspeed tags for the road nearest to the current GPS fix. */
    private fun maybeLookupRoadSpeedLimit(location: Location) {
        val prefs = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
        if (!prefs.getBoolean("auto_limit_enabled", false)) return
        val now = SystemClock.elapsedRealtime()
        val previous = lastSpeedLimitLookupLocation
        // Road limits change infrequently. Throttle network lookups and avoid matching
        // a road from a low-confidence GPS fix to reduce battery/data use and false matches.
        if (location.hasAccuracy() && location.accuracy > 30f) return
        if (now - lastSpeedLimitLookupElapsed < 90_000L) return
        if (previous != null && previous.distanceTo(location) < 150f && now - lastSpeedLimitLookupElapsed < 240_000L) return
        lastSpeedLimitLookupElapsed = now
        lastSpeedLimitLookupLocation = Location(location)
        val lat = location.latitude
        val lon = location.longitude
        speedLimitExecutor.execute {
            var connection: HttpURLConnection? = null
            try {
                val query = "[out:json][timeout:15];way(around:35,$lat,$lon)[\"highway\"][\"maxspeed\"];out tags geom;"
                connection = (URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("User-Agent", "VutaRide Android app")
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                }
                val body = "data=" + URLEncoder.encode(query, "UTF-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
                val json = connection.inputStream.bufferedReader().use { it.readText() }
                val elements = JSONObject(json).optJSONArray("elements") ?: JSONArray()
                var bestLimit = -1f
                var bestDistance = Float.MAX_VALUE
                var bestRoad = ""
                for (i in 0 until elements.length()) {
                    val way = elements.optJSONObject(i) ?: continue
                    val tags = way.optJSONObject("tags") ?: continue
                    val parsed = parseOsmMaxSpeed(tags.optString("maxspeed", "")) ?: continue
                    val geometry = way.optJSONArray("geometry") ?: continue
                    val points = ArrayList<Location>(geometry.length())
                    for (j in 0 until geometry.length()) {
                        val node = geometry.optJSONObject(j) ?: continue
                        val point = Location("osm").apply {
                            latitude = node.optDouble("lat", Double.NaN)
                            longitude = node.optDouble("lon", Double.NaN)
                        }
                        if (point.latitude.isFinite() && point.longitude.isFinite()) points.add(point)
                    }
                    if (points.isEmpty()) continue
                    val distance = points.minOf { it.distanceTo(location) }
                    if (distance < bestDistance && distance <= 40f) {
                        bestDistance = distance
                        bestLimit = parsed
                        bestRoad = tags.optString("name", tags.optString("ref", "Đường hiện tại"))
                    }
                }
                val currentPrefs = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
                val oldLimit = currentPrefs.getFloat("auto_limit_kmh", -1f)
                val oldRoad = currentPrefs.getString("auto_limit_road", "") ?: ""
                val edit = currentPrefs.edit()
                if (bestLimit > 0f) {
                    edit.putFloat("auto_limit_kmh", bestLimit)
                        .putString("auto_limit_road", bestRoad)
                        .putString("auto_limit_status", "Đã nhận diện giới hạn từ OpenStreetMap")
                    // Re-arm only when the matched road or its limit actually changes.
                    if (oldLimit != bestLimit || oldRoad != bestRoad) speedAlertArmed = true
                } else {
                    edit.putFloat("auto_limit_kmh", -1f)
                        .putString("auto_limit_road", "")
                        .putString("auto_limit_status", "Chưa có dữ liệu giới hạn tốc độ · dùng giới hạn thủ công")
                }
                edit.putLong("auto_limit_updated_at", System.currentTimeMillis()).apply()
                sendSpeedLimitUpdate()
            } catch (e: Exception) {
                Log.w("VutaRide", "OSM speed-limit lookup failed", e)
                getSharedPreferences("motor_speed_settings", MODE_PRIVATE).edit()
                    .putFloat("auto_limit_kmh", -1f)
                    .putString("auto_limit_road", "")
                    .putString("auto_limit_status", "Không tải được dữ liệu · dùng giới hạn thủ công").apply()
                sendSpeedLimitUpdate()
            } finally { connection?.disconnect() }
        }
    }

    private fun parseOsmMaxSpeed(raw: String): Float? {
        val value = raw.trim().lowercase(Locale.US)
        val match = Regex("^(\\d{1,3}(?:\\.\\d+)?)\\s*(mph|km/?h)?$").matchEntire(value) ?: return null
        val number = match.groupValues[1].toFloatOrNull() ?: return null
        val kmh = if (match.groupValues[2] == "mph") number * 1.60934f else number
        return kmh.takeIf { it in 10f..160f }
    }

    private fun sendSpeedLimitUpdate() {
        val prefs = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
        sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).apply {
            putExtra("auto_speed_limit_kmh", prefs.getFloat("auto_limit_kmh", -1f))
            putExtra("auto_speed_limit_road", prefs.getString("auto_limit_road", "") ?: "")
            putExtra("auto_speed_limit_status", prefs.getString("auto_limit_status", "Chưa có dữ liệu giới hạn tốc độ") ?: "Chưa có dữ liệu giới hạn tốc độ")
            putExtra("recording", startedAt != 0L); putExtra("paused", paused)
        })
    }

    /** Vehicle-specific speed thresholds; settings are isolated by selected vehicle profile. */
    private fun checkVehicleSpeedAlert(speedKmh: Float) {
        val selected = getSharedPreferences("ride_vehicle_settings", MODE_PRIVATE).getString("vehicle_mode", "Xe đạp") ?: "Xe đạp"
        val key = when (selected) { "Xe máy" -> "motorcycle"; "Ô tô con", "Ô tô" -> "car"; "Xe lớn", "Xe tải" -> "large"; else -> "bicycle" }
        val prefs = getSharedPreferences("traffic_alert_settings", MODE_PRIVATE)
        val defaults = when (key) { "motorcycle" -> 50f; "car" -> 80f; "large" -> 60f; else -> 25f }
        val legacy = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
        val limit = prefs.getFloat("${key}_limit_kmh", if (key == "motorcycle") legacy.getFloat("limit_kmh", defaults) else defaults).coerceIn(10f, 160f)
        val tolerance = prefs.getFloat("${key}_tolerance_kmh", if (key == "motorcycle") legacy.getFloat("tolerance_kmh", 5f) else 5f).coerceIn(0f, 25f)
        val enabled = prefs.getBoolean("${key}_speed_enabled", if (key == "motorcycle") legacy.getBoolean("alarm_enabled", true) else true)
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (speedKmh < limit - 2f) speedAlertArmed = true
        if (speedKmh <= limit + tolerance || !speedAlertArmed || now - lastSpeedAlertElapsed < 7000L) return
        speedAlertArmed = false; lastSpeedAlertElapsed = now
        try {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 85)
            tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
            mainHandler.postDelayed({ try { tone.release() } catch (_: Exception) { } }, 1100L)
            notifyText(String.format(Locale.getDefault(), "Cảnh báo tốc độ %s · %.0f / %.0f km/h", selected, speedKmh, limit))
        } catch (e: Exception) { Log.w("VutaRide", "Unable to play vehicle speed warning", e) }
    }

    /** Query mapped cameras, signs and hazards sparingly; alert only on mapped objects near GPS. */
    private fun maybeLookupTrafficAlerts(location: Location) {
        val prefs = getSharedPreferences("traffic_alert_settings", MODE_PRIVATE)
        if (!prefs.getBoolean("mapped_alerts_enabled", true)) return
        if (location.hasAccuracy() && location.accuracy > 25f) return
        val now = SystemClock.elapsedRealtime(); val previous = lastTrafficLookupLocation
        if (now - lastTrafficLookupElapsed < 45_000L) return
        if (previous != null && previous.distanceTo(location) < 100f) return
        lastTrafficLookupElapsed = now; lastTrafficLookupLocation = Location(location)
        val lat = location.latitude; val lon = location.longitude
        speedLimitExecutor.execute {
            var connection: HttpURLConnection? = null
            try {
                val query = TrafficAlertEngine.overpassQuery(lat, lon, 250)
                connection = (URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 8_000; readTimeout = 20_000; doOutput = true
                    setRequestProperty("User-Agent", "VutaRide Android app")
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                }
                val body = "data=" + URLEncoder.encode(query, "UTF-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
                val alerts = TrafficAlertEngine.parse(connection.inputStream.bufferedReader().use { it.readText() })
                val currentPrefs = getSharedPreferences("traffic_alert_settings", MODE_PRIVATE)
                val nowWall = System.currentTimeMillis()
                seenTrafficAlerts.entries.removeAll { nowWall - it.value > 30 * 60_000L }
                for (alert in alerts) {
                    val distance = TrafficAlertEngine.distanceMeters(lat, lon, alert.latitude, alert.longitude)
                    val radius = when (alert.kind) { TrafficAlertPoint.Kind.SPEED_CAMERA -> 120.0; TrafficAlertPoint.Kind.TRAFFIC_SIGN -> 55.0; TrafficAlertPoint.Kind.HAZARD -> 100.0 }
                    if (distance > radius || seenTrafficAlerts.containsKey(alert.id)) continue
                    val enabled = when (alert.kind) {
                        TrafficAlertPoint.Kind.SPEED_CAMERA -> currentPrefs.getBoolean("camera_enabled", true)
                        TrafficAlertPoint.Kind.TRAFFIC_SIGN -> currentPrefs.getBoolean("sign_enabled", true)
                        TrafficAlertPoint.Kind.HAZARD -> currentPrefs.getBoolean("hazard_enabled", true)
                    }
                    if (!enabled) continue
                    seenTrafficAlerts[alert.id] = nowWall
                    if (SystemClock.elapsedRealtime() - lastTrafficAlertElapsed < 12_000L) continue
                    lastTrafficAlertElapsed = SystemClock.elapsedRealtime()
                    val message = "${alert.title} · ${distance.toInt()} m · dữ liệu OpenStreetMap"
                    mainHandler.post {
                        try {
                            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 78)
                            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 650)
                            mainHandler.postDelayed({ try { tone.release() } catch (_: Exception) { } }, 800L)
                        } catch (_: Exception) { }
                        notifyText(message)
                    }
                    break
                }
                currentPrefs.edit().putLong("last_mapped_alert_sync", nowWall).putString("mapped_alert_status", "Đã kiểm tra dữ liệu OpenStreetMap quanh vị trí hiện tại").apply()
            } catch (e: Exception) {
                Log.w("VutaRide", "Traffic alert lookup failed", e)
                getSharedPreferences("traffic_alert_settings", MODE_PRIVATE).edit().putString("mapped_alert_status", "Không tải được dữ liệu cảnh báo · hãy quan sát biển báo thực tế").apply()
            } finally { connection?.disconnect() }
        }
    }

    private fun enterAutoPause() {
        closeDistanceAfterPreviousBreak()
        paused = true; autoPaused = true; pausedAt = SystemClock.elapsedRealtime(); resumeSamples = 0
        activeBreakStartWallTime = System.currentTimeMillis()
        activeBreakStartedDistanceKm = distanceMeters / 1000.0
        saveRecoveryState(); broadcastState(); notifyText("Tự tạm dừng · phát hiện đứng yên")
    }

    private fun exitAutoPause() {
        val resumedAt = System.currentTimeMillis()
        val restStart = activeBreakStartWallTime.takeIf { it > 0L } ?: (resumedAt - (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L))
        val durationMs = (resumedAt - restStart).coerceAtLeast(0L)
        pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
        breakLog.put(JSONObject().put("start", restStart).put("end", resumedAt).put("duration_ms", durationMs)
            .put("distance_after_km", 0.0).put("distance_at_resume_km", distanceMeters / 1000.0))
        distanceAfterBreakAnchorKm = distanceMeters / 1000.0
        activeBreakStartWallTime = 0L
        paused = false; autoPaused = false; pausedAt = 0L; resumeSamples = 0
        saveRecoveryState(); broadcastState(); notifyText("Đã tự tiếp tục ghi")
    }

    private fun closeDistanceAfterPreviousBreak() {
        if (breakLog.length() <= 0) return
        val last = breakLog.optJSONObject(breakLog.length() - 1) ?: return
        val anchor = last.optDouble("distance_at_resume_km", distanceAfterBreakAnchorKm)
        last.put("distance_after_km", ((distanceMeters / 1000.0) - anchor).coerceAtLeast(0.0))
    }

    private fun stopRecording(restartAs: String? = null) {
        if (paused && pausedAt > 0L) {
            val ended = System.currentTimeMillis()
            val restStart = activeBreakStartWallTime.takeIf { it > 0L } ?: (ended - (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L))
            val durationMs = (ended - restStart).coerceAtLeast(0L)
            pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
            breakLog.put(JSONObject().put("start", restStart).put("end", ended).put("duration_ms", durationMs)
                .put("distance_after_km", 0.0).put("distance_at_resume_km", distanceMeters / 1000.0))
        } else closeDistanceAfterPreviousBreak()
        rideEndWallTime = System.currentTimeMillis()
        mainHandler.removeCallbacks(gpsWatchdog)
        revokeRemoteSharesOnStop()
        try { locationManager.removeUpdates(this) } catch (_: Exception) { }
        if (rideId > 0) {
            // Ensure every accepted GPS sample is committed before GPX export and ride finalization.
            flushTrackWrites()
            gpxPath = if (rideDb.getTrackPointCount(rideId) >= 2L) writeGpx() else null
            val elapsed = elapsedSeconds().coerceAtLeast(1L)
            val avg = if (movingSeconds > 0) (distanceMeters / movingSeconds) * 3.6 else 0.0
            rideDb.finishRide(rideId, System.currentTimeMillis(), distanceMeters, movingSeconds, avg,
                maxSpeed * 3.6, elevationGain, 0, gpxPath)
        }
        clearRecoveryState()
        sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).apply {
            putExtra("recording", false); putExtra("paused", false); putExtra("auto_paused", false)
            putExtra("ride_start_wall_time", rideStartWallTime); putExtra("ride_end_wall_time", rideEndWallTime)
            putExtra("total_rest_ms", pausedTotalMs); putExtra("active_break_start_wall_time", 0L); putExtra("rest_log", breakLog.toString())
            putExtra("ride_id", rideId); putExtra("moving_seconds", movingSeconds)
        })
        backgroundSafetyMonitor.update(false, 0f, Float.NaN, SystemClock.elapsedRealtime())
        getSharedPreferences("vutaride_safety", MODE_PRIVATE).edit().putBoolean("background_monitor_active", false).putLong("background_stopped_duration_ms", 0L).apply()
        startedAt = 0L; elapsedBaseMs = 0L; lastLocation = null; rideId = -1L; sessionId = ""; currentActivityName = "Đạp xe"; fuelLowAlertSent = false; paused = false; autoPaused = false; pausedAt = 0L; pausedTotalMs = 0L
        activeBreakStartWallTime = 0L
        if (!restartAs.isNullOrBlank()) { startRecording(restartAs); return }
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    private fun elapsedMilliseconds(): Long {
        val now = if (paused) pausedAt else SystemClock.elapsedRealtime()
        return elapsedBaseMs + (now - startedAt - pausedTotalMs).coerceAtLeast(0L)
    }

    private fun elapsedSeconds(): Long = elapsedMilliseconds() / 1000L

    private fun broadcastState() {
        sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).apply {
            putExtra("speed_kmh", 0f); putExtra("distance_km", distanceMeters / 1000.0)
            putExtra("max_speed_kmh", maxSpeed * 3.6f); putExtra("elevation_gain_m", elevationGain)
            putExtra("elapsed_seconds", elapsedSeconds()); putExtra("recording", startedAt != 0L)
            putExtra("avg_speed_kmh", if (movingSeconds > 0) distanceMeters / movingSeconds * 3.6 else 0.0)
            putExtra("paused", paused); putExtra("auto_paused", autoPaused)
            putExtra("ride_start_wall_time", rideStartWallTime); putExtra("ride_end_wall_time", rideEndWallTime)
            putExtra("total_rest_ms", pausedTotalMs)
            putExtra("active_break_start_wall_time", activeBreakStartWallTime)
            putExtra("ride_id", rideId); putExtra("moving_seconds", movingSeconds)
            putExtra("rest_log", breakLog.toString())
            lastLocation?.let {
                putExtra("latitude", it.latitude); putExtra("longitude", it.longitude)
                putExtra("gps_accuracy_m", if (it.hasAccuracy()) it.accuracy else 0f)
            }
            val speedPrefs = getSharedPreferences("motor_speed_settings", MODE_PRIVATE)
            putExtra("auto_speed_limit_kmh", speedPrefs.getFloat("auto_limit_kmh", -1f))
            putExtra("auto_speed_limit_road", speedPrefs.getString("auto_limit_road", "") ?: "")
            putExtra("auto_speed_limit_status", speedPrefs.getString("auto_limit_status", "Chưa có dữ liệu giới hạn tốc độ") ?: "Chưa có dữ liệu giới hạn tốc độ")
        })
    }

    private fun saveRecoveryState() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putLong("ride_id", rideId).putString("session_id", sessionId)
            .putLong("started_elapsed", startedAt).putLong("elapsed_ms", elapsedMilliseconds())
            .putLong("elapsed_base_ms", elapsedBaseMs).putLong("saved_wall_time", System.currentTimeMillis())
            .putInt("boot_count", try { Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1) } catch (_: Exception) { -1 })
            .putLong("paused_total", pausedTotalMs)
            .putLong("ride_start_wall_time", rideStartWallTime)
            .putLong("active_break_start_wall_time", activeBreakStartWallTime)
            .putFloat("active_break_distance_km", activeBreakStartedDistanceKm.toFloat())
            .putFloat("distance_after_break_anchor_km", distanceAfterBreakAnchorKm.toFloat())
            .putString("rest_log", breakLog.toString())
            .putBoolean("paused", paused).putBoolean("auto_paused", autoPaused)
            .putString("activity_name", currentActivityName).putBoolean("fuel_low_alert_sent", fuelLowAlertSent)
            .putFloat("distance_m", distanceMeters.toFloat()).putFloat("max_speed", maxSpeed)
            .putFloat("elevation_gain", elevationGain.toFloat()).putLong("moving_seconds", movingSeconds).apply()
    }
    private fun clearRecoveryState() { getSharedPreferences(PREFS, MODE_PRIVATE).edit().clear().apply() }
    private fun maybeAlertLowFuel() {
        if (fuelLowAlertSent || startedAt == 0L) return
        val n = currentActivityName.lowercase(Locale.ROOT)
        val vehicle = when {
            n.contains("xe tải") || n.contains("xe tai") || n.contains("truck") -> "Xe tải"
            n.contains("ô tô") || n.contains("oto") || n.contains("ôto") || n.contains("car") -> "Ô tô con"
            n.contains("xe máy") || n.contains("xe may") || n.contains("motor") || n.contains("moto") -> "Xe máy"
            else -> return
        }
        val fuelPrefs = getSharedPreferences("vutaride_fuel_v1", MODE_PRIVATE)
        val raw = fuelPrefs.getString("profile_$vehicle", null) ?: return
        try {
            val obj = org.json.JSONObject(raw)
            val fuelKind = obj.optString("fuel", "Xăng")
            if (fuelKind != "Xăng" && fuelKind != "Dầu diesel") return
            val capacity = obj.optDouble("tankCapacity", 0.0)
            val rows = obj.optJSONArray("entries") ?: return
            if (capacity <= 0.0 || rows.length() < 2) return
            val entries = (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i) }
                .sortedBy { it.optLong("time", 0L) }
            val latestFull = entries.indexOfLast { it.optBoolean("fullTank", false) }
            if (latestFull < 1) return
            val previousFull = entries.subList(0, latestFull).indexOfLast { it.optBoolean("fullTank", false) }
            if (previousFull < 0) return
            val distanceBetweenFull = entries[latestFull].optDouble("odometerKm") - entries[previousFull].optDouble("odometerKm")
            val usedLiters = entries.subList(previousFull + 1, latestFull + 1).sumOf { it.optDouble("liters", 0.0) }
            if (distanceBetweenFull <= 0.0 || usedLiters <= 0.0) return
            val consumption = usedLiters * 100.0 / distanceBetweenFull
            val latest = entries.last()
            // If the driver entered a new fill-up during this trip, its exact trip offset is unknown;
            // wait until the next trip rather than announce an unreliable range.
            val latestEntryTime = latest.optLong("time", 0L)
            val rideWallStart = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("ride_wall_start", 0L)
            if (rideWallStart > 0L && latestEntryTime > rideWallStart) return
            val extraLiters = entries.drop(latestFull + 1).sumOf { it.optDouble("liters", 0.0) }
            val odoSinceFull = latest.optDouble("odometerKm") - entries[latestFull].optDouble("odometerKm") + distanceMeters / 1000.0
            val remaining = (capacity + extraLiters - odoSinceFull.coerceAtLeast(0.0) * consumption / 100.0).coerceIn(0.0, capacity)
            val rangeKm = remaining * 100.0 / consumption
            if (rangeKm <= 5.0) {
                fuelLowAlertSent = true
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("fuel_low_alert_sent", true).apply()
                notifyText("CẢNH BÁO: nhiên liệu ước tính còn khoảng ${rangeKm.toInt().coerceAtLeast(0)} km")
                try {
                    val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                    tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200)
                    mainHandler.postDelayed({ try { tone.release() } catch (_: Exception) { } }, 1400L)
                } catch (_: Exception) { }
            }
        } catch (_: Exception) { /* Invalid/manual fuel data must never interrupt GPS tracking. */ }
    }

    private fun backgroundSafetyEnabled(): Boolean = getSharedPreferences("vutaride_safety", MODE_PRIVATE)
        .getBoolean("background_monitor_enabled", true)

    /** Runs inside the existing location foreground service, so it continues when the UI tab changes. */
    private fun updateBackgroundSafety(speedKmh: Float, location: Location) {
        val enabled = backgroundSafetyEnabled()
        val accuracy = if (location.hasAccuracy()) location.accuracy else Float.NaN
        val snapshot = backgroundSafetyMonitor.update(
            recording = enabled && startedAt != 0L && !paused && !autoPaused,
            speedKmh = speedKmh,
            accuracyMeters = accuracy,
            nowElapsedMillis = SystemClock.elapsedRealtime()
        )
        val prefs = getSharedPreferences("vutaride_safety", MODE_PRIVATE)
        prefs.edit()
            .putBoolean("background_monitor_active", snapshot.monitoring)
            .putLong("background_stopped_duration_ms", snapshot.stoppedDurationMillis)
            .apply()
        if (snapshot.newlyDetected) {
            val eventText = "Dừng liên tục ít nhất 5 phút · ${SimpleDateFormat("HH:mm:ss dd/MM/yyyy", Locale.getDefault()).format(Date())}"
            prefs.edit().putString("last_safety_event", eventText).putLong("last_safety_event_wall_time", System.currentTimeMillis()).apply()
            notifySafetyAlert("Bạn đã dừng liên tục ít nhất 5 phút. Hãy kiểm tra tình trạng và môi trường xung quanh.")
        }
    }

    private fun notifySafetyAlert(message: String) {
        val alert = NotificationCompat.Builder(this, SAFETY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("VutaRide · Cảnh báo an toàn")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(SAFETY_NOTIFICATION_ID, alert)
    }

    private fun autoPauseEnabled() = getSharedPreferences("ride_settings", MODE_PRIVATE).getBoolean("auto_pause", true)
    private fun autoPauseSpeedMps() = getSharedPreferences("ride_settings", MODE_PRIVATE).getFloat("auto_pause_speed", 1.0f)
    private fun autoResumeSpeedMps() = getSharedPreferences("ride_settings", MODE_PRIVATE).getFloat("auto_resume_speed", 1.1f)
    private fun autoPauseDelayMs() = getSharedPreferences("ride_settings", MODE_PRIVATE).getInt("auto_pause_delay", 8).coerceIn(3, 30) * 1000L
    private fun maxGpsAccuracyMeters() = getSharedPreferences("ride_settings", MODE_PRIVATE).getFloat("max_gps_accuracy", 35f).coerceIn(10f, 100f)
    private fun refreshNotification() = notifyText(if (paused) "Đang tạm dừng" else "Đang ghi GPS")
    private fun notifyText(message: String) { (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION_ID, notification(message)) }

    private fun writeGpx(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = File(getExternalFilesDir(null), "GPX").apply { mkdirs() }
        val file = File(dir, "VutaRide_$stamp.gpx")
        val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        FileOutputStream(file).bufferedWriter().use { out ->
            out.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            out.appendLine("<gpx version=\"1.1\" creator=\"VutaRide\" xmlns=\"http://www.topografix.com/GPX/1/1\">")
            out.appendLine("<trk><name>VutaRide $stamp</name><trkseg>")
            // Read one row at a time from SQLite; memory use stays bounded on very long rides.
            rideDb.forEachTrackPoint(rideId) { point ->
                out.append("<trkpt lat=\"${point.latitude}\" lon=\"${point.longitude}\">")
                point.altitude?.let { out.append("<ele>$it</ele>") }
                out.append("<time>${utc.format(Date(point.timestamp))}</time>")
                out.appendLine("</trkpt>")
            }
            out.appendLine("</trkseg></trk></gpx>")
        }
        return file.absolutePath
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "VutaRide GPS", NotificationManager.IMPORTANCE_LOW)
            val safetyChannel = NotificationChannel(SAFETY_CHANNEL_ID, "VutaRide cảnh báo an toàn", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Cảnh báo GPS mất tín hiệu và dừng lâu trong chuyến đi đang ghi."
                enableVibration(true)
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).apply {
                createNotificationChannel(channel)
                createNotificationChannel(safetyChannel)
            }
        }
    }
    private fun notification(message: String): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("VutaRide").setContentText(message)
        .setOngoing(true).setOnlyAlertOnce(true).build()
    override fun onDestroy() {
        mainHandler.removeCallbacks(gpsWatchdog)
        flushTrackWrites()
        trackWriter.shutdown()
        cloudExecutor.shutdown()
        speedLimitExecutor.shutdown()
        seenTrafficAlerts.clear()
        try { trackWriter.awaitTermination(2, TimeUnit.SECONDS) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    @Deprecated("Deprecated by Android") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER && startedAt != 0L) {
            lastGpsFixElapsed = SystemClock.elapsedRealtime(); gpsLost = false
            notifyText("GPS đã bật · đang tìm tín hiệu")
        }
    }
    override fun onProviderDisabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER && startedAt != 0L && !gpsLost) {
            gpsLost = true; notifyText("GPS đã tắt · hãy bật vị trí")
            if (backgroundSafetyEnabled()) notifySafetyAlert("GPS vừa bị tắt · VutaRide không thể tiếp tục giám sát vị trí cho đến khi GPS được bật lại.")
        }
    }

    private fun sendCloudStatus(message: String) {
        sendBroadcast(Intent(ACTION_LIVE_UPDATE).setPackage(packageName).putExtra("cloud_status", message))
    }

    private fun uploadCloudLocation(location: Location, speedMps: Float) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastCloudSendElapsed < 15_000L) return
        val prefs = getSharedPreferences("vutaride_cloud", MODE_PRIVATE)
        if (!prefs.getBoolean("share_enabled", false)) return
        val endpoint = prefs.getString("endpoint", "")?.trim().orEmpty()
        val token = CloudTokenVault.read(this)
        if (!endpoint.startsWith("https://") || token.isBlank() || sessionId.isBlank()) return
        lastCloudSendElapsed = now
        val payload = JSONObject().apply {
            put("session_id", sessionId); put("latitude", location.latitude); put("longitude", location.longitude)
            put("speed_kmh", (speedMps * 3.6f).toDouble()); put("distance_km", distanceMeters / 1000.0)
            put("elapsed_seconds", elapsedSeconds()); put("recording", true)
            put("timestamp_utc", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date()))
        }
        cloudExecutor.execute {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 8000; readTimeout = 8000; doOutput = true
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                sendCloudStatus(if (code in 200..299) "Đã đồng bộ vị trí nền" else "Đồng bộ lỗi HTTP $code")
            } catch (e: Exception) { sendCloudStatus("Chưa đồng bộ được: ${e.message ?: "lỗi kết nối"}") }
            finally { conn?.disconnect() }
        }
    }

    private fun revokeRemoteSharesOnStop() {
        val prefs = getSharedPreferences("vutaride_cloud", MODE_PRIVATE)
        prefs.edit().putBoolean("share_enabled", false).apply()
        val endpoint = prefs.getString("endpoint", "")?.trim().orEmpty()
        val token = CloudTokenVault.read(this)
        val sid = sessionId
        if (!endpoint.startsWith("https://") || token.isBlank() || sid.isBlank()) {
            sendCloudStatus("Đã tắt chia sẻ trên thiết bị; chưa có đủ cấu hình để thu hồi trên máy chủ")
            return
        }
        val request = OneTimeWorkRequestBuilder<ShareRevokeWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("endpoint" to endpoint, "session_id" to sid))
            .build()
        WorkManager.getInstance(this).enqueueUniqueWork("vutaride_revoke_$sid", ExistingWorkPolicy.REPLACE, request)
        sendCloudStatus("Đã tắt chia sẻ trên thiết bị; đang xếp hàng thu hồi liên kết trên máy chủ")
    }

}
