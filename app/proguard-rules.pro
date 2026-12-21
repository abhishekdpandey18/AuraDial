# Keep Room entities, DAOs, and generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Telecom services and BroadcastReceiver entry points
-keep class com.example.core.telecom.OneDialInCallService { *; }
-keep class com.example.core.telecom.OneDialCallScreeningService { *; }
-keep class com.example.core.telecom.CallbackReminderReceiver { *; }

# Keep Coil image loader internals referenced reflectively
-dontwarn okhttp3.**
-dontwarn okio.**

# Strip verbose, debug, and info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
