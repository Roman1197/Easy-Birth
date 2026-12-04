# kotlinx.serialization — keep generated serializers for @Serializable models synced to Firestore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.birthease.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.birthease.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.birthease.app.**$$serializer { *; }

# Room — generated database implementations are looked up reflectively on Android
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Bundled SQLite JNI
-keep class androidx.sqlite.driver.bundled.** { *; }
