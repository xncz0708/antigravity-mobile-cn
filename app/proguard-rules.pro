-keepattributes *Annotation*

# Preserve JavaScript bridge methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve app classes and androidx.webkit document-start JS boundary calls
-keep class io.github.direraven1143.antigravityremote.** { *; }
-keep class androidx.webkit.** { *; }
-keep class org.chromium.support_lib_boundary.** { *; }
-dontwarn org.chromium.support_lib_boundary.**
