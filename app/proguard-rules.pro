# R8 / ProGuard hardening rules for Debels Tech Academy
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5

# Strip debug & verbose logging in release builds to reduce reverse-engineering surface
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Preserve line numbers safely for crash diagnostics without leaking original file names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep @Keep annotated symbols and entry metadata
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.BuildConfig { *; }
-keep class com.example.MainActivity { *; }

# Keep domain & Firestore serialized data models cleanly
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** {
    public *;
    <fields>;
}

# Keep Credential Manager & Google Sign-In classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Firebase & Firestore serialization internals
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Keep ZXing QR code writer
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-dontwarn java.awt.**
-dontwarn javax.naming.**

# Keep modular AI, media, and Firebase AI Logic / App Check models
-keep class com.example.ai.** { *; }
-keep class com.example.media.** { *; }
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
