package com.nextnavipro.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GpsMarkerAnimationPolicyTest {
    @Test fun reliablePredictionUsesItsFullMotionHorizon() {
        assertEquals(1_000L, GpsMarkerAnimationPolicy.durationMillis(1_000L, 1_000L))
        assertEquals(500L, GpsMarkerAnimationPolicy.durationMillis(500L, 500L))
    }

    @Test fun correctionAnimationFollowsMostOfTheGpsFixInterval() {
        assertEquals(225L, GpsMarkerAnimationPolicy.durationMillis(250L))
        assertEquals(450L, GpsMarkerAnimationPolicy.durationMillis(500L))
        assertEquals(900L, GpsMarkerAnimationPolicy.durationMillis(1_000L))
        assertEquals(1_000L, GpsMarkerAnimationPolicy.durationMillis(2_500L))
        assertEquals(100L, GpsMarkerAnimationPolicy.durationMillis(80L))
        assertEquals(108L, GpsMarkerAnimationPolicy.durationMillis(120L))
    }

    @Test fun invalidOrStaleIntervalsDoNotInventAnInterpolatedJourney() {
        assertNull(GpsMarkerAnimationPolicy.durationMillis(0L))
        assertNull(GpsMarkerAnimationPolicy.durationMillis(2_501L))
        assertNull(GpsMarkerAnimationPolicy.durationMillis(-1L))
        assertNull(GpsMarkerAnimationPolicy.durationMillis(1_100L, 1_100L))
    }

    @Test fun retargetingStartsAtTheExactCurrentInterpolatedPosition() {
        val original = GpsMarkerAnimationPolicy.Segment(
            GpsMarkerAnimationPolicy.Position(0.0, 0.0, 0f),
            GpsMarkerAnimationPolicy.Position(0.001, 0.002, 90f), 1_000L, 1_000L
        )
        val current = GpsMarkerAnimationPolicy.positionAt(original, 1_400L)
        val retargeted = GpsMarkerAnimationPolicy.Segment(
            current, GpsMarkerAnimationPolicy.Position(0.002, 0.003, 120f), 1_400L, 500L
        )
        val atRetarget = GpsMarkerAnimationPolicy.positionAt(retargeted, 1_400L)
        assertEquals(current.latitude, atRetarget.latitude, 0.0)
        assertEquals(current.longitude, atRetarget.longitude, 0.0)
        assertEquals(current.bearingDegrees, atRetarget.bearingDegrees)
    }

    @Test fun bearingInterpolationUsesTheShortWayAcrossNorth() {
        val segment = GpsMarkerAnimationPolicy.Segment(
            GpsMarkerAnimationPolicy.Position(0.0, 0.0, 359f),
            GpsMarkerAnimationPolicy.Position(0.0, 0.0, 1f), 0L, 100L
        )
        assertEquals(0f, GpsMarkerAnimationPolicy.positionAt(segment, 50L).bearingDegrees!!, 0.001f)
    }

    @Test fun completionUsesElapsedRealtimeRatherThanAnimatorFraction() {
        val segment = GpsMarkerAnimationPolicy.Segment(
            GpsMarkerAnimationPolicy.Position(0.0, 0.0, null),
            GpsMarkerAnimationPolicy.Position(1.0, 1.0, null), 100L, 250L
        )
        assertEquals(false, GpsMarkerAnimationPolicy.isComplete(segment, 349L))
        assertEquals(true, GpsMarkerAnimationPolicy.isComplete(segment, 350L))
    }
}
