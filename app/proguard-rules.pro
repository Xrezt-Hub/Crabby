# Crabby Proguard Rules
-keepattributes *Annotation*, InnerClasses
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class com.crabby.studio.data.model.**$$serializer { *; }
-keepclassmembers class com.crabby.studio.data.model.** {
    *** Companion;
}
