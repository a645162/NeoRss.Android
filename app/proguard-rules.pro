# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cn.konghaomin.neorss.data.**$$serializer { *; }
-keepclassmembers class cn.konghaomin.neorss.data.** {
    *** Companion;
}
-keepclasseswithmembers class cn.konghaomin.neorss.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**

# Firebase Messaging
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# JPush / JCore
-dontoptimize
-dontpreverify
-dontwarn cn.jpush.**
-keep class cn.jpush.** { *; }
-dontwarn cn.jiguang.**
-keep class cn.jiguang.** { *; }
-keep class com.huawei.** { *; }
-dontwarn com.huawei.**
-keep class com.xiaomi.** { *; }
-dontwarn com.xiaomi.**
-keep class com.heytap.** { *; }
-dontwarn com.heytap.**
-keep class com.vivo.** { *; }
-dontwarn com.vivo.**
-keep class com.meizu.** { *; }
-dontwarn com.meizu.**
-keep class com.hihonor.** { *; }
-dontwarn com.hihonor.**
