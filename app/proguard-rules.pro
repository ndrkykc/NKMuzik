# Suppress warnings
-dontwarn io.ktor.**
-dontwarn org.jaudiotagger.**
-dontwarn okhttp3.**
-dontwarn androidx.media3.**
-dontwarn org.slf4j.**
-dontwarn java.beans.**
-dontwarn org.schabi.newpipe.extractor.**

# Hilt & Dagger Dependency Injection
-keep class dagger.hilt.** { *; }
-keep class com.nkapps.nkmuzik.Hilt_* { *; }
-keep class com.nkapps.nkmuzik.NKApplication { *; }
-keep class com.nkapps.nkmuzik.MainActivity { *; }
-keep class * extends androidx.lifecycle.ViewModel
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keep class com.nkapps.nkmuzik.ui.** { *; }
-keep class com.nkapps.nkmuzik.di.** { *; }
-keep class com.nkapps.nkmuzik.update.** { *; }
-keep class com.nkapps.nkmuzik.downloader.** { *; }
-keep class com.nkapps.nkmuzik.player.** { *; }

# NewPipe Extractor
-keep class org.schabi.newpipe.extractor.** { *; }
-keepclassmembers class org.schabi.newpipe.extractor.** { *; }

# Room Database Entities & DAOs
-keep class com.nkapps.nkmuzik.data.db.entity.** { *; }
-keep class com.nkapps.nkmuzik.data.db.dao.** { *; }
-keep class * extends androidx.room.RoomDatabase

# Data Models, Repositories & Preferences
-keep class com.nkapps.nkmuzik.data.model.** { *; }
-keepclassmembers class com.nkapps.nkmuzik.data.model.** { *; }
-keep class com.nkapps.nkmuzik.data.repository.** { *; }
-keep class com.nkapps.nkmuzik.data.preferences.** { *; }

# Moshi & Retrofit
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class com.squareup.moshi.** { *; }
-keep class retrofit2.** { *; }
-keepclassmembers class retrofit2.** { *; }

# Media3 & ExoPlayer
-keep class androidx.media3.** { *; }
-keepclassmembers class androidx.media3.** { *; }

# WorkManager & Glance AppWidget
-keep class androidx.work.** { *; }
-keep class androidx.glance.** { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
-keep class com.nkapps.nkmuzik.widget.** { *; }

# Keep annotated classes/fields
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Strip verbose, debug, and info logs in Release builds
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}
