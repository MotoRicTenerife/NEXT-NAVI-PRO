package com.nextnavipro.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationAnnouncementPolicyTest {
    @Test fun ordinaryTurnHasUsefulLeadAtThirtyKmh() {
        val t = NavigationAnnouncementPolicy.thresholds(30f / 3.6f, false)
        assertEquals(250f, t.advanceMeters, 0.5f)
        assertEquals(66.7f, t.confirmationMeters, 0.5f)
    }

    @Test fun ordinaryTurnScalesAtFiftyAndEightyKmh() {
        val at50 = NavigationAnnouncementPolicy.thresholds(50f / 3.6f, false)
        val at80 = NavigationAnnouncementPolicy.thresholds(80f / 3.6f, false)
        assertEquals(416.7f, at50.advanceMeters, 0.5f)
        assertEquals(111.1f, at50.confirmationMeters, 0.5f)
        assertEquals(666.7f, at80.advanceMeters, 0.5f)
        assertEquals(177.8f, at80.confirmationMeters, 0.5f)
    }

    @Test fun roundaboutGetsMoreAdvanceAndConfirmationTime() {
        val normal = NavigationAnnouncementPolicy.thresholds(50f / 3.6f, false)
        val roundabout = NavigationAnnouncementPolicy.thresholds(50f / 3.6f, true)
        assertEquals(500f, roundabout.advanceMeters, 0.5f)
        assertEquals(138.9f, roundabout.confirmationMeters, 0.5f)
        assertTrue(roundabout.advanceMeters > normal.advanceMeters)
        assertTrue(roundabout.confirmationMeters > normal.confirmationMeters)
    }

    @Test fun invalidSpeedAndExtremeSpeedAreBounded() {
        val invalid = NavigationAnnouncementPolicy.thresholds(Float.NaN, false)
        assertEquals(180f, invalid.advanceMeters, 0f)
        assertEquals(45f, invalid.confirmationMeters, 0f)
        val fast = NavigationAnnouncementPolicy.thresholds(100f, true)
        assertEquals(800f, fast.advanceMeters, 0f)
        assertEquals(240f, fast.confirmationMeters, 0f)
    }
}
