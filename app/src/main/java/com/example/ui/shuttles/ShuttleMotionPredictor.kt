package com.example.ui.shuttles

import android.os.SystemClock
import com.example.data.model.RoutePoint
import com.example.data.model.Shuttle
import com.example.data.model.ShuttleWithDistance
import org.osmdroid.util.GeoPoint
import kotlin.math.abs
import kotlin.math.exp

/**
 * Ride-hailing / game-engine style dead-reckoning & smooth reconciliation engine built on
 * osmdroid's pre-written geodetic primitives ([GeoPoint.bearingTo], [GeoPoint.destinationPoint],
 * and [GeoPoint.distanceToAsDouble]).
 *
 * Instead of teleporting markers between sparse RTDB pings:
 * 1. Estimates velocity (from RTDB speed or observed displacement/dt) and heading (bearing).
 * 2. Extrapolates active shuttles smoothly forward along their heading—or along the known
 *    NUST H-12 route polyline when near the road—between updates, with confidence decay so
 *    stale telemetry never drifts off campus.
 * 3. Smoothly reconciles rendered marker coordinates toward the predicted target using
 *    exponential damping so every incoming GPS correction glides seamlessly without jumps.
 */
internal class ShuttleMotionPredictor {

    private data class TrackState(
        var renderedPos: GeoPoint,
        var lastFixPos: GeoPoint,
        var lastFixElapsedMs: Long,
        var bearingDeg: Double,
        var hasValidBearing: Boolean,
        var speedMps: Double,
        var isActive: Boolean,
        var routeGeoPoints: List<GeoPoint>
    )

    private val tracks = mutableMapOf<String, TrackState>()

    /**
     * Ingests a fresh snapshot of shuttles from Firebase RTDB and updates velocity, bearing,
     * and anchor points without snapping rendered marker positions.
     */
    fun onTelemetryUpdate(
        shuttles: List<ShuttleWithDistance>,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ) {
        val activeIds = HashSet<String>(shuttles.size)

        shuttles.forEach { entry ->
            val shuttle = entry.shuttle
            activeIds.add(shuttle.id)
            val newFix = GeoPoint(shuttle.latitude, shuttle.longitude)
            val routeGeo = shuttle.routePath.toGeoPoints()
            val reportedSpeedMps = shuttle.speedKmh
                ?.takeIf { it.isFinite() && it >= 0.0 }
                ?.div(3.6)

            val existing = tracks[shuttle.id]
            if (existing == null) {
                val initialBearing = inferInitialRouteBearing(newFix, routeGeo)
                tracks[shuttle.id] = TrackState(
                    renderedPos = newFix,
                    lastFixPos = newFix,
                    lastFixElapsedMs = nowElapsedMs,
                    bearingDeg = initialBearing ?: 0.0,
                    hasValidBearing = initialBearing != null,
                    speedMps = clampCampusSpeed(reportedSpeedMps ?: 0.0),
                    isActive = shuttle.isActive,
                    routeGeoPoints = routeGeo
                )
            } else {
                val movedMeters = existing.lastFixPos.distanceToAsDouble(newFix)
                val dtSec = ((nowElapsedMs - existing.lastFixElapsedMs).coerceAtLeast(100L)) / 1000.0

                existing.isActive = shuttle.isActive
                if (routeGeo.size >= 2) {
                    existing.routeGeoPoints = routeGeo
                }

                if (movedMeters >= MIN_FIX_DISPLACEMENT_METERS) {
                    // Use osmdroid's built-in geodetic forward azimuth between GPS fixes
                    val newBearing = existing.lastFixPos.bearingTo(newFix)
                    existing.bearingDeg = if (existing.hasValidBearing) {
                        blendBearingDegrees(existing.bearingDeg, newBearing, 0.72)
                    } else {
                        newBearing
                    }
                    existing.hasValidBearing = true

                    val empiricalSpeedMps = (movedMeters / dtSec).coerceIn(0.0, MAX_CAMPUS_SPEED_MPS)
                    val blendedSpeed = when {
                        reportedSpeedMps != null && reportedSpeedMps >= 0.8 ->
                            reportedSpeedMps * 0.65 + empiricalSpeedMps * 0.35
                        else -> empiricalSpeedMps
                    }
                    existing.speedMps = if (existing.speedMps > 0.2) {
                        existing.speedMps * 0.35 + clampCampusSpeed(blendedSpeed) * 0.65
                    } else {
                        clampCampusSpeed(blendedSpeed)
                    }

                    existing.lastFixPos = newFix
                    existing.lastFixElapsedMs = nowElapsedMs

                    // Snap rendered position only on huge teleports (e.g. cold start / reconnect)
                    if (existing.renderedPos.distanceToAsDouble(newFix) > TELEPORT_SNAP_METERS) {
                        existing.renderedPos = newFix
                    }
                } else {
                    // Same coordinate ping: refresh speed if explicitly reported, otherwise keep easing
                    if (!shuttle.isActive) {
                        existing.speedMps = 0.0
                    } else if (reportedSpeedMps != null) {
                        existing.speedMps = clampCampusSpeed(reportedSpeedMps)
                    }
                }
            }
        }

        // Remove stale shuttles no longer present in RTDB
        tracks.keys.retainAll(activeIds)
    }

