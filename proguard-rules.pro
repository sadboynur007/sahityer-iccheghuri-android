# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep MainActivity entry point, data models (Firestore reflection), and Room database/DAOs
-keep class com.example.MainActivity { *; }

# Keep all data models and serialization classes for Firestore reflection
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** { *; }

# Keep Room database and DAOs
-keep class com.example.data.local.** { *; }
-keepclassmembers class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Firebase models and callbacks
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepclassmembers enum * { *; }
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn okhttp3.**
-dontwarn okio.**

# Video and Media components protection
-keep class android.widget.VideoView { *; }
-keep class android.media.MediaPlayer { *; }

# Strip any transitive library calls to deprecated Android 15 Edge-to-Edge Window color setters, legacy cutout mode, and orientation locks
-assumenosideeffects class android.view.Window {
    public void setStatusBarColor(int);
    public void setNavigationBarColor(int);
    public void setNavigationBarDividerColor(int);
}
-assumenosideeffects class androidx.activity.EdgeToEdge* {
    public void adjustLayoutInDisplayCutoutMode(android.view.Window);
    void adjustLayoutInDisplayCutoutMode(android.view.Window);
}
-assumenosideeffects class android.app.Activity {
    public void setRequestedOrientation(int);
}
