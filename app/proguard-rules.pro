# =============================================================================
# R8 Full Mode Keep Rules for Taha Azan & Quran (com.taha.azanquran)
# Minimizes DEX/binary size and improves cold startup on lower-end devices
# while strictly preserving reflection-accessed classes and members.
# =============================================================================

# Preserve crash-trace metadata cleanly while stripping source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve generic signatures and runtime annotations on explicitly kept types
# (Required by Firestore deserialization and Jetpack runtime metadata)
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep Room entities, cloud backup DTOs, and domain models
-keep class com.taha.azanquran.data.local.** { *; }
-keep class com.taha.azanquran.data.cloud.** { *; }
-keep class com.taha.azanquran.domain.model.** { *; }

# Protect Firebase App Check (release providers only) and Google Play Integrity
-keep class com.google.firebase.appcheck.AppCheckProviderFactory { *; }
-keep class com.google.firebase.appcheck.FirebaseAppCheck { *; }
-keep class com.google.firebase.appcheck.playintegrity.** { *; }
-keep class com.google.firebase.appcheck.recaptcha.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }

# Keep Wear OS WearableListenerService and Android Auto MediaLibraryService entrypoints
-keep class com.taha.azanquran.wear.TahaWearableListenerService { *; }
-keep class com.taha.azanquran.audio.TahaAutoMediaLibraryService { *; }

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

# =============================================================================
# 1. Room Database (KSP-generated _Impl class instantiated via reflection)
# =============================================================================
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keepclassmembers class * {
    @androidx.room.TypeConverter <methods>;
}

# =============================================================================
# 2. Firebase Firestore POJO Deserialization (R8 Full Mode Safe)
# =============================================================================
# Explicitly keep default constructors, fields, getters/setters, and generic types
# on Firestore data models so toObject() works reliably under R8 full mode.
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * {
    <init>(...);
    <fields>;
    <methods>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.DocumentId <fields>;
}

# =============================================================================
# 3. Enums & Prayer Calculation Models (R8 Full Mode Safe)
# =============================================================================
-keepclassmembers enum com.taha.azanquran.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep batoulapps.adhan prayer calculation enums and parameter objects under R8 full mode
-keep enum com.batoulapps.adhan.** { *; }
-keep class com.batoulapps.adhan.** { *; }

# =============================================================================
# 4. WorkManager Workers & System-Instantiated Components
# =============================================================================
# WorkManager constructs workers reflectively via (Context, WorkerParameters)
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# AppWidgetProviders and Quick Settings TileServices instantiated by Android framework
-keep class * extends android.appwidget.AppWidgetProvider {
    public <init>();
}
-keep class * extends android.service.quicksettings.TileService {
    public <init>();
}

# =============================================================================
# 5. Third-Party Library Optional / Compile-Only Class Warnings
# (Media3, Play In-App Updates, Firebase, Credentials, CameraX, and OkHttp
#  already bundle their own targeted consumer ProGuard rules in their AARs.)
# =============================================================================
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.play.core.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
