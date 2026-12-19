# Keep kotlinx.serialization generated serializers for vault models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.noctuasilens.notas.domain.model.**$$serializer { *; }
-keepclassmembers class com.noctuasilens.notas.domain.model.** { *** Companion; }
-keepclasseswithmembers class com.noctuasilens.notas.domain.model.** { kotlinx.serialization.KSerializer serializer(...); }
