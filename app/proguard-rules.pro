-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class com.mirafuel.ledger.database.entity.** { *; }
-dontwarn org.slf4j.**
