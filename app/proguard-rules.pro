# Project-specific ProGuard / R8 rules for Ludo Royale release builds

# Preserve line numbers and source file names for crash stack traces (Crashlytics / Play Console)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Cloud Firestore POJO serialization & Kotlin metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all explicitly @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Firestore data models and enums in com.example.data and com.example.game
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }
-keep class com.example.game.** { *; }

# Preserve Firebase Firestore & Auth reflection models
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Keep Google Play Services / Credential Manager / Google Identity classes
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
