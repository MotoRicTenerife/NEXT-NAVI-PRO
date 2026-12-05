package com.nextnavipro.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceHeadingFusionTest {
    private fun controller() = AdaptiveHeadingFusion()
    private fun gps(now: Long, speed: Float = 4f, accuracy: Float? = 10f, age: Long? = 100L) =
        controllerInput(now, 91f, speed, accuracy, age, 90f, 3)

    private fun controllerInput(
        now: Long, gps: Float?, speed: Float?, gpsAccuracy: Float?, age: Long?,
        compass: Float?, compassAccuracy: Int
    ) = fusion.select(now, gps, speed, gpsAccuracy, age, compass, compassAccuracy)

    private val fusion = AdaptiveHeadingFusion()

    @Test fun gpsMustRemainReliableForEntryHysteresis() {
        assertEquals("COMPASS", gps(0L).source)
        assertEquals("COMPASS", gps(1_000L).source)
        assertEquals("GPS", gps(1_500L).source)
    }

    @Test fun gpsModeDoesNotExitOnSingleLowSpeedSample() {
        gps(0L); gps(1_500L)
        val low = controllerInput(1_600L, 92f, 1.0f, 10f, 100L, 90f, 3)
        assertEquals("GPS", low.source)
        val stillLow = controllerInput(3_599L, 92f, 1.0f, 10f, 100L, 90f, 3)
        assertEquals("GPS", stillLow.source)
        val afterExit = controllerInput(3_600L, 92f, 1.0f, 10f, 100L, 90f, 3)
        assertEquals("COMPASS", afterExit.source)
    }

    @Test fun inaccurateOrStaleGpsCannotTakeOver() {
        assertEquals("COMPASS", controllerInput(0L, 91f, 4f, 30f, 100L, 90f, 3).source)
        assertEquals("COMPASS", controllerInput(1_000L, 91f, 4f, 10f, 2_500L, 90f, 3).source)
    }

    @Test fun compassUnreliableIsRejectedAndNoReliableSourceReturnsNull() {
        val result = controllerInput(0L, null, 0f, null, null, 45f, 1)
        assertNull(result.bearingDegrees)
        assertEquals("NONE", result.source)
    }

    @Test fun transitionFusionUsesCircularMeanAcrossNorth() {
        val result = DeviceHeadingFusion.circularBlend(359f, 1f, 0.5f)
        assertEquals(0f, result, 0.01f)
    }

    @Test fun discordantSensorsAreNotBlindlyBlended() {
        val result = controllerInput(0L, 180f, 2f, 10f, 100L, 0f, 3)
        assertEquals("COMPASS", result.source)
        assertEquals(0f, result.bearingDegrees!!, 0.01f)
    }

    @Test fun angularInterpolationCrossesNorthByShortestPath() {
        assertEquals(0f, DeviceHeadingFusion.interpolate(359f, 1f, 0.5f), 0.01f)
        assertEquals(180f, DeviceHeadingFusion.interpolate(181f, 179f, 0.5f), 0.01f)
    }
}
