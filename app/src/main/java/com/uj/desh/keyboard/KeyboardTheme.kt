package com.uj.desh.keyboard

import androidx.compose.ui.graphics.Color

/**
 * Data model for a professional Keyboard Theme.
 * Supports both local assets and remote URLs.
 */
data class KeyboardTheme(
    val id: String,
    val name: String,
    val author: String = "Desh Team",
    val colors: ThemeColors,
    val background: ThemeBackground? = null,
    val effects: ThemeEffects? = null,
    val isPremium: Boolean = false
)

data class ThemeColors(
    val mainBg: Long,
    val keyBg: Long,
    val keyText: Long,
    val funcKeyBg: Long,
    val funcKeyText: Long,
    val accentColor: Long,
    val suggestionText: Long
)

data class ThemeBackground(
    val uri: String? = null,
    val alpha: Float = 1f,
    val isGradient: Boolean = false,
    val gradientColors: List<Long>? = null
)

data class ThemeEffects(
    val lottieAsset: String? = null, // e.g., "spark.json"
    val showGlow: Boolean = false,
    val glowColor: Long? = null,
    val particleType: String? = null // "spark", "bubble", "heart"
)

/**
 * Helper to convert Long colors from JSON/Settings to Compose Color.
 */
fun Long.toComposeColor(): Color = Color(this)
