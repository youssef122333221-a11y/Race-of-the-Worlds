# Race of the Worlds — Hardened R8/ProGuard Rules
-repackageclasses 'o'
-allowaccessmodification
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 5

# Strip all verbose logs in release builds so reverse engineers get zero hints
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep only JNI native entrypoints required by librotwnative.so
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.raceoftheworlds.game.GameNative {
    public static native <methods>;
}

# Preserve Play Games & OkHttp reflection points
-keep class com.google.android.gms.games.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
