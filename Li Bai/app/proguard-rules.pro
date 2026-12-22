# R8 / ProGuard rules for Li Bai (李白)

-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep classes & members explicitly annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Room Database, Entities, DAOs & Generated Implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.RoomDatabase$Migration
-keep class com.example.data.local.** { *; }
-dontwarn androidx.room.paging.**

# JSON / Dictionary Models & Import/Export Codecs
-keep class com.example.data.model.** { *; }
-keepclassmembers enum com.example.data.model.* {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.example.data.repository.ImportResult { *; }
-keep class com.example.data.repository.LexiconJsonCodec { *; }
-keep class com.example.data.repository.SeedingState { *; }
-keep class com.example.data.repository.SeedingState$* { *; }

# Kotlinx Serialization / Gson safety rules
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn com.google.gson.**

# Jetpack DataStore & Preferences
-keep class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }
-keep class com.example.data.local.UserPreferences { *; }
-keep class com.example.data.local.SettingsDataStore { *; }
-dontwarn androidx.datastore.**

# Compose & Google Fonts Provider Classes
-keep class androidx.compose.ui.text.googlefonts.** { *; }
-keep class androidx.core.provider.** { *; }
-keep class com.example.ui.theme.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
