# GlassAlarm release: R8 minification + resource shrinking (same approach as GlassTavern).
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exceptions

# ML Kit barcode scanning (bundled model) is loaded reflectively by the SDK.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_barcode.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_vision_barcode.**
-dontwarn com.google.protobuf.**

# Optional/transitive networking and TLS backends used by AndroidX libraries.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
