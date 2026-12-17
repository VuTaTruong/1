package com.vutaride.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/** Local durable ride history. GPS samples are committed as they arrive, not only at ride end. */
class RideDatabase(context: Context) : SQLiteOpenHelper(context, "vutaride.db", null, 3) {
    init {
        // WAL improves reader/writer coexistence while a ride is being recorded.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }
    data class Ride(
        val id: Long, val name: String, val startedAt: Long, val endedAt: Long,
        val distanceM: Double, val movingSeconds: Long, val avgSpeedKmh: Double,
        val maxSpeedKmh: Double, val elevationGainM: Double, val calories: Int, val gpxPath: String?
    )

    data class TrackPoint(val latitude: Double, val longitude: Double, val altitude: Double?, val speedMps: Double, val timestamp: Long)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE rides (
            id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, started_at INTEGER NOT NULL,
            ended_at INTEGER NOT NULL DEFAULT 0, distance_m REAL NOT NULL DEFAULT 0,
            moving_seconds INTEGER NOT NULL DEFAULT 0, avg_speed_kmh REAL NOT NULL DEFAULT 0,
            max_speed_kmh REAL NOT NULL DEFAULT 0, elevation_gain_m REAL NOT NULL DEFAULT 0,
            calories INTEGER NOT NULL DEFAULT 0, gpx_path TEXT)""")
        db.execSQL("""CREATE TABLE track_points (
            id INTEGER PRIMARY KEY AUTOINCREMENT, ride_id INTEGER NOT NULL,
            latitude REAL NOT NULL, longitude REAL NOT NULL, altitude REAL,
            speed_mps REAL NOT NULL DEFAULT 0, accuracy REAL, timestamp INTEGER NOT NULL,
            FOREIGN KEY(ride_id) REFERENCES rides(id) ON DELETE CASCADE)""")
        db.execSQL("CREATE INDEX idx_points_ride ON track_points(ride_id, timestamp)")
        db.execSQL("CREATE INDEX idx_rides_started ON rides(started_at DESC)")
        createSyncOutbox(db)
    }

    private fun createSyncOutbox(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS sync_outbox (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            entity_type TEXT NOT NULL,
            entity_id INTEGER NOT NULL,
            operation TEXT NOT NULL,
            payload TEXT NOT NULL DEFAULT '',
            created_at INTEGER NOT NULL,
            attempts INTEGER NOT NULL DEFAULT 0,
            last_error TEXT
        )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sync_outbox_created ON sync_outbox(created_at, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Existing v1 ride and track data is retained; add an index for history queries.
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_rides_started ON rides(started_at DESC)")
        }
        if (oldVersion < 3) createSyncOutbox(db)
    }

    data class SyncOperation(
        val id: Long, val entityType: String, val entityId: Long,
        val operation: String, val payload: String, val createdAt: Long, val attempts: Int
    )

    private fun enqueueSync(db: SQLiteDatabase, entityType: String, entityId: Long, operation: String, payload: String = "") {
        db.insert("sync_outbox", null, ContentValues().apply {
            put("entity_type", entityType); put("entity_id", entityId); put("operation", operation)
            put("payload", payload); put("created_at", System.currentTimeMillis())
        })
    }

    @Synchronized fun getPendingSyncOperations(limit: Int = 100): List<SyncOperation> {
        val result = mutableListOf<SyncOperation>()
        readableDatabase.query("sync_outbox", null, null, null, null, null, "created_at ASC, id ASC", limit.coerceIn(1, 500).toString()).use { c ->
            while (c.moveToNext()) result += SyncOperation(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("entity_type")),
                c.getLong(c.getColumnIndexOrThrow("entity_id")), c.getString(c.getColumnIndexOrThrow("operation")),
                c.getString(c.getColumnIndexOrThrow("payload")), c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getInt(c.getColumnIndexOrThrow("attempts")))
        }
        return result
    }

    @Synchronized fun markSyncOperationComplete(id: Long) {
        writableDatabase.delete("sync_outbox", "id=?", arrayOf(id.toString()))
    }

    @Synchronized fun markSyncOperationFailed(id: Long, error: String?) {
        writableDatabase.execSQL("UPDATE sync_outbox SET attempts=attempts+1, last_error=? WHERE id=?",
            arrayOf(error?.take(500), id))
    }


    @Synchronized fun createRide(startedAt: Long, activityName: String = "Đạp xe"): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("rides", null, ContentValues().apply {
                put("name", activityName.trim().ifBlank { "Đạp xe" }.take(80)); put("started_at", startedAt)
            })
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
            return id
        } finally { db.endTransaction() }
    }

    /** Inserts cloud-restored rides without generating another sync-outbox event. */
    @Synchronized fun hasRide(startedAt: Long, name: String): Boolean {
        readableDatabase.query("rides", arrayOf("id"), "started_at=? AND name=?", arrayOf(startedAt.toString(), name), null, null, null, "1").use { return it.moveToFirst() }
    }

    @Synchronized fun importCloudRide(name: String, startedAt: Long, endedAt: Long, distanceM: Double,
        movingSeconds: Long, avgSpeedKmh: Double, maxSpeedKmh: Double, elevationGainM: Double, calories: Int): Long {
        return writableDatabase.insertOrThrow("rides", null, ContentValues().apply {
            put("name", name.take(80)); put("started_at", startedAt); put("ended_at", endedAt)
            put("distance_m", distanceM); put("moving_seconds", movingSeconds); put("avg_speed_kmh", avgSpeedKmh)
            put("max_speed_kmh", maxSpeedKmh); put("elevation_gain_m", elevationGainM); put("calories", calories)
        })
    }

    @Synchronized fun importCloudPoint(rideId: Long, lat: Double, lon: Double, altitude: Double?, speed: Double, time: Long) {
        writableDatabase.insert("track_points", null, ContentValues().apply {
            put("ride_id", rideId); put("latitude", lat); put("longitude", lon)
            if (altitude != null) put("altitude", altitude) else putNull("altitude")
            put("speed_mps", speed); put("timestamp", time)
        })
    }

    @Synchronized fun addPoint(rideId: Long, lat: Double, lon: Double, altitude: Double?, speed: Float, accuracy: Float?, time: Long) {
        writableDatabase.insert("track_points", null, ContentValues().apply {
            put("ride_id", rideId); put("latitude", lat); put("longitude", lon)
            if (altitude != null) put("altitude", altitude) else putNull("altitude")
            put("speed_mps", speed); if (accuracy != null) put("accuracy", accuracy) else putNull("accuracy")
            put("timestamp", time)
        })
    }

    @Synchronized fun finishRide(id: Long, endedAt: Long, distanceM: Double, movingSeconds: Long,
                                 avgSpeedKmh: Double, maxSpeedKmh: Double, elevationGainM: Double,
                                 calories: Int, gpxPath: String?) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("rides", ContentValues().apply {
                put("ended_at", endedAt); put("distance_m", distanceM); put("moving_seconds", movingSeconds)
                put("avg_speed_kmh", avgSpeedKmh); put("max_speed_kmh", maxSpeedKmh)
                put("elevation_gain_m", elevationGainM); put("calories", calories); put("gpx_path", gpxPath)
            }, "id=?", arrayOf(id.toString()))
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }


    @Synchronized fun getUnfinishedRide(): Ride? {
        readableDatabase.query("rides", null, "ended_at=0", null, null, null, "started_at DESC", "1").use { c ->
            if (!c.moveToFirst()) return null
            return Ride(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("name")),
                c.getLong(c.getColumnIndexOrThrow("started_at")), c.getLong(c.getColumnIndexOrThrow("ended_at")),
                c.getDouble(c.getColumnIndexOrThrow("distance_m")), c.getLong(c.getColumnIndexOrThrow("moving_seconds")),
                c.getDouble(c.getColumnIndexOrThrow("avg_speed_kmh")), c.getDouble(c.getColumnIndexOrThrow("max_speed_kmh")),
                c.getDouble(c.getColumnIndexOrThrow("elevation_gain_m")), c.getInt(c.getColumnIndexOrThrow("calories")),
                c.getString(c.getColumnIndexOrThrow("gpx_path")))
        }
    }

    @Synchronized fun getTrackLocations(rideId: Long): List<android.location.Location> {
        val result = mutableListOf<android.location.Location>()
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) {
                val loc = android.location.Location("vutaride-recovery")
                loc.latitude = c.getDouble(0); loc.longitude = c.getDouble(1)
                if (!c.isNull(2)) loc.altitude = c.getDouble(2)
                loc.speed = c.getDouble(3).toFloat(); loc.time = c.getLong(4)
                result += loc
            }
        }
        return result
    }

    @Synchronized fun listRides(): List<Ride> {
        val result = mutableListOf<Ride>()
        readableDatabase.query("rides", null, "ended_at>0", null, null, null, "started_at DESC").use { c ->
            while (c.moveToNext()) result += Ride(
                c.getLong(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("name")),
                c.getLong(c.getColumnIndexOrThrow("started_at")), c.getLong(c.getColumnIndexOrThrow("ended_at")),
                c.getDouble(c.getColumnIndexOrThrow("distance_m")), c.getLong(c.getColumnIndexOrThrow("moving_seconds")),
                c.getDouble(c.getColumnIndexOrThrow("avg_speed_kmh")), c.getDouble(c.getColumnIndexOrThrow("max_speed_kmh")),
                c.getDouble(c.getColumnIndexOrThrow("elevation_gain_m")), c.getInt(c.getColumnIndexOrThrow("calories")),
                c.getString(c.getColumnIndexOrThrow("gpx_path")))
        }
        return result
    }

    /** Streams persisted track points in timestamp order without materializing a long ride in RAM. */
    @Synchronized fun forEachTrackPoint(rideId: Long, visitor: (TrackPoint) -> Unit) {
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) visitor(TrackPoint(
                c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2),
                c.getDouble(3), c.getLong(4)
            ))
        }
    }

    @Synchronized fun getLastTrackPoint(rideId: Long): TrackPoint? {
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp DESC", "1").use { c ->
            if (!c.moveToFirst()) return null
            return TrackPoint(c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2), c.getDouble(3), c.getLong(4))
        }
    }

    @Synchronized fun getTrackPointCount(rideId: Long): Long {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM track_points WHERE ride_id=?", arrayOf(rideId.toString())).use { c ->
            return if (c.moveToFirst()) c.getLong(0) else 0L
        }
    }

    @Synchronized fun getTrackPoints(rideId: Long): List<TrackPoint> {
        val result = mutableListOf<TrackPoint>()
        readableDatabase.query("track_points", arrayOf("latitude", "longitude", "altitude", "speed_mps", "timestamp"),
            "ride_id=?", arrayOf(rideId.toString()), null, null, "timestamp ASC").use { c ->
            while (c.moveToNext()) result += TrackPoint(
                c.getDouble(0), c.getDouble(1), if (c.isNull(2)) null else c.getDouble(2),
                c.getDouble(3), c.getLong(4)
            )
        }
        return result
    }

    @Synchronized fun renameRide(id: Long, name: String) {
        val safeName = name.trim().take(80)
        if (safeName.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.update("rides", ContentValues().apply { put("name", safeName) }, "id=?", arrayOf(id.toString()))
            enqueueSync(db, "ride", id, "upsert")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun deleteRide(id: Long) {
        val db = writableDatabase
        var gpxPath: String? = null
        db.query("rides", arrayOf("gpx_path"), "id=?", arrayOf(id.toString()), null, null, null).use { c ->
            if (c.moveToFirst()) gpxPath = c.getString(0)
        }
        db.beginTransaction()
        try {
            enqueueSync(db, "ride", id, "delete")
            db.delete("track_points", "ride_id=?", arrayOf(id.toString()))
            db.delete("rides", "id=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        // Remove the exported GPX only after the database deletion succeeds.
        gpxPath?.takeIf { it.isNotBlank() }?.let { path ->
            try { File(path).delete() } catch (_: SecurityException) { }
        }
    }
}
