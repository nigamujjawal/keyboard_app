package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

/**
 * Manages theme selection and provides the active theme state.
 */
class ThemeManager(private val context: Context) {
    private val settings = KeyboardSettings(context)
    
    // Default Colors (Hex: 0xAARRGGBB)
    private val defaultLightColors = ThemeColors(
        mainBg = 0xFFE8EAED,
        keyBg = 0xFFFFFFFF,
        keyText = 0xFF202124,
        funcKeyBg = 0xFFDADCE0,
        funcKeyText = 0xFF202124,
        accentColor = 0xFF4DB6AC,
        suggestionText = 0xFF202124
    )

    private val defaultDarkColors = ThemeColors(
        mainBg = 0xFF1F1F1F,
        keyBg = 0xFF3C4043,
        keyText = 0xFFFFFFFF,
        funcKeyBg = 0xFF303134,
        funcKeyText = 0xFFFFFFFF,
        accentColor = 0xFF4DB6AC,
        suggestionText = 0xFFFFFFFF
    )

    val availableThemes = listOf(
        KeyboardTheme("light", "Classic Light", "Google", defaultLightColors),
        KeyboardTheme("dark", "Classic Dark", "Google", defaultDarkColors),
        KeyboardTheme(
            id = "premium_neon",
            name = "Premium Neon",
            colors = defaultDarkColors.copy(accentColor = 0xFF00E5FF),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF00E5FF),
            isPremium = true
        ),
        KeyboardTheme(
            id = "cyberpunk",
            name = "Cyberpunk 2077",
            colors = ThemeColors(
                mainBg = 0xFF0D0221,
                keyBg = 0xFF261447,
                keyText = 0xFF00F0FF,
                funcKeyBg = 0xFF140D24,
                funcKeyText = 0xFFFF003C,
                accentColor = 0xFFFCEE09,
                suggestionText = 0xFF00F0FF
            ),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFCEE09, lottieAsset = "spark_effect.json"),
            isPremium = true
        ),
        KeyboardTheme(
            id = "aurora",
            name = "Aurora Borealis",
            colors = ThemeColors(
                mainBg = 0x4D000000,
                keyBg = 0x3300FFD1,
                keyText = 0xFFFFFFFF,
                funcKeyBg = 0x4D0052FF,
                funcKeyText = 0xFFE0E0E0,
                accentColor = 0xFF00FFD1,
                suggestionText = 0xFFFFFFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF031024, 0xFF0052FF, 0xFF00FFD1)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF00FFD1),
            isPremium = true
        ),
        KeyboardTheme(
            id = "matrix",
            name = "Matrix Hacker",
            colors = ThemeColors(
                mainBg = 0xFF000000,
                keyBg = 0xFF0A140A,
                keyText = 0xFF00FF41,
                funcKeyBg = 0xFF000000,
                funcKeyText = 0xFF008F11,
                accentColor = 0xFF00FF41,
                suggestionText = 0xFF00FF41
            ),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF00FF41, lottieAsset = "spark_effect.json"),
            isPremium = true
        ),
        KeyboardTheme(
            id = "galaxy",
            name = "Galaxy Deep Space",
            colors = ThemeColors(
                mainBg = 0x4D000000,
                keyBg = 0x4D2A005E,
                keyText = 0xFFFFFFFF,
                funcKeyBg = 0x66110022,
                funcKeyText = 0xFFFFD700,
                accentColor = 0xFFFF007F,
                suggestionText = 0xFFFFFFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF0B0014, 0xFF2A005E, 0xFFFF007F)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFF007F),
            isPremium = true
        ),
        KeyboardTheme(
            id = "rgb_mechanical",
            name = "RGB Mechanical",
            colors = ThemeColors(
                mainBg = 0xFF121212,
                keyBg = 0xFF1E1E1E,
                keyText = 0xFFFFFFFF,
                funcKeyBg = 0xFF2A2A2A,
                funcKeyText = 0xFFAAAAAA,
                accentColor = 0xFFFF0000,
                suggestionText = 0xFFFFFFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFFFF0000, 0xFF00FF00, 0xFF0000FF)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFFFFFF, lottieAsset = "spark_effect.json"),
            isPremium = true
        ),
        KeyboardTheme(
            id = "spark",
            name = "Premium Spark",
            colors = defaultDarkColors.copy(accentColor = 0xFF00E5FF),
            effects = ThemeEffects(lottieAsset = "spark_effect.json"),
            isPremium = true
        ),
        KeyboardTheme(
            id = "quantum_flux",
            name = "Quantum Flux",
            colors = ThemeColors(
                mainBg = 0xFF0D1B2A,
                keyBg = 0xFF1B263B,
                keyText = 0xFF00FFFF,
                funcKeyBg = 0xFF000000,
                funcKeyText = 0xFFE0E1DD,
                accentColor = 0xFF00FFFF,
                suggestionText = 0xFF00FFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF4158D0, 0xFFC850C0, 0xFFFFCC70)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF00FFFF),
            isPremium = true
        ),
        KeyboardTheme(
            id = "liquid_metal",
            name = "Liquid Metal",
            colors = ThemeColors(
                mainBg = 0xFFECEFF1,
                keyBg = 0xFFCFD8DC,
                keyText = 0xFF263238,
                funcKeyBg = 0xFFB0BEC5,
                funcKeyText = 0xFF37474F,
                accentColor = 0xFF607D8B,
                suggestionText = 0xFF263238
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFFB0BEC5, 0xFFECEFF1, 0xFFCFD8DC)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFFFFFF),
            isPremium = true
        ),
        KeyboardTheme(
            id = "lava_inferno",
            name = "Lava Inferno",
            colors = ThemeColors(
                mainBg = 0xFF1A0000,
                keyBg = 0xFF330000,
                keyText = 0xFFFF4500,
                funcKeyBg = 0xFF000000,
                funcKeyText = 0xFFFF8C00,
                accentColor = 0xFFFF0000,
                suggestionText = 0xFFFF4500
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF8B0000, 0xFFFF4500, 0xFFFFD700)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFF4500),
            isPremium = true
        ),
        KeyboardTheme(
            id = "ice_crystal",
            name = "Ice Crystal",
            colors = ThemeColors(
                mainBg = 0xFF001F3F,
                keyBg = 0xFF003366,
                keyText = 0xFF87CEEB,
                funcKeyBg = 0xFF001A33,
                funcKeyText = 0xFFE0FFFF,
                accentColor = 0xFF00BFFF,
                suggestionText = 0xFF87CEEB
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF000080, 0xFF00BFFF, 0xFFE0FFFF)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF87CEEB),
            isPremium = true
        ),
        KeyboardTheme(
            id = "neural_network",
            name = "Neural Network AI",
            colors = ThemeColors(
                mainBg = 0xFF0B0C10,
                keyBg = 0xFF1F2833,
                keyText = 0xFF66FCF1,
                funcKeyBg = 0xFF000000,
                funcKeyText = 0xFF45A29E,
                accentColor = 0xFF66FCF1,
                suggestionText = 0xFF66FCF1
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF0B0C10, 0xFF1F2833, 0xFF45A29E)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF66FCF1),
            isPremium = true
        ),
        KeyboardTheme(
            id = "holographic_prism",
            name = "Holographic Prism",
            colors = ThemeColors(
                mainBg = 0xFFF8F9FA,
                keyBg = 0x4DFFFFFF,
                keyText = 0xFF343A40,
                funcKeyBg = 0x66FFFFFF,
                funcKeyText = 0xFF495057,
                accentColor = 0xFF8A2BE2,
                suggestionText = 0xFF343A40
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFFFFB6C1, 0xFF87CEFA, 0xFFE6E6FA)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF8A2BE2),
            isPremium = true
        ),
        KeyboardTheme(
            id = "black_hole",
            name = "Black Hole Singularity",
            colors = ThemeColors(
                mainBg = 0xFF000000,
                keyBg = 0xFF0D0D0D,
                keyText = 0xFF9370DB,
                funcKeyBg = 0xFF000000,
                funcKeyText = 0xFFDDA0DD,
                accentColor = 0xFF4B0082,
                suggestionText = 0xFF9370DB
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF000000, 0xFF1A0033, 0xFF4B0082)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF9370DB),
            isPremium = true
        ),
        KeyboardTheme(
            id = "electric_storm",
            name = "Electric Storm",
            colors = ThemeColors(
                mainBg = 0xFF0A0A2A,
                keyBg = 0xFF1A1A40,
                keyText = 0xFF00FFFF,
                funcKeyBg = 0xFF05051A,
                funcKeyText = 0xFFFFFFFF,
                accentColor = 0xFF0000FF,
                suggestionText = 0xFF00FFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF000033, 0xFF0000FF, 0xFF00FFFF)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF00FFFF),
            isPremium = true
        ),
        KeyboardTheme(
            id = "synthwave",
            name = "Synthwave Retro",
            colors = ThemeColors(
                mainBg = 0xFF2B00FF,
                keyBg = 0xFF240090,
                keyText = 0xFFFF00FF,
                funcKeyBg = 0xFF190061,
                funcKeyText = 0xFF00FFFF,
                accentColor = 0xFFFF007F,
                suggestionText = 0xFFFF00FF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF2B00FF, 0xFFFF007F, 0xFFFFD700)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFFFF00FF),
            isPremium = true
        ),
        KeyboardTheme(
            id = "bio_organic",
            name = "Bio-Organic",
            colors = ThemeColors(
                mainBg = 0xFF0A1C10,
                keyBg = 0xFF14361E,
                keyText = 0xFF39FF14,
                funcKeyBg = 0xFF050F08,
                funcKeyText = 0xFF2E8B57,
                accentColor = 0xFF32CD32,
                suggestionText = 0xFF39FF14
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF051C0A, 0xFF11451C, 0xFF39FF14)),
            effects = ThemeEffects(showGlow = true, glowColor = 0xFF39FF14),
            isPremium = true
        ),
        KeyboardTheme(
            id = "glass",
            name = "Glassmorphism",
            colors = defaultDarkColors.copy(
                mainBg = 0x33FFFFFF,
                keyBg = 0x4DFFFFFF,
                funcKeyBg = 0x66FFFFFF
            ),
            background = ThemeBackground(isGradient = true, gradientColors = listOf(0xFF0F0F0F, 0xFF311B92)),
            isPremium = true
        )
    )

    private val onThemeChangedListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "selected_theme_id") {
            currentTheme = getStoredTheme()
        }
    }

    init {
        // Listen for external changes (e.g., from SettingsActivity)
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(onThemeChangedListener)
    }

    var currentTheme by mutableStateOf(getStoredTheme())
        private set

    private fun getStoredTheme(): KeyboardTheme {
        val themeId = settings.selectedThemeId
        return resolveTheme(themeId) ?: availableThemes[0]
    }

    fun resolveTheme(themeId: String, imageUri: String? = null, themeName: String? = null): KeyboardTheme? {
        val theme = availableThemes.find { it.id == themeId }
        if (theme != null) return theme
        
        // Dynamic image theme resolution
        val actualUri = imageUri ?: (if (themeId == settings.selectedThemeId) settings.backgroundImageUri else null)
        if (actualUri != null) {
            return KeyboardTheme(
                id = themeId,
                name = themeName ?: settings.selectedTheme.ifEmpty { "Image Theme" },
                colors = ThemeColors(
                    mainBg = 0xFF1F1F1F,
                    keyBg = 0x3DFFFFFF, // Semi-transparent white keys
                    keyText = 0xFFFFFFFF,
                    funcKeyBg = 0x5C000000, // Semi-transparent black for func keys
                    funcKeyText = 0xFFFFFFFF,
                    accentColor = 0xFF4DB6AC,
                    suggestionText = 0xFFFFFFFF
                ),
                background = ThemeBackground(uri = actualUri)
            )
        }
        
        // Dynamic color theme resolution
        val colorMap = mapOf(
            "blue" to 0xFF1967D2,
            "red" to 0xFFD93025,
            "teal" to 0xFF00796B,
            "orange" to 0xFFFF9800,
            "purple" to 0xFF8E24AA,
            "green" to 0xFF388E3C,
            "pink" to 0xFFD81B60,
            "amber" to 0xFFFFB300,
            "indigo" to 0xFF3F51B5,
            "dark_grey" to 0xFF37474F,
            "crimson" to 0xFFB71C1C,
            "slate" to 0xFF455A64,
            "yellow" to 0xFFFBC02D,
            "b&w" to 0xFF000000,
            "mesh" to 0xFF8E24AA,
            "abstract" to 0xFF00897B,
            "camo" to 0xFF33691E,
            "carbon_fiber" to 0xFF212121,
            "honeycomb" to 0xFFFBC02D,
            "wood_grain" to 0xFF8D6E63,
            "marble" to 0xFFECEFF1,
            "polka_dot" to 0xFFF8BBD0,
            "chevron" to 0xFFB3E5FC
        )
        val colorHex = colorMap[themeId]
        if (colorHex != null) {
            val isDark = themeId != "yellow" && themeId != "light"
            val textColorVal = if (isDark) 0xFFFFFFFF else 0xFF202124
            val keyBgVal = if (isDark) 0x26FFFFFF else 0xCCFFFFFF
            val funcKeyBgVal = if (isDark) 0x4D000000 else 0xFFDADCE0
            return KeyboardTheme(
                id = themeId,
                name = themeId.replace("_", " ").replaceFirstChar { it.uppercase() },
                colors = ThemeColors(
                    mainBg = colorHex,
                    keyBg = keyBgVal,
                    keyText = textColorVal,
                    funcKeyBg = funcKeyBgVal,
                    funcKeyText = textColorVal,
                    accentColor = colorHex,
                    suggestionText = textColorVal
                )
            )
        }
        
        return null
    }

    fun selectTheme(themeId: String) {
        val theme = resolveTheme(themeId)
        if (theme != null) {
            settings.selectedThemeId = themeId
            currentTheme = theme
        }
    }
}
