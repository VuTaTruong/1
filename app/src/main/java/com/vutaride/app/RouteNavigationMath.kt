package com.vutaride.app

import org.osmdroid.util.GeoPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.abs

/** Small, Android-framework-independent geometry helpers for route guidance. */
data class UpcomingTurn(val routeIndex: Int, val direction: String, val distanceMeters: Int)

private const val EARTH_RADIUS_METERS = 6_371_008.8
private val compassLabels = listOf("Bắc", "Đông Bắc", "Đông", "Đông Nam", "Nam", "Tây Nam", "Tây", "Tây Bắc")

private fun GeoPoint.hasValidCoordinates(): Boolean =
    latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0

/** Great-circle distance in metres; returns +infinity for invalid coordinates. */
fun distanceBetween(a: GeoPoint, b: GeoPoint): Float {
    if (!a.hasValidCoordinates() || !b.hasValidCoordinates()) return Float.POSITIVE_INFINITY
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = (sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)).coerceIn(0.0, 1.0)
    return (2.0 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1.0 - h))).toFloat()
}

/** Initial bearing clockwise from true north, normalized to [0, 360). */
fun headingDegrees(a: GeoPoint, b: GeoPoint): Double {
    if (!a.hasValidCoordinates() || !b.hasValidCoordinates()) return Double.NaN
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

fun headingLabel(degrees: Double): String {
    if (!degrees.isFinite()) return "Không xác định"
    val normalized = ((degrees % 360.0) + 360.0) % 360.0
    return compassLabels[((normalized + 22.5) / 45.0).toInt() % compassLabels.size]
}

/** Result of projecting a GPS fix onto the nearest route segment. */
data class RouteSnap(
    val segmentIndex: Int,
    val fraction: Double,
    val snappedPoint: GeoPoint,
    val distanceMeters: Float,
    val distanceAlongRouteMeters: Double
)

private fun wrappedRadians(degrees: Double): Double {
    val radians = Math.toRadians(degrees)
    return ((radians + Math.PI) % (2.0 * Math.PI) + 2.0 * Math.PI) % (2.0 * Math.PI) - Math.PI
}

/**
 * Projects a GPS fix onto every valid route segment in a local tangent plane.
 * Longitude deltas are wrapped, so routes crossing the antimeridian remain stable.
 */
fun nearestRouteSnap(point: GeoPoint, route: List<GeoPoint>): RouteSnap? {
    if (!point.hasValidCoordinates() || route.size < 2) return null
    var best: RouteSnap? = null
    var distanceBeforeSegment = 0.0
    for (i in 0 until route.lastIndex) {
        val a = route[i]
        val b = route[i + 1]
        if (!a.hasValidCoordinates() || !b.hasValidCoordinates()) continue

        val meanLat = Math.toRadians((a.latitude + b.latitude + point.latitude) / 3.0)
        val scaleX = EARTH_RADIUS_METERS * cos(meanLat)
        val scaleY = EARTH_RADIUS_METERS
        val abX = wrappedRadians(b.longitude - a.longitude) * scaleX
        val abY = Math.toRadians(b.latitude - a.latitude) * scaleY
        val apX = wrappedRadians(point.longitude - a.longitude) * scaleX
        val apY = Math.toRadians(point.latitude - a.latitude) * scaleY
        val lengthSquared = abX * abX + abY * abY
        val fraction = if (lengthSquared <= 1e-9) 0.0 else
            ((apX * abX + apY * abY) / lengthSquared).coerceIn(0.0, 1.0)

        val snappedLat = a.latitude + (b.latitude - a.latitude) * fraction
        val lonDelta = Math.toDegrees(wrappedRadians(b.longitude - a.longitude))
        var snappedLon = a.longitude + lonDelta * fraction
        snappedLon = ((snappedLon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        val snapped = GeoPoint(snappedLat, snappedLon)
        val distance = distanceBetween(point, snapped)
        val segmentLength = distanceBetween(a, b).toDouble()
        if (distance.isFinite() && (best == null || distance < best.distanceMeters)) {
            best = RouteSnap(i, fraction, snapped, distance, distanceBeforeSegment + segmentLength * fraction)
        }
        distanceBeforeSegment += segmentLength
    }
    return best
}

/** Perpendicular distance to the route geometry, rather than distance to a sampled vertex. */
fun nearestRouteDistanceMeters(point: GeoPoint, route: List<GeoPoint>): Float =
    nearestRouteSnap(point, route)?.distanceMeters ?: Float.MAX_VALUE

/** Remaining distance along the route from the nearest projected GPS position. */
fun routeDistanceRemainingMeters(point: GeoPoint, route: List<GeoPoint>): Double {
    val snap = nearestRouteSnap(point, route) ?: return Double.NaN
    var total = 0.0
    for (i in 0 until route.lastIndex) {
        val a = route[i]
        val b = route[i + 1]
        if (a.hasValidCoordinates() && b.hasValidCoordinates()) {
            val segment = distanceBetween(a, b).toDouble()
            if (segment.isFinite()) total += segment
        }
    }
    return (total - snap.distanceAlongRouteMeters).coerceAtLeast(0.0)
}

/** Finds the first meaningful left/right bend ahead, within the existing 45-segment look-ahead. */
fun upcomingTurn(current: GeoPoint, route: List<GeoPoint>): UpcomingTurn? {
    if (!current.hasValidCoordinates() || route.size < 3) return null
    val snap = nearestRouteSnap(current, route) ?: return null
    val nearest = snap.segmentIndex
    val end = minOf(route.lastIndex - 1, nearest + 45)
    for (i in (nearest + 1)..end) {
        val incoming = headingDegrees(route[i - 1], route[i])
        val outgoing = headingDegrees(route[i], route[i + 1])
        if (!incoming.isFinite() || !outgoing.isFinite()) continue
        val delta = ((outgoing - incoming + 540.0) % 360.0) - 180.0
        if (abs(delta) >= 38.0) {
            val meters = distanceBetween(current, route[i])
            if (meters in 35f..600f) return UpcomingTurn(i, if (delta > 0.0) "phải" else "trái", meters.toInt())
        }
    }
    return null
}
