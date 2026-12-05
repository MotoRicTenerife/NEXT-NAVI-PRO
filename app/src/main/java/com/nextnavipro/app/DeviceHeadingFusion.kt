package com.nextnavipro.app

/** Pure heading selection and circular-angle math; no UI or sensor lifecycle dependencies. */
internal data class HeadingDecision(val bearingDegrees: Float?, val source: String)

/**
 * Stateful GPS/compass controller.
 *
 * GPS course is authoritative only after a stable, accurate moving period. The
 * Rotation Vector remains the low-speed orientation reference. Hysteresis keeps
 * the source from oscillating around the speed threshold.
 */
internal class AdaptiveHeadingFusion {
    private enum class Mode { COMPASS, GPS }

    private var mode = Mode.COMPASS
    private var gpsEntrySinceMs: Long? = null
    private var gpsExitSinceMs: Long? = null

    fun select(
        nowElapsedMs: Long,
        gpsBearingDegrees: Float?,
        speedMetersPerSecond: Float?,
        gpsBearingAccuracyDegrees: Float?,
        gpsFixAgeMs: Long?,
        compassBearingDegrees: Float?,
        compassAccuracyLevel: Int
    ): HeadingDecision {
        val gps = gpsBearingDegrees?.takeIf { it.isFinite() }?.let(DeviceHeadingFusion::normalize)
        val speed = speedMetersPerSecond?.takeIf { it.isFinite() && it >= 0f } ?: 0f
        val gpsReliable = gps != null &&
            gpsBearingAccuracyDegrees != null &&
            gpsBearingAccuracyDegrees.isFinite() &&
            gpsBearingAccuracyDegrees <= MAX_GPS_BEARING_ACCURACY_DEGREES &&
            gpsFixAgeMs != null && gpsFixAgeMs in 0L..MAX_GPS_FIX_AGE_MS
        val compass = compassBearingDegrees?.takeIf { it.isFinite() }?.let(DeviceHeadingFusion::normalize)
        val compassReliable = compass != null && compassAccuracyLevel >= DeviceHeadingFusion.MIN_COMPASS_ACCURACY_LEVEL

        if (mode == Mode.COMPASS) {
            if (gpsReliable && speed >= GPS_ENTER_SPEED_MPS) {
                if (gpsEntrySinceMs == null) gpsEntrySinceMs = nowElapsedMs
                if (nowElapsedMs - (gpsEntrySinceMs ?: nowElapsedMs) >= GPS_ENTER_HOLD_MS) {
                    mode = Mode.GPS
                    gpsExitSinceMs = null
                }
            } else {
                gpsEntrySinceMs = null
            }
        } else {
            val shouldLeaveGps = !gpsReliable || speed < GPS_EXIT_SPEED_MPS
            if (shouldLeaveGps) {
                if (gpsExitSinceMs == null) gpsExitSinceMs = nowElapsedMs
                if (nowElapsedMs - (gpsExitSinceMs ?: nowElapsedMs) >= GPS_EXIT_HOLD_MS) {
                    mode = Mode.COMPASS
                    gpsEntrySinceMs = null
                }
            } else {
                gpsExitSinceMs = null
            }
        }

        if (mode == Mode.GPS && gpsReliable) {
            // Course over ground describes actual travel direction. Do not blend
            // phone orientation into it while moving steadily or cornering.
            return HeadingDecision(gps, "GPS")
        }

        if (compassReliable) {
            // In the transition band, blend only when both references agree.
            // A large disagreement is treated as a sensor/mounting ambiguity.
            if (gpsReliable && speed >= GPS_BLEND_MIN_SPEED_MPS && speed < GPS_ENTER_SPEED_MPS &&
                DeviceHeadingFusion.angularDistance(gps!!, compass!!) <= MAX_FUSION_DISAGREEMENT_DEGREES
            ) {
                val gpsWeight = ((speed - GPS_BLEND_MIN_SPEED_MPS) /
                    (GPS_ENTER_SPEED_MPS - GPS_BLEND_MIN_SPEED_MPS))
                    .coerceIn(MIN_TRANSITION_GPS_WEIGHT, MAX_TRANSITION_GPS_WEIGHT)
                return HeadingDecision(DeviceHeadingFusion.circularBlend(gps, compass, gpsWeight), "FUSION")
            }
            return HeadingDecision(compass, "COMPASS")
        }

        // If the compass is unavailable, expose a good GPS course rather than
        // inventing a heading. The caller retains its last rendered heading otherwise.
        return if (gpsReliable && speed >= GPS_BLEND_MIN_SPEED_MPS && speed < GPS_ENTER_SPEED_MPS) {
            HeadingDecision(gps, "GPS_PENDING")
        } else {
            HeadingDecision(null, "NONE")
        }
    }

    companion object {
        const val GPS_ENTER_SPEED_MPS = 3.0f
        const val GPS_EXIT_SPEED_MPS = 1.8f
        const val GPS_ENTER_HOLD_MS = 1_500L
        const val GPS_EXIT_HOLD_MS = 2_000L
        const val MAX_GPS_FIX_AGE_MS = 2_000L
        const val MAX_GPS_BEARING_ACCURACY_DEGREES = 20f
        const val MAX_FUSION_DISAGREEMENT_DEGREES = 35f
        private const val GPS_BLEND_MIN_SPEED_MPS = 1.5f
        private const val MIN_TRANSITION_GPS_WEIGHT = 0.15f
        private const val MAX_TRANSITION_GPS_WEIGHT = 0.45f
    }
}

/** Backwards-compatible circular math helpers used by marker rendering and tests. */
internal object DeviceHeadingFusion {
    const val MIN_COMPASS_ACCURACY_LEVEL = 2

    fun normalize(degrees: Float): Float {
        if (!degrees.isFinite()) return 0f
        return ((degrees % 360f) + 360f) % 360f
    }

    fun angularDistance(a: Float, b: Float): Float {
        val delta = ((normalize(a) - normalize(b) + 540f) % 360f) - 180f
        return kotlin.math.abs(delta)
    }

    fun circularBlend(gpsDegrees: Float, compassDegrees: Float, gpsWeight: Float): Float {
        val weight = gpsWeight.coerceIn(0f, 1f)
        val gpsRadians = Math.toRadians(normalize(gpsDegrees).toDouble())
        val compassRadians = Math.toRadians(normalize(compassDegrees).toDouble())
        val x = weight * kotlin.math.cos(gpsRadians) + (1.0 - weight) * kotlin.math.cos(compassRadians)
        val y = weight * kotlin.math.sin(gpsRadians) + (1.0 - weight) * kotlin.math.sin(compassRadians)
        return normalize(Math.toDegrees(kotlin.math.atan2(y, x)).toFloat())
    }

    /** Interpolate the shortest way around the 0/360-degree boundary. */
    fun interpolate(fromDegrees: Float, toDegrees: Float, fraction: Float): Float {
        val from = normalize(fromDegrees)
        val to = normalize(toDegrees)
        val delta = ((to - from + 540f) % 360f) - 180f
        return normalize(from + delta * fraction.coerceIn(0f, 1f))
    }
}
