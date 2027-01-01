# R8 Full Obfuscation & Optimization Configuration for «دوائي» (Dawai)
# Preserves readable stack traces & automatic deobfuscation mapping inside Google Play AAB bundles
-renamesourcefileattribute SourceFile
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, *Annotation*, SourceFile, LineNumberTable

# 1. Keep any class/member explicitly annotated with @androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <init>(...);
}

# 2. Keep Android Manifest entrypoints & ViewModels
-keep class com.dawai.app.MainActivity { *; }
-keep class com.dawai.app.alarm.AlarmActivity { *; }
-keep class com.dawai.app.alarm.AlarmReceiver { *; }
-keep class com.dawai.app.alarm.AlarmActionReceiver { *; }
-keep class com.dawai.app.alarm.BootReceiver { *; }
-keep class com.dawai.app.ui.DawaiViewModel {
    public <init>(android.app.Application);
}

# 3. Keep Kotlinx Serialization models & generated serializers (Gemini Interactions JSON)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dawai.app.data.ai.**$$serializer { *; }
-keepclassmembers class com.dawai.app.data.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.dawai.app.data.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.dawai.app.data.ai.** { *; }
-keep,includedescriptorclasses class com.dawai.app.update.**$$serializer { *; }
-keepclassmembers class com.dawai.app.update.** {
    *** Companion;
}
-keepclasseswithmembers class com.dawai.app.update.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.dawai.app.update.** { *; }

# 4. Keep Room database entities, DAOs, and generated implementations
-keep class com.dawai.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# 5. Keep CameraX camera2 implementation & native bridges
-keep class androidx.camera.camera2.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# 6. Keep Kotlin Metadata for reflection / serialization
-keep class kotlin.Metadata { *; }

# 7. Suppress benign warnings from optional desktop/crypto/transitive libraries
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn androidx.camera.**
-dontwarn com.google.common.util.concurrent.**
-dontwarn com.google.android.play.core.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
