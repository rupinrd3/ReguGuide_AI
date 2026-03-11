# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the proguardFiles setting in build.gradle.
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



# Maximum protection configuration:

# Native code protection
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.reguchatai.llamaandroid.llm.LlamaManager {
    native <methods>;
}

# Keep all model-related classes
-keep class com.reguchatai.llamaandroid.model.** { *; }
-keepclassmembers class com.reguchatai.llamaandroid.model.** { *; }

# Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontwarn sun.misc.**
-keepclassmembers class com.reguchatai.llamaandroid.** {
    *** Companion;
}
-keepclasseswithmembers class com.reguchatai.llamaandroid.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room database
-keep class com.reguchatai.llamaandroid.data.db.** { *; }
-keepclassmembers class com.reguchatai.llamaandroid.data.db.** { *; }

# Obfuscation options
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
-dontusemixedcaseclassnames
-repackageclasses 'com.reguchatai.llamaandroid'

# Stack trace preservation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep enums
-keepclassmembers enum * { *; }

# Keep LlamaCallback interface and its implementations for native callbacks
-keep interface com.reguchatai.llamaandroid.llm.LlamaCallback { *; }
-keep class * implements com.reguchatai.llamaandroid.llm.LlamaCallback { public *; }

# Keep Firebase classes that R8 is complaining about
-keep class com.google.android.gms.ads.identifier.** { *; }

# Add specific rules for Firebase Analytics
-keep class com.google.firebase.analytics.** { *; }
-keep class com.google.android.gms.measurement.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.common.** { *; }
-dontwarn com.google.android.gms.**