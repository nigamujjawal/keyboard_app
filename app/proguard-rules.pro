# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Preserve the line number information for debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# Preserve reflection-loaded keyboard lifecycle class
-keep class com.uj.desh.keyboard.KeyboardLifecycleOwner {
    public <init>();
    public void onCreate();
    public void onDestroy();
}

# Preserve Google ML Kit classes (used in digital ink/handwriting)
-keep class com.google.mlkit.** { *; }
-keep interface com.google.mlkit.** { *; }

# Preserve CameraX classes (used in GIF capture)
-keep class androidx.camera.core.** { *; }
-keep class androidx.camera.lifecycle.** { *; }
-keep class androidx.camera.view.** { *; }

# Room Database — keep generated _Impl classes and all DAO interfaces
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    abstract *;
}

# Keep Kotlin coroutine internals used by Room suspend queries
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# SymSpell — uses reflection for dictionary loading
-keep class io.github.mightguy.** { *; }

# Lottie — animates premium key effects
-keep class com.airbnb.lottie.** { *; }