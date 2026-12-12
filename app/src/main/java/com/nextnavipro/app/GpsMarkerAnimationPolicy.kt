package com.nextnavipro.app

/** Display-only marker animation timing and retargeting math. */
internal object GpsMarkerAnimationPolicy {
    private const val MIN_CORRECTION_ANIMATION_MS = 100L
    private const val MAX_CORRECTION_ANIMATION_MS = 1_000L
    private const val MAX_FIX_GAP_MS = 2_500L
    private const val MAX_PREDICTION_ANIMATION_MS = 1_000L

    data class Position(val latitude: Double, val longitude: Double, val bearingDegrees: Float?)
    data class Segment(val start: Position, val target: Position, val startElapsedMs: Long, val durationMs: Long)

    fun durationMillis(elapsedBetweenFixesMs: Long, predictionHorizonMs: Long? = null): Long? {
        if (elapsedBetweenFixesMs <= 0L || elapsedBetweenFixesMs > MAX_FIX_GAP_MS) return null
        if (predictionHorizonMs != null) {
            if (predictionHorizonMs !in 200L..MAX_PREDICTION_ANIMATION_MS) return null
            return predictionHorizonMs
        }
        return (elapsedBetweenFixesMs * 0.9f).toLong()
            .coerceIn(MIN_CORRECTION_ANIMATION_MS, MAX_CORRECTION_ANIMATION_MS)
    }

    fun positionAt(segment: Segment, elapsedRealtimeMs: Long): Position {
        val duration = segment.durationMs.coerceAtLeast(1L)
        val elapsed = (elapsedRealtimeMs - segment.startElapsedMs).coerceAtLeast(0L)
        val fraction = (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        val startBearing = segment.start.bearingDegrees
        val targetBearing = segment.target.bearingDegrees
        val bearing = when {
            startBearing == null -> targetBearing
            targetBearing == null -> startBearing
            else -> {
                val delta = ((targetBearing - startBearing + 540f) % 360f) - 180f
                (startBearing + delta * fraction + 360f) % 360f
            }
        }
        return Position(
            segment.start.latitude + (segment.target.latitude - segment.start.latitude) * fraction,
            segment.start.longitude + (segment.target.longitude - segment.start.longitude) * fraction,
            bearing
        )
    }

    fun isComplete(segment: Segment, elapsedRealtimeMs: Long): Boolean =
        elapsedRealtimeMs - segment.startElapsedMs >= segment.durationMs
}
