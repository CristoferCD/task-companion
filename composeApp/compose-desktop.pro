-printusage build/proguard-usage.txt

#Logback
-dontwarn jakarta.servlet.**
-dontwarn jakarta.mail.**
-dontwarn org.jline.jansi.**
-dontwarn org.tukaani.xz.**
#GraalVM
-dontwarn com.oracle.svm.**
#Compose charts - pending update
-dontwarn ir.ehsannarmani.compose_charts.**
#Deprecated kotlinx.datetime.Instant
-dontwarn org.jetbrains.exposed.v1.datetime.**
-keep class org.sqlite.** { *; }
-keep class org.jetbrains.exposed.** { *; }
-keep class kotlinx.datetime.** { *; }
-keep class ch.qos.logback.** { *; }
-keep class org.slf4j.** { *; }
-keep class io.ktor.serialization.kotlinx.json.KotlinxSerializationJsonExtensionProvider { *; }
-keep class io.ktor.serialization.kotlinx.** { *; }
-keep class kotlinx.serialization.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep enum es.cristcd.taskcompanion.persistence.model.** { *; }
