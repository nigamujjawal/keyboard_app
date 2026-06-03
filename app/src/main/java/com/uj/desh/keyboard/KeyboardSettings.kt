package com.uj.desh.keyboard

import android.content.Context
import android.content.SharedPreferences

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
        get() = prefs.getBoolean("sound_on_key", false)
        set(value) = prefs.edit().putBoolean("sound_on_key", value).apply()

    var vibrateOnKey: Boolean
        get() = prefs.getBoolean("vibrate_on_key", false)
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
        get() = prefs.getBoolean("enable_rgb_wave", false)
        set(value) = prefs.edit().putBoolean("enable_rgb_wave", value).apply()

    var keyboardHeightScale: Float
        get() = prefs.getFloat("keyboard_height_scale", 1.0f)
        set(value) = prefs.edit().putFloat("keyboard_height_scale", value).apply()

    var addBottomSpace: Boolean
        get() = prefs.getBoolean("add_bottom_space", false)
        set(value) = prefs.edit().putBoolean("add_bottom_space", value).apply()

    var keyboardBottomSpaceScale: Float
        get() = prefs.getFloat("keyboard_bottom_space_scale", 1.0f)
        set(value) = prefs.edit().putFloat("keyboard_bottom_space_scale", value).apply()

    var keypressSoundVolume: Float
        get() = prefs.getFloat("keypress_sound_volume", 1.0f)
        set(value) = prefs.edit().putFloat("keypress_sound_volume", value).apply()

    var keypressVibrationDuration: Int
        get() = prefs.getInt("keypress_vibration_duration", 100)
        set(value) = prefs.edit().putInt("keypress_vibration_duration", value).apply()

    var showEmojiRow: Boolean
        get() = prefs.getBoolean("show_emoji_row", false)
        set(value) = prefs.edit().putBoolean("show_emoji_row", value).apply()

    var showNumberRow: Boolean
        get() = prefs.getBoolean("show_number_row", false)
        set(value) = prefs.edit().putBoolean("show_number_row", value).apply()

    var emojiSuggestionsEnabled: Boolean
        get() = prefs.getBoolean("emoji_suggestions_enabled", false)
        set(value) = prefs.edit().putBoolean("emoji_suggestions_enabled", value).apply()

    var isHighContrastModeEnabled: Boolean
        get() = prefs.getBoolean("high_contrast_mode_enabled", false)
        set(value) = prefs.edit().putBoolean("high_contrast_mode_enabled", value).apply()

    var highContrastThemeOption: Int
        get() = prefs.getInt("high_contrast_theme_option", 1)
        set(value) = prefs.edit().putInt("high_contrast_theme_option", value).apply()

    var pickedPhotoUris: List<String>
        get() = prefs.getString("picked_photo_uris", null)?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
        set(value) = prefs.edit().putString("picked_photo_uris", value.take(2).joinToString(",")).apply()

    // ── Glide Typing ──────────────────────────────────────────────────────────
    var isGlideTypingEnabled: Boolean
        get() = prefs.getBoolean("glide_typing_enabled", false)
        set(value) = prefs.edit().putBoolean("glide_typing_enabled", value).apply()
}