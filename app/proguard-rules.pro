# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}

# ML Kit Barcode Scanning
-keep class com.google.mlkit.vision.barcode.** { *; }

# Biometric
-keep class androidx.biometric.** { *; }

# Media3 ExoPlayer
-keep class androidx.media3.** { *; }
