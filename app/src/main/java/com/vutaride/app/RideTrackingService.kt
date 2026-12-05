package com.vutaride.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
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

/** Durable GPS recorder with accuracy filtering, auto-pause and unfinished-ride recovery. */
class RideTrackingService : Service(), LocationListener {
    companion object {
        const val ACTION_START = "com.vutaride.app.START_RIDE"
        const val ACTION_STOP = "com.vutaride.app.STOP_RIDE"
        const val ACTION_PAUSE = "com.vutaride.app.PAUSE_RIDE"
        const val ACTION_RESUME = "com.vutaride.app.RESUME_RIDE"
        const val ACTION_LIVE_UPDATE = "com.vutaride.app.LIVE_UPDATE"
        const val ACTION_QUERY_STATE = "com.vutaride.app.QUERY_STATE"
        private const val CHANNEL_ID = "vutaride_tracking"
        private const val NOTIFICATION_ID = 4101
        private const val PREFS = "ride_recovery"
    }

    private lateinit var locationManager: LocationManager
    private var lastLocation: Location? = null
    private var distanceMeters = 0.0
    private var maxSpeed = 0f
    private var startedAt = 0L // elapsedRealtime anchor for the current boot
    private var elapsedBaseMs = 0L // active time accumulated before the current anchor
    private var paused = false
    private var autoPaused = false
    private var pausedAt = 0L
    private var pausedTotalMs = 0L
    private var lowSpeedSince = 0L
    private var resumeSamples = 0
    private var rideId = -1L
    private var sessionId = ""
    private var lastCloudSendElapsed = 0L
    private var lastGpsFixElapsed = 0L
    private var gpsLost = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cloudExecutor = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "VutaRide-CloudSync").apply { isDaemon = true } }
    private val gpsWatchdog = object : Runnable {
        override fun run() {
            if (startedAt == 0L || paused && !autoPaused) return
            if (SystemClock.elapsedRealtime() - lastGpsFixElapsed >= 20_000L && !gpsLost) {
                gpsLost = true
                notifyText("Mất tín hiệu GPS · đang chờ khôi phục")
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
        distanceMeters = 0.0; maxSpeed = 0f; elevationGain = 0.0; movingSeconds = 0L; gpxPath = null
        startedAt = SystemClock.elapsedRealtime()
        elapsedBaseMs = 0L
        paused = false; autoPaused = false; pausedAt = 0L; pausedTotalMs = 0L; lowSpeedSince = 0L; resumeSamples = 0
        rideId = rideDb.createRide(System.currentTimeMillis(), activityName ?: "Đạp xe")
        if (sessionId.isBlank()) sessionId = UUID.randomUUID().toString()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("session_id", sessionId).apply()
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
        paused = true; autoPaused = false; pausedAt = SystemClock.elapsedRealtime(); lastLocation = null
        try { locationManager.removeUpdates(this) } catch (_: Exception) { }
        saveRecoveryState(); broadcastState()
        notifyText("Đã tạm dừng · chờ tiếp tục")
    }

    private fun resumeRecording() {
        if (startedAt == 0L || !paused) return
        pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
        paused = false; autoPaused = false; pausedAt = 0L; lastLocation = null; lowSpeedSince = 0L; resumeSamples = 0
        requestGps(); saveRecoveryState(); broadcastState()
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
        })
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION_ID,
            notification(String.format(Locale.getDefault(), "%.2f km · %02d:%02d", distanceMeters / 1000, elapsed / 60, elapsed % 60)))
    }

    private fun enterAutoPause() {
        paused = true; autoPaused = true; pausedAt = SystemClock.elapsedRealtime(); resumeSamples = 0
        saveRecoveryState(); broadcastState(); notifyText("Tự tạm dừng · phát hiện đứng yên")
    }

    private fun exitAutoPause() {
        pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
        paused = false; autoPaused = false; pausedAt = 0L; resumeSamples = 0
        saveRecoveryState(); broadcastState(); notifyText("Đã tự tiếp tục ghi")
    }

    private fun stopRecording() {
        if (paused && pausedAt > 0L) pausedTotalMs += (SystemClock.elapsedRealtime() - pausedAt).coerceAtLeast(0L)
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
        })
        startedAt = 0L; elapsedBaseMs = 0L; lastLocation = null; rideId = -1L; sessionId = ""; paused = false; autoPaused = false; pausedAt = 0L; pausedTotalMs = 0L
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
            lastLocation?.let { putExtra("latitude", it.latitude); putExtra("longitude", it.longitude) }
        })
    }

    private fun saveRecoveryState() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putLong("ride_id", rideId).putString("session_id", sessionId)
            .putLong("started_elapsed", startedAt).putLong("elapsed_ms", elapsedMilliseconds())
            .putLong("elapsed_base_ms", elapsedBaseMs).putLong("saved_wall_time", System.currentTimeMillis())
            .putInt("boot_count", try { Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1) } catch (_: Exception) { -1 })
            .putLong("paused_total", pausedTotalMs)
            .putBoolean("paused", paused).putBoolean("auto_paused", autoPaused)
            .putFloat("distance_m", distanceMeters.toFloat()).putFloat("max_speed", maxSpeed)
            .putFloat("elevation_gain", elevationGain.toFloat()).putLong("moving_seconds", movingSeconds).apply()
    }
    private fun clearRecoveryState() { getSharedPreferences(PREFS, MODE_PRIVATE).edit().clear().apply() }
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
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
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