    /**
     * Advances all tracked shuttles by [dtSeconds] and returns true if any shuttle position moved
     * noticeably (so the MapView knows whether to invalidate this frame).
     */
    fun step(
        dtSeconds: Double,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        if (tracks.isEmpty()) return false
        val clampedDt = dtSeconds.coerceIn(0.001, 0.1)
        var anyChanged = false

        tracks.values.forEach { state ->
            val targetPos = computePredictedTarget(state, nowElapsedMs)
            val gapMeters = state.renderedPos.distanceToAsDouble(targetPos)

            if (gapMeters > TELEPORT_SNAP_METERS) {
                state.renderedPos = targetPos
                anyChanged = true
            } else if (gapMeters > SETTLE_THRESHOLD_METERS) {
                // Smooth exponential reconciliation (classic game-engine / cab-tracker smoothing)
                val alpha = 1.0 - exp(-CONVERGENCE_RATE * clampedDt)
                val bearingToTarget = state.renderedPos.bearingTo(targetPos)
                val stepMeters = gapMeters * alpha
                state.renderedPos = state.renderedPos.destinationPoint(stepMeters, bearingToTarget)
                anyChanged = true
            }
        }
        return anyChanged
    }

    fun getRenderedPosition(shuttleId: String, fallbackLat: Double, fallbackLng: Double): GeoPoint {
        return tracks[shuttleId]?.renderedPos ?: GeoPoint(fallbackLat, fallbackLng)
    }

