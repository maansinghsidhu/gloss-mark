# GlossMark R8 Full-Mode ProGuard Rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.glossmark.domain.**$$serializer { *; }
-keepclassmembers class com.northfield.glossmark.domain.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.glossmark.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.glossmark.data.**$$serializer { *; }
-keepclassmembers class com.northfield.glossmark.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.glossmark.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keepclassmembers enum com.northfield.glossmark.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room Database
-keep class * extends androidx.room.RoomDatabase {
    void <init>();
}
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# CameraX
-keep class androidx.camera.camera2.Camera2Config$DefaultProvider { *; }

# Google Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**

# Firebase AI Logic, Auth & Firestore
-keepattributes Signature, Exception
-keepclassmembers class com.google.firebase.ai.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }
-keepclassmembers class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.**

# Credential Manager / Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Parcelable / Services
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
