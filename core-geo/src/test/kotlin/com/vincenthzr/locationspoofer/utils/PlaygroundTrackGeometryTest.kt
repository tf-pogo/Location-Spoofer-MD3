package com.vincenthzr.locationspoofer.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlaygroundTrackGeometryTest {

    @Test
    fun standard400mTrackHasClosedLoopAndAccuratePerimeter() {
        val spec = PlaygroundTrackSpec.standard400m(centerLat = 30.6586, centerLng = 104.0648)
        assertEquals(400.0, spec.lapDistanceM, 0.2)

        val points = PlaygroundTrackGeometry.generateTrackPoints(spec)
        assertEquals(PlaygroundTrackGeometry.DEFAULT_SAMPLE_COUNT + 1, points.size)
        assertEquals(points.first(), points.last())

        val path = RoutePath(points)
        assertTrue("Track must be detected as closed loop", path.isClosedLoop)
        assertEquals(400.0, path.totalDistance, 1.5)
    }

    @Test
    fun clockwiseAndCounterClockwiseShareStartPointWithOppositeBearings() {
        val spec = PlaygroundTrackSpec.standard400m(30.6586, 104.0648).copy(
            rotationDeg = 25.0,
            startFraction = 0.15
        )
        val ccw = PlaygroundTrackGeometry.generateTrackPoints(spec, clockwise = false)
        val cw = PlaygroundTrackGeometry.generateTrackPoints(spec, clockwise = true)

        assertEquals(ccw.first().lat, cw.first().lat, 1e-7)
        assertEquals(ccw.first().lng, cw.first().lng, 1e-7)

        val bearingCcw = GeoMath.bearing(ccw[0], ccw[1])
        val bearingCw = GeoMath.bearing(cw[0], cw[1])
        val diff = abs(bearingCcw - bearingCw).let { if (it > 180f) 360f - it else it }
        assertEquals(180f, diff, 8f)
    }

    @Test
    fun offsetCenterMovesTrackAccurately() {
        val base = PlaygroundTrackSpec.standard400m(30.6586, 104.0648)
        val shifted = PlaygroundTrackGeometry.offsetCenter(base, eastM = 10.0, northM = 0.0)
        val d = GeoMath.distance(
            CoordinateUtils.LatLng(base.centerLat, base.centerLng),
            CoordinateUtils.LatLng(shifted.centerLat, shifted.centerLng)
        )
        assertEquals(10.0, d, 0.1)
    }

    @Test
    fun routePathStopsAtExactIntegerAndFractionalLaps() {
        val spec = PlaygroundTrackSpec.standard400m(30.6586, 104.0648)
        val path = RoutePath(PlaygroundTrackGeometry.generateTrackPoints(spec))
        val lap = path.totalDistance

        // 5 圈目标：第 4.9 圈仍在运行
        val running = path.positionAt(lap * 4.9, stopAtDestination = false, targetDistanceM = lap * 5.0)
        assertFalse(running.arrived)

        // 5 圈目标到达：精确停在起/终点
        val done5 = path.positionAt(lap * 5.0, stopAtDestination = false, targetDistanceM = lap * 5.0)
        assertTrue(done5.arrived)
        val distToStart = GeoMath.distance(
            CoordinateUtils.LatLng(done5.lat, done5.lng),
            path.points.first()
        )
        assertTrue("Integer lap stop should land at start/finish line (dist=$distToStart)", distToStart < 1.0)

        // 2.5 圈目标到达：停在半圈对侧直道
        val done25 = path.positionAt(lap * 2.6, stopAtDestination = false, targetDistanceM = lap * 2.5)
        assertTrue(done25.arrived)
        val halfPos = path.positionAt(lap * 0.5, stopAtDestination = false)
        val distToHalf = GeoMath.distance(
            CoordinateUtils.LatLng(done25.lat, done25.lng),
            CoordinateUtils.LatLng(halfPos.lat, halfPos.lng)
        )
        assertTrue("2.5 lap stop should land at 0.5 lap point (dist=$distToHalf)", distToHalf < 0.5)
    }

    @Test
    fun nearestStartFractionSnapsTappedPointToClosestSide() {
        val spec = PlaygroundTrackSpec.standard400m(30.6586, 104.0648)
        // 点击西侧直道中点外侧 → 应吸附到西直道中点 (startFraction ≈ 0.5)
        val westTap = PlaygroundTrackGeometry.offsetCenter(spec, eastM = -50.0, northM = 0.0)
        val fracWest = PlaygroundTrackGeometry.nearestStartFraction(
            spec,
            CoordinateUtils.LatLng(westTap.centerLat, westTap.centerLng)
        )
        assertEquals(0.5, fracWest, 0.01)

        // 点击东侧直道中点外侧 → 应吸附到东直道中点 (startFraction ≈ 0.0 / 1.0)
        val eastTap = PlaygroundTrackGeometry.offsetCenter(spec, eastM = 50.0, northM = 0.0)
        val fracEast = PlaygroundTrackGeometry.nearestStartFraction(
            spec,
            CoordinateUtils.LatLng(eastTap.centerLat, eastTap.centerLng)
        )
        val distToZero = minOf(fracEast, 1.0 - fracEast)
        assertTrue("East tap should snap near 0.0 (got $fracEast)", distToZero < 0.01)
    }

    @Test
    fun scaleTrackScalesProportionallyWithinBounds() {
        val base = PlaygroundTrackSpec.standard400m(30.6586, 104.0648)
        val scaled = PlaygroundTrackGeometry.scaleTrack(base, 1.2)
        assertEquals(base.straightLengthM * 1.2, scaled.straightLengthM, 0.05)
        assertEquals(base.curveRadiusM * 1.2, scaled.curveRadiusM, 0.05)
    }
}
