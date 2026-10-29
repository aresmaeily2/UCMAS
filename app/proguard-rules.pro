# Add project specific ProGuard rules here.
# MVP ships with minify disabled; rules below protect Room and kotlinx.serialization
# for the release build once minification is enabled.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ir.abacus.kids.**$$serializer { *; }
-keepclassmembers class ir.abacus.kids.** {
    *** Companion;
}
-keepclasseswithmembers class ir.abacus.kids.** {
    kotlinx.serialization.KSerializer serializer(...);
}
