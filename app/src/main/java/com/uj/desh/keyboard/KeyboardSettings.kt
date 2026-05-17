package com.uj.desh.keyboard

import android.content.Context
import android.content. SharedPreferences

class KeyboardSettings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)

    var selectedLayout: String
        get() = prefs.getString("selected_layout", "English") ?: "English"
        set(value) = prefs.edit().putString("selected_layout", value).apply()

    var selectedTheme: String
        get() = prefs.getString("selected_theme", "Light") ?: "Light"
        set(value) = prefs.edit().putString("selected_theme", value).apply()

    var showKeyBorders: Boolean
        get() = prefs.getBoolean("show_key_borders", true)
        set(value) = prefs.edit().putBoolean("show_key_borders", value).apply()
        
    var soundOnKey: Boolean
        get() = prefs.getBoolean("sound_on_key", true)
        set(value) = prefs.edit().putBoolean("sound_on_key", value).apply()
        
    var vibrateOnKey: Boolean
        get() = prefs.getBoolean("vibrate_on_key", true)
        set(value) = prefs.edit().putBoolean("vibrate_on_key", value).apply()

    var selectedThemeId: String
        get() = prefs.getString("selected_theme_id", "light") ?: "light"
        set(value) = prefs.edit().putString("selected_theme_id", value).apply()

    var isPremiumEffectsEnabled: Boolean
        get() = prefs.getBoolean("premium_effects_enabled", false)
        set(value) = prefs.edit().putBoolean("premium_effects_enabled", value).apply()

    var backgroundImageUri: String?
        get() = prefs.getString("background_image_uri", null)
        set(value) = prefs.edit().putString("background_image_uri", value).apply()

    var enableRgbWave: Boolean
        get() = prefs.getBoolean("enable_rgb_wave", true)
        set(value) = prefs.edit().putBoolean("enable_rgb_wave", value).apply()
}

