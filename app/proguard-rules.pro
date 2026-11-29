# LeanTV release build rules.
# Minification is disabled in the MVP; these rules keep future release builds safe.
-keep class com.leantv.** { *; }
-dontwarn androidx.tv.**
