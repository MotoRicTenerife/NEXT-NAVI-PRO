package com.nextnavipro.app

/** Speed- and maneuver-aware distances for the two spoken navigation stages. */
internal data class NavigationAnnouncementThresholds(
    val advanceMeters: Float,
    val confirmationMeters: Float
)

internal object NavigationAnnouncementPolicy {
    fun thresholds(speedMetersPerSecond: Float, roundabout: Boolean): NavigationAnnouncementThresholds {
        val speed = speedMetersPerSecond.takeIf { it.isFinite() && it >= 0f } ?: 0f
        // Motorcycle guidance needs a longer preparation window, especially above urban speeds.
        // Confirmation is intentionally not too close: TTS queueing and rider reaction both take time.
        val advanceSeconds = if (roundabout) 36f else 30f
        val confirmationSeconds = if (roundabout) 10f else 8f
        return NavigationAnnouncementThresholds(
            advanceMeters = (speed * advanceSeconds).coerceIn(180f, 800f),
            confirmationMeters = (speed * confirmationSeconds).coerceIn(45f, 240f)
        )
    }
}
