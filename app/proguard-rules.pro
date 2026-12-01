# R8 keep rules for KeepBill
-dontwarn kotlin.annotations.jvm.**
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
