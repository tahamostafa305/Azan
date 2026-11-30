# Preserve crash-trace metadata and Kotlin/Compose reflection metadata cleanly
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# Strip verbose/debug/info Log calls in release builds to shrink bytecode and speed startup
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Keep Wear OS WearableListenerService, ComplicationDataSourceService, and TileService entrypoints
-keep class com.taha.azanquran.wear.data.WearDataSyncListenerService { *; }
-keep class com.taha.azanquran.wear.complication.NextPrayerComplicationService { *; }
-keep class com.taha.azanquran.wear.tile.NextPrayerTileService { *; }
