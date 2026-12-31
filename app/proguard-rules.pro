# Keep kotlinx.serialization & Room entities
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.bulkkos.app.**$$serializer { *; }
-keepclassmembers class com.bulkkos.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.bulkkos.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
