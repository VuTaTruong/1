package com.vutaride.app

import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

/** Conservative OSM traffic-alert parser. Missing or ambiguous tags are never presented as verified facts. */
 data class TrafficAlertPoint(
    val id: String,
    val kind: Kind,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val detail: String,
    val confidence: Confidence = Confidence.MAPPED
) {
    enum class Kind { SPEED_CAMERA, TRAFFIC_SIGN, HAZARD }
    enum class Confidence { MAPPED, INFERRED }
}

object TrafficAlertEngine {
    fun overpassQuery(lat: Double, lon: Double, radiusMeters: Int = 250): String {
        val r = radiusMeters.coerceIn(100, 500)
        return "[out:json][timeout:20];(node(around:$r,$lat,$lon)[\"highway\"=\"speed_camera\"];node(around:$r,$lat,$lon)[\"enforcement\"=\"maxspeed\"];node(around:$r,$lat,$lon)[\"traffic_sign\"];node(around:$r,$lat,$lon)[\"hazard\"];node(around:$r,$lat,$lon)[\"railway\"=\"level_crossing\"];node(around:$r,$lat,$lon)[\"highway\"=\"stop\"];node(around:$r,$lat,$lon)[\"highway\"=\"crossing\"];);out center tags;"
    }

    fun parse(json: String): List<TrafficAlertPoint> {
        val elements = JSONObject(json).optJSONArray("elements") ?: JSONArray()
        val result = ArrayList<TrafficAlertPoint>()
        for (i in 0 until elements.length()) {
            val e = elements.optJSONObject(i) ?: continue
            val tags = e.optJSONObject("tags") ?: continue
            val lat = e.optDouble("lat", e.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN)
            val lon = e.optDouble("lon", e.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN)
            if (!lat.isFinite() || !lon.isFinite()) continue
            val highway = tags.optString("highway", "")
            val enforcement = tags.optString("enforcement", "")
            val hazard = tags.optString("hazard", "")
            val railway = tags.optString("railway", "")
            val sign = tags.optString("traffic_sign", "")
            val id = "${e.optString("type", "node")}/${e.optLong("id", i.toLong())}"
            val name = tags.optString("name", "").takeIf { it.isNotBlank() }
            when {
                highway == "speed_camera" || enforcement == "maxspeed" -> result += TrafficAlertPoint(id, TrafficAlertPoint.Kind.SPEED_CAMERA, "Camera giám sát tốc độ", lat, lon, name ?: "Vị trí được gắn thẻ trên OpenStreetMap")
                hazard.isNotBlank() || railway == "level_crossing" -> result += TrafficAlertPoint(id, TrafficAlertPoint.Kind.HAZARD, "Cảnh báo nguy hiểm", lat, lon, name ?: hazard.ifBlank { "Giao cắt đường sắt" })
                sign.isNotBlank() || highway == "stop" || highway == "crossing" -> result += TrafficAlertPoint(id, TrafficAlertPoint.Kind.TRAFFIC_SIGN, "Biển báo / điểm giao thông", lat, lon, name ?: sign.ifBlank { highway })
            }
        }
        return result
    }

    fun distanceMeters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val earth = 6371000.0
        val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val x = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).pow(2)
        return earth * 2 * atan2(sqrt(x), sqrt(1 - x))
    }
}
