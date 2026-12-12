package com.nextnavipro.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManeuverAnnouncementPolicyTest {
    @Test
    fun suppressesKeepLeftWhenRoadNameContinuesBeforeAndAfter() {
        val maneuvers = listOf(
            RouteManeuver(0, "Continue", 8, "TF-1"),
            RouteManeuver(12, "Keep left", 24, "TF-1"),
            RouteManeuver(30, "Continue", 8, "TF-1")
        )
        assertTrue(ManeuverAnnouncementPolicy.isRoutineContinuation(maneuvers, 1))
    }

    @Test
    fun preservesKeepLeftWhenRoadNameChangesAfterTheBranch() {
        val maneuvers = listOf(
            RouteManeuver(0, "Continue", 8, "TF-1"),
            RouteManeuver(12, "Keep left", 24, "TF-1"),
            RouteManeuver(30, "Turn left", 15, "TF-82")
        )
        assertFalse(ManeuverAnnouncementPolicy.isRoutineContinuation(maneuvers, 1))
    }

    @Test
    fun suppressesSlightCurveOnSameRoad() {
        val maneuvers = listOf(
            RouteManeuver(0, "Continue", 8, "TF-1"),
            RouteManeuver(12, "Slight right", 9, "TF-1"),
            RouteManeuver(30, "Continue", 8, "TF-1")
        )
        assertTrue(ManeuverAnnouncementPolicy.isRoutineContinuation(maneuvers, 1))
    }

    @Test
    fun keepsInstructionWhenRoadNameIsMissing() {
        val maneuvers = listOf(
            RouteManeuver(0, "Continue", 8, ""),
            RouteManeuver(12, "Keep right", 23, ""),
            RouteManeuver(30, "Continue", 8, "")
        )
        assertFalse(ManeuverAnnouncementPolicy.isRoutineContinuation(maneuvers, 1))
    }
}
