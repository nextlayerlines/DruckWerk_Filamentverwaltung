# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class de.druckwerk.filament.data.** {
    *** Companion;
}
-keepclasseswithmembers class de.druckwerk.filament.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