    fun hasActiveAnimation(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean {
        return tracks.values.any { state ->
            val ageSec = (nowElapsedMs - state.lastFixElapsedMs) / 1000.0
            val predicting = state.isActive && state.speedMps >= MIN_PREDICT_SPEED_MPS && ageSec < MAX_EXTRAPOLATION_SEC
            val reconciling = state.renderedPos.distanceToAsDouble(state.lastFixPos) > SETTLE_THRESHOLD_METERS
            predicting || reconciling
        }
    }

    private fun computePredictedTarget(state: TrackState, nowElapsedMs: Long): GeoPoint {
        if (!state.isActive || !state.hasValidBearing || state.speedMps < MIN_PREDICT_SPEED_MPS) {
            return state.lastFixPos
        }

        val ageSec = ((nowElapsedMs - state.lastFixElapsedMs).coerceAtLeast(0L)) / 1000.0
        if (ageSec <= 0.02) return state.lastFixPos

        // Confidence-decayed effective time so a shuttle smoothly slows to a stop if telemetry stalls
        val effectiveSec = integrateDecayedTime(ageSec)
        val predictedDistMeters = (state.speedMps * effectiveSec).coerceAtMost(MAX_PREDICTION_DISTANCE_METERS)
        if (predictedDistMeters < 0.2) return state.lastFixPos

        // Prefer advancing along NUST's known H-12 road route polyline when the bus is on route
        if (state.routeGeoPoints.size >= 2) {
            val routeProjected = advanceAlongRoutePolyline(
                origin = state.lastFixPos,
                headingDeg = state.bearingDeg,
                distanceMeters = predictedDistMeters,
                route = state.routeGeoPoints
            )
            if (routeProjected != null) {
                return routeProjected
            }
        }

        // Standard geodetic dead-reckoning fallback via osmdroid's GeoPoint.destinationPoint
        return state.lastFixPos.destinationPoint(predictedDistMeters, state.bearingDeg)
    }

    /**
     * Smoothly integrates velocity over [ageSec]:
     * - Full speed for the first [FULL_CONFIDENCE_SEC] seconds
     * - Linearly decelerates to 0 by [MAX_EXTRAPOLATION_SEC] seconds
     */
    private fun integrateDecayedTime(ageSec: Double): Double {
        if (ageSec <= FULL_CONFIDENCE_SEC) return ageSec
        val clamped = ageSec.coerceAtMost(MAX_EXTRAPOLATION_SEC)
        val decaySpan = MAX_EXTRAPOLATION_SEC - FULL_CONFIDENCE_SEC
        val tOver = clamped - FULL_CONFIDENCE_SEC
        // Integral of (1 - u/decaySpan) from 0..tOver
        return FULL_CONFIDENCE_SEC + tOver - (tOver * tOver) / (2.0 * decaySpan)
    }

    /**
     * Projects [origin] forward by [distanceMeters] along the closest road segment of [route]
     * that aligns with [headingDeg], so shuttles curve smoothly around H-12 campus roads.
     */
    private fun advanceAlongRoutePolyline(
        origin: GeoPoint,
        headingDeg: Double,
        distanceMeters: Double,
        route: List<GeoPoint>
    ): GeoPoint? {
        var bestIdx = -1
        var bestDist = Double.MAX_VALUE
        for (i in route.indices) {
            val d = origin.distanceToAsDouble(route[i])
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        if (bestIdx < 0 || bestDist > MAX_ROUTE_SNAP_METERS) return null

        // Decide whether the shuttle is travelling forward (+1) or backward (-1) along the route array
        val forwardDiff = if (bestIdx < route.lastIndex) {
            angularDiffDegrees(headingDeg, route[bestIdx].bearingTo(route[bestIdx + 1]))
        } else 180.0
        val backwardDiff = if (bestIdx > 0) {
            angularDiffDegrees(headingDeg, route[bestIdx].bearingTo(route[bestIdx - 1]))
        } else 180.0

        val stepDir = when {
            forwardDiff <= backwardDiff && forwardDiff <= MAX_HEADING_MISMATCH_DEG -> 1
            backwardDiff < forwardDiff && backwardDiff <= MAX_HEADING_MISMATCH_DEG -> -1
            else -> return null
        }

        // Start from origin, head toward the next waypoint along the chosen direction, and walk segments
        var current = origin
        var nextIdx = bestIdx + stepDir
        var remaining = distanceMeters

        while (remaining > 0.1 && nextIdx in route.indices) {
            val nextPt = route[nextIdx]
            val segLen = current.distanceToAsDouble(nextPt)
            if (segLen < 0.5) {
                nextIdx += stepDir
                continue
            }
            if (remaining <= segLen) {
                return current.destinationPoint(remaining, current.bearingTo(nextPt))
            }
            remaining -= segLen
            current = nextPt
            nextIdx += stepDir
        }

        return current
    }

    private fun inferInitialRouteBearing(pos: GeoPoint, route: List<GeoPoint>): Double? {
        if (route.size < 2) return null
        var bestIdx = -1
        var bestDist = Double.MAX_VALUE
        for (i in route.indices) {
            val d = pos.distanceToAsDouble(route[i])
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        if (bestIdx < 0 || bestDist > MAX_ROUTE_SNAP_METERS) return null
        val nextIdx = if (bestIdx < route.lastIndex) bestIdx + 1 else bestIdx - 1
        return route[bestIdx].bearingTo(route[nextIdx])
    }

    private fun List<RoutePoint>.toGeoPoints(): List<GeoPoint> =
        map { GeoPoint(it.latitude, it.longitude) }

    private fun clampCampusSpeed(speedMps: Double): Double =
        speedMps.coerceIn(0.0, MAX_CAMPUS_SPEED_MPS)

    private fun angularDiffDegrees(a: Double, b: Double): Double {
        val diff = ((b - a + 540.0) % 360.0) - 180.0
        return abs(diff)
    }

    private fun blendBearingDegrees(current: Double, target: Double, weight: Double): Double {
        val diff = ((target - current + 540.0) % 360.0) - 180.0
        return (current + diff * weight + 360.0) % 360.0
    }

    companion object {
        private const val MIN_FIX_DISPLACEMENT_METERS = 2.0
        private const val MIN_PREDICT_SPEED_MPS = 0.6
        private const val MAX_CAMPUS_SPEED_MPS = 14.0 // ~50 km/h campus safety cap
        private const val FULL_CONFIDENCE_SEC = 5.5
        private const val MAX_EXTRAPOLATION_SEC = 14.0
        private const val MAX_PREDICTION_DISTANCE_METERS = 110.0
        private const val TELEPORT_SNAP_METERS = 260.0
        private const val SETTLE_THRESHOLD_METERS = 0.25
        private const val CONVERGENCE_RATE = 4.2
        private const val MAX_ROUTE_SNAP_METERS = 50.0
        private const val MAX_HEADING_MISMATCH_DEG = 75.0
    }
}
