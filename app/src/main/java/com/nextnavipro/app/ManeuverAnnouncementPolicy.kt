package com.nextnavipro.app

import java.util.Locale

/**
 * Filters low-value keep/slight instructions when Valhalla reports uninterrupted travel
 * on the same named road. If road continuity is uncertain, the maneuver is retained.
 */
internal object ManeuverAnnouncementPolicy {
    private val routineTypes = setOf(9, 16, 23, 24)
    private val continuationTypes = setOf(1, 7, 8, 9, 16, 22, 23, 24)

    fun isRoutineContinuation(maneuvers: List<RouteManeuver>, index: Int): Boolean {
        if (index !in maneuvers.indices) return false
        val current = maneuvers[index]
        if (current.type !in routineTypes) return false
        val currentName = normalize(current.streetName)
        if (currentName.isBlank()) return false

        val previous = maneuvers.subList(0, index).asReversed()
            .firstOrNull { normalize(it.streetName).isNotBlank() } ?: return false
        if (previous.type !in continuationTypes || normalize(previous.streetName) != currentName) return false

        val next = maneuvers.drop(index + 1)
            .firstOrNull { normalize(it.streetName).isNotBlank() }
        // A later road-name change means this may be a genuine branch; keep the prompt.
        return next == null || normalize(next.streetName) == currentName
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}
