package com.vutaride.app

import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import kotlin.math.*

/** OpenStreetMap fuel-station discovery. OSM tags are community supplied and may be incomplete. */
data class FuelStation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val brand: String?,
    val hasPetrol: Boolean?,
    val hasDiesel: Boolean?,
    val openingHours: String?,
    val distanceFromUserKm: Double = Double.NaN,
    val distanceFromRouteMeters: Double = Double.NaN,
    val routeProgressKm: Double = Double.NaN
) {
    val fuelDescription: String
        get() = when {
            hasPetrol == true && hasDiesel == true -> "Có xăng và dầu diesel (theo OSM)"
            hasPetrol == true -> "Có xăng (theo OSM)"
            hasDiesel == true -> "Có dầu diesel (theo OSM)"
            hasPetrol == false && hasDiesel == false -> "Chưa có thông tin loại nhiên liệu"
            else -> "Chưa rõ loại nhiên liệu trên bản đồ"
        }
}

enum class FuelStationFilter(val label: String) { ALL("Tất cả"), PETROL("Xăng"), DIESEL("Dầu diesel") }

object FuelStationEngine {
    private const val ROUTE_SAMPLE_SPACING_METERS = 4500.0
    private const val ROUTE_SEARCH_RADIUS_METERS = 1800
    private const val NEARBY_SEARCH_RADIUS_METERS = 6000

    /** Query a bounded corridor around a route, or a 6 km radius around the current fix. */
    fun overpassQuery(current: GeoPoint, route: List<GeoPoint>): String {
        val centers = if (route.size > 1) sampleRoute(route) else listOf(current)
        val radius = if (route.size > 1) ROUTE_SEARCH_RADIUS_METERS else NEARBY_SEARCH_RADIUS_METERS
        val clauses = centers.joinToString(";") { p ->
            "nwr(around:$radius,${p.latitude},${p.longitude})[\"amenity\"=\"fuel\"]"
        }
        return "[out:json][timeout:25];($clauses;);out center tags;"
    }

    private fun sampleRoute(route: List<GeoPoint>): List<GeoPoint> {
        if (route.size <= 2) return route
        val result = ArrayList<GeoPoint>()
        result += route.first()
        var accumulated = 0.0
        var nextAt = ROUTE_SAMPLE_SPACING_METERS
        for (i in 1 until route.size) {
            accumulated += distanceMeters(route[i - 1], route[i])
            if (accumulated >= nextAt) {
                result += route[i]
                nextAt = accumulated + ROUTE_SAMPLE_SPACING_METERS
            }
        }
        if (result.last() != route.last()) result += route.last()
        // Bound public Overpass load and request size on very long routes.
        if (result.size <= 20) return result
        return (0..19).map { index -> result[(index * (result.lastIndex) / 19)] }.distinct()
    }

    fun parse(json: String): List<FuelStation> {
        val elements = JSONObject(json).optJSONArray("elements") ?: JSONArray()
        val result = LinkedHashMap<String, FuelStation>()
        for (i in 0 until elements.length()) {
            val element = elements.optJSONObject(i) ?: continue
            val tags = element.optJSONObject("tags") ?: continue
            if (tags.optString("amenity") != "fuel") continue
            val center = element.optJSONObject("center")
            val lat = element.optDouble("lat", center?.optDouble("lat", Double.NaN) ?: Double.NaN)
            val lon = element.optDouble("lon", center?.optDouble("lon", Double.NaN) ?: Double.NaN)
            if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            val diesel = tagBoolean(tags, listOf("fuel:diesel", "fuel:diesel_b7", "fuel:diesel_b10"))
            val petrol = tagBoolean(tags, listOf("fuel:petrol", "fuel:gasoline", "fuel:octane_92", "fuel:octane_95", "fuel:octane_98"))
            val id = "${element.optString("type", "node")}/${element.optLong("id", i.toLong())}"
            val name = tags.optString("name").takeIf { it.isNotBlank() }
                ?: tags.optString("brand").takeIf { it.isNotBlank() }
                ?: "Trạm nhiên liệu không có tên"
            result[id] = FuelStation(
                id = id,
                name = name,
                latitude = lat,
                longitude = lon,
                brand = tags.optString("brand").takeIf { it.isNotBlank() },
                hasPetrol = petrol,
                hasDiesel = diesel,
                openingHours = tags.optString("opening_hours").takeIf { it.isNotBlank() }
            )
        }
        return result.values.toList()
    }

    /** Route distances are geometric estimates, not turn-by-turn road distances. */
    fun rank(stations: List<FuelStation>, current: GeoPoint, route: List<GeoPoint>): List<FuelStation> {
        val cumulative = DoubleArray(route.size)
        for (i in 1 until route.size) cumulative[i] = cumulative[i - 1] + distanceMeters(route[i - 1], route[i])
        val currentRouteIndex = if (route.size > 1) route.indices.minByOrNull { i -> distanceMeters(current.latitude, current.longitude, route[i].latitude, route[i].longitude) } ?: 0 else 0
        val currentProgressMeters = cumulative.getOrElse(currentRouteIndex) { 0.0 }
        return stations.map { station ->
            val fromUser = distanceMeters(current.latitude, current.longitude, station.latitude, station.longitude) / 1000.0
            if (route.size < 2) station.copy(distanceFromUserKm = fromUser)
            else {
                var nearestIndex = 0
                var nearestDistance = Double.MAX_VALUE
                for (i in route.indices) {
                    val d = distanceMeters(station.latitude, station.longitude, route[i].latitude, route[i].longitude)
                    if (d < nearestDistance) { nearestDistance = d; nearestIndex = i }
                }
                station.copy(
                    distanceFromUserKm = fromUser,
                    distanceFromRouteMeters = nearestDistance,
                    routeProgressKm = (cumulative[nearestIndex] - currentProgressMeters) / 1000.0
                )
            }
        }.sortedWith(
            compareBy<FuelStation> {
                if (route.size > 1 && it.distanceFromRouteMeters <= 1200.0 && it.routeProgressKm >= -0.5) 0
                else if (route.size > 1 && it.distanceFromRouteMeters <= 1200.0) 1 else 2
            }.thenBy {
                if (route.size > 1 && it.distanceFromRouteMeters <= 1200.0) abs(it.routeProgressKm) else it.distanceFromUserKm
            }.thenBy { it.distanceFromUserKm }
        )
    }

    fun filter(stations: List<FuelStation>, filter: FuelStationFilter): List<FuelStation> = when (filter) {
        FuelStationFilter.ALL -> stations
        FuelStationFilter.PETROL -> stations.filter { it.hasPetrol == true || (it.hasPetrol == null && it.hasDiesel == null) }
        FuelStationFilter.DIESEL -> stations.filter { it.hasDiesel == true || (it.hasPetrol == null && it.hasDiesel == null) }
    }

    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double = distanceMeters(a.latitude, a.longitude, b.latitude, b.longitude)

    private fun distanceMeters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val earth = 6371000.0
        val dLat = Math.toRadians(bLat - aLat)
        val dLon = Math.toRadians(bLon - aLon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).pow(2)
        val safeH = h.coerceIn(0.0, 1.0)
        return earth * 2.0 * atan2(sqrt(safeH), sqrt(1.0 - safeH))
    }

    private fun tagBoolean(tags: JSONObject, keys: List<String>): Boolean? {
        var sawNo = false
        for (key in keys) {
            if (!tags.has(key)) continue
            when (tags.optString(key).lowercase()) {
                "yes", "true", "1" -> return true
                "no", "false", "0" -> sawNo = true
            }
        }
        return if (sawNo) false else null
    }
}
