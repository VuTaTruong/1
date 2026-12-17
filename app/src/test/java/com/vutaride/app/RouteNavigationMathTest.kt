package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.osmdroid.util.GeoPoint

class RouteNavigationMathTest {
    @Test fun calculatesCardinalHeadingsAndLabels() {
        val origin = GeoPoint(0.0, 0.0)
        assertEquals(90.0, headingDegrees(origin, GeoPoint(0.0, 1.0)), 0.01)
        assertEquals(0.0, headingDegrees(origin, GeoPoint(1.0, 0.0)), 0.01)
        assertEquals("Bắc", headingLabel(360.0))
        assertEquals("Tây", headingLabel(-90.0))
        assertEquals("Không xác định", headingLabel(Double.NaN))
    }

    @Test fun computesGreatCircleDistance() {
        val distance = distanceBetween(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))
        assertEquals(111_195.0, distance.toDouble(), 150.0)
        assertTrue(distanceBetween(GeoPoint(0.0, 179.9), GeoPoint(0.0, -179.9)) < 23_000f)
    }

    @Test fun detectsLeftTurnAhead() {
        val route = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.001), GeoPoint(0.001, 0.001))
        val turn = upcomingTurn(GeoPoint(0.0, 0.0001), route)
        assertNotNull(turn)
        assertEquals("trái", turn!!.direction)
        assertEquals(1, turn.routeIndex)
        assertTrue(turn.distanceMeters in 35..350)
    }

    @Test fun ignoresStraightAndTooShortRoutes() {
        val straight = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.001), GeoPoint(0.0, 0.002))
        assertNull(upcomingTurn(GeoPoint(0.0, 0.0001), straight))
        assertNull(upcomingTurn(GeoPoint(0.0, 0.0), straight.take(2)))
    }

    @Test fun snapsToSegmentInsteadOfNearestSampledVertex() {
        val route = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01))
        val snap = nearestRouteSnap(GeoPoint(0.001, 0.005), route)
        assertNotNull(snap)
        assertEquals(0, snap!!.segmentIndex)
        assertEquals(0.5, snap.fraction, 0.01)
        assertEquals(0.0, snap.snappedPoint.latitude, 1e-6)
        assertTrue(snap.distanceMeters in 110f..112f)
        assertTrue(nearestRouteDistanceMeters(GeoPoint(0.001, 0.005), route) < 112f)
    }

    @Test fun calculatesRemainingDistanceAlongRouteFromProjectedPosition() {
        val route = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01), GeoPoint(0.0, 0.02))
        val remaining = routeDistanceRemainingMeters(GeoPoint(0.001, 0.01), route)
        assertEquals(1_111.95, remaining, 5.0)
        assertTrue(routeDistanceRemainingMeters(GeoPoint(0.0, 0.03), route) == 0.0)
        assertTrue(routeDistanceRemainingMeters(GeoPoint(0.0, 0.0), emptyList()).isNaN())
    }

    @Test fun snapsAcrossAntimeridian() {
        val route = listOf(GeoPoint(0.0, 179.9), GeoPoint(0.0, -179.9))
        val snap = nearestRouteSnap(GeoPoint(0.001, 180.0), route)
        assertNotNull(snap)
        assertTrue(snap!!.distanceMeters in 110f..112f)
        assertEquals(0.5, snap.fraction, 0.02)
    }

    @Test fun returnsNullWhenNoValidRouteSegmentExists() {
        val route = listOf(GeoPoint(95.0, 0.0), GeoPoint(96.0, 1.0))
        assertNull(nearestRouteSnap(GeoPoint(0.0, 0.0), route))
    }

    @Test fun handlesEmptyAndInvalidRouteCoordinates() {
        assertEquals(Float.MAX_VALUE, nearestRouteDistanceMeters(GeoPoint(0.0, 0.0), emptyList()))
        assertFalse(distanceBetween(GeoPoint(95.0, 0.0), GeoPoint(0.0, 0.0)).isFinite())
        assertNull(upcomingTurn(GeoPoint(0.0, 0.0), listOf(GeoPoint(95.0, 0.0), GeoPoint(96.0, 0.0), GeoPoint(97.0, 0.0))))
    }
}
