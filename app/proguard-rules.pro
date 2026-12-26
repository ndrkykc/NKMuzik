# Suppress warnings for optional/desktop JVM references in third-party libraries
-dontwarn org.jaudiotagger.**
-dontwarn java.beans.**
-dontwarn org.slf4j.**
-dontwarn org.schabi.newpipe.extractor.**
-dontwarn okhttp3.**
-dontwarn androidx.media3.**

# NewPipe Extractor (reflection / JS extractor bridge)
-keep class org.schabi.newpipe.extractor.** { *; }
-keepclassmembers class org.schabi.newpipe.extractor.** { *; }

# Glance AppWidget ActionCallback (instantiated via reflection by Glance)
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# WorkManager Worker (extra safety alongside WorkManager consumer rules)
-keep class com.nkapps.nkmuzik.downloader.DownloadAudioWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep explicitly annotated classes/members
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
