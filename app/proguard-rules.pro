# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep Room entities
-keep class com.lemon.yingshi.tv.data.local.database.entity.** { *; }

# Keep Retrofit models
-keep class com.lemon.yingshi.tv.data.remote.model.** { *; }

# ExoPlayer
-keep class com.google.android.exoplayer2.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }

# Preserve the JSON field names used by existing privacy settings.
-keep class com.lemon.yingshi.tv.data.preferences.PrivacyProfile { *; }

# MediaStorageHelper clears Coil caches through reflection.
-keep class coil.Coil {
    public static *** imageLoader(android.content.Context);
}
-keepclassmembers class * implements coil.ImageLoader {
    public *** getDiskCache();
    public *** getMemoryCache();
}
-keepclassmembers class * implements coil.disk.DiskCache {
    public void clear();
}
-keepclassmembers class * implements coil.memory.MemoryCache {
    public void clear();
}

# Retrofit 2.9 reads the generic result type from suspend service methods.
-keep,allowoptimization,allowshrinking,allowobfuscation class kotlin.coroutines.Continuation
-keep,allowoptimization,allowshrinking,allowobfuscation class retrofit2.Response

# Gson 2.10.1 infers collection types from TypeToken subclass signatures.
-keep,allowoptimization,allowobfuscation class com.google.gson.reflect.TypeToken
-keep,allowoptimization,allowobfuscation class * extends com.google.gson.reflect.TypeToken
