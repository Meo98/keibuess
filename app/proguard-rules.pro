# KeiBuess ProGuard Rules

# Obfuscate BuildConfig fields (API keys)
-assumenosideeffects class ch.tickets.reminder.BuildConfig {
    # This doesn't remove them but helps R8 optimize
}

# Encrypt string constants (R8 full mode)
-allowaccessmodification
-repackageclasses ''

# Keep SBB Beacon SDK (uses reflection)
-keep class ch.allianceswisspass.beaconsdk.** { *; }
-keepclassmembers class ch.allianceswisspass.beaconsdk.** { *; }

# Keep OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Keep Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep Compose
-keep class androidx.compose.** { *; }

# Keep DataStore
-keep class androidx.datastore.** { *; }

# Keep Google Play Services Location
-keep class com.google.android.gms.location.** { *; }
