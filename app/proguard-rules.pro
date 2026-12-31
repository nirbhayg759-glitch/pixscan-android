# Keep ML Kit Document Scanner, OCR & Code Scanner intact under R8
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_document_scanner.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_code_scanner.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-keep class com.google.android.odml.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# Keep AndroidX / Compose / Coroutines annotations and reflection hooks safe
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class org.json.** { *; }

# Keep AdMob safely when play-services-ads is enabled later
-keep class com.google.android.gms.ads.** { *; }
