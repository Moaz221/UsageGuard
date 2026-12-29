# ═══ UsageGuard - R8 rules ═══

# سطور مفيدة لقراءة الكراشات من الـrelease build
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# kotlinx.serialization (الـDataStore بيخزن JSON للـmodels)
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-dontnote kotlinx.serialization.**
-keepclassmembers class com.example.usageguard.data.model.** { *; }
-keep,includedescriptorclasses class com.example.usageguard.**$$serializer { *; }
-keepclassmembers class com.example.usageguard.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.usageguard.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Glance widgets (الـreceiver بيتبني من الـmanifest، بس الـComposition محتاجة الحفظ)
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
