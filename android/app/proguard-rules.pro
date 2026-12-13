# Keep kotlinx.serialization & argon2kt
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class io.github.search4asraful.urpwallet.data.model.**$$serializer { *; }
-keepclassmembers class io.github.search4asraful.urpwallet.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.search4asraful.urpwallet.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.lambdapioneer.argon2kt.** { *; }
