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

# Preserve reflection access to BuildConfig (used by AiTutorService for optional GEMINI_API_KEY)
-keep class com.example.BuildConfig { *; }

# Keep domain models & Room entities/DAOs
-keepattributes *Annotation*,Signature
-keep class com.example.model.** { *; }
-keep class com.example.data.db.** { *; }

# OkHttp / Okio R8 compatibility
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
