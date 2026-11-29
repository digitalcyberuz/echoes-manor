# Echoes Manor ProGuard / R8 Rules

# Keep kotlinx.serialization runtime & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.example.echoesmanor.core.model.**$$serializer { *; }
-keepclassmembers class com.example.echoesmanor.core.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.echoesmanor.core.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.example.echoesmanor.data.**$$serializer { *; }
-keepclassmembers class com.example.echoesmanor.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.echoesmanor.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Navigation 3 route keys if serialized
-keepclassmembers class * implements androidx.navigation3.runtime.NavKey { *; }
