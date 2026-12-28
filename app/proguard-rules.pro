# Keep kotlinx.serialization models & companion serializers
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.github.violetfreesia.frpc.model.**$$serializer { *; }
-keepclassmembers class io.github.violetfreesia.frpc.model.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.violetfreesia.frpc.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
