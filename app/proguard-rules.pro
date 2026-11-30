# Zndrflips release ProGuard / R8 rules

# Keep Kotlinx Serialization generated serializers and companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class ca.skrzypek.zndrflips.play.domain.**$$serializer { *; }
-keep,includedescriptorclasses class ca.skrzypek.zndrflips.play.data.**$$serializer { *; }

-keepclassmembers class ca.skrzypek.zndrflips.play.domain.** {
    *** Companion;
}
-keepclassmembers class ca.skrzypek.zndrflips.play.data.** {
    *** Companion;
}

-keepclasseswithmembers class ca.skrzypek.zndrflips.play.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class ca.skrzypek.zndrflips.play.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Glance widget receiver & action callbacks invoked via reflection
-keep class ca.skrzypek.zndrflips.play.widget.** { *; }
-keepclassmembers class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
