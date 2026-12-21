# ReelHome R8 rules. Most libraries (Hilt, Room, Retrofit, OkHttp, Coil, Compose, WorkManager,
# Google Mobile Ads, UMP) ship their own rules; these cover what they leave to the app.

# Keep line numbers so Play crash reports point at the right line after deobfuscation.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization: the generated serializers for our @Serializable classes
# (TMDB DTOs, taste profile and other stored JSON).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.reelhome.app.**$$serializer { *; }
-keepclassmembers class com.reelhome.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.reelhome.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit with suspend functions: keep generic signatures used to read return types.
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.reelhome.app.network.TmdbApi { *; }

# Enums stored by name in Room and DataStore must keep their names.
-keepclassmembers enum com.reelhome.app.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
