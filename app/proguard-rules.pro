# ProGuard / R8 rules for ENE POS - Eat & Earn
# Keeps Room database, entities, DAOs, and POS data models intact during code shrinking.

# Keep Room database, entities, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.remote.** { *; }

# Keep Compose ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# OkHttp optional platform/TLS providers (safe to ignore missing optional jars)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
