# Balkan Cami - R8 / ProGuard rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.balkancami.app.**$$serializer { *; }
-keepclassmembers class com.balkancami.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.balkancami.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit / OkHttp
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keepclassmembers class * { @dagger.hilt.android.qualifiers.* <fields>; }

# Media3
-dontwarn androidx.media3.**

# Glance / AppWidget receivers are referenced from the manifest
-keep class com.balkancami.app.widget.** { *; }

# Release builds keep crashes (e) and warnings but drop the chatty debug/info logging so no
# diagnostics or identifiers end up in logcat on a user's device.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
