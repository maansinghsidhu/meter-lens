# R8 keep rules for MeterLens
-dontwarn kotlin.annotations.jvm.**
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
