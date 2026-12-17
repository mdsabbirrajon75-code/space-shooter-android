package com.example.spaceshooter.data.storage

enum class VisualQuality(val label: String, val maxParticles: Int, val starCount: Int, val drawNebulae: Boolean) {
    LOW("Low (Battery Saver)", maxParticles = 45, starCount = 45, drawNebulae = false),
    MEDIUM("Balanced", maxParticles = 95, starCount = 85, drawNebulae = true),
    HIGH("Ultra Arcade", maxParticles = 170, starCount = 135, drawNebulae = true)
}

data class GameSettings(
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val visualQuality: VisualQuality = VisualQuality.HIGH,
    val screenEffectsEnabled: Boolean = true,
    val touchSensitivity: Float = 1.15f,
    val hapticFeedbackEnabled: Boolean = true
)
