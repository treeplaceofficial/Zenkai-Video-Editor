# Keep Kotlinx Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.zenkai.editor.**$$serializer { *; }
-keepclassmembers class com.zenkai.editor.** {
    *** Companion;
}
-keepclasseswithmembers class com.zenkai.editor.** {
    kotlinx.serialization.KSerializer serializer(...);
}
