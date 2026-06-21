# --- General Kotlin & Coroutines ---
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, SourceFile, LineNumberTable
-dontwarn kotlinx.coroutines.**

# --- Room Database ---
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>(...);
}
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# --- Ktor & Netty (Основной источник ошибок "Missing classes") ---
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, RuntimeVisibleTypeAnnotations
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn io.netty.**
-dontwarn org.slf4j.**
-dontwarn com.google.j2objc.annotations.RetainedWith
-dontwarn java.lang.instrument.ClassFileTransformer

# --- OkHttp ---
-dontwarn okhttp3.internal.platform.**
-dontwarn com.android.org.conscrypt.**
-dontwarn org.apache.harmony.xnet.provider.jsse.**
-dontwarn org.conscrypt.**

# --- Kotlin Serialization ---
-keepattributes *Annotation*, InnerClasses, Signature
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
-keepclassmembers class **$serializer {
    public static final **$serializer INSTANCE;
}

# --- Coil ---
-keep class coil.** { *; }
-dontwarn coil.**

# --- ML Kit & CameraX ---
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.view.**
