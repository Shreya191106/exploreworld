# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keep class com.example.exploreworld.activities.IntroActivity { *; }
#-keep class com.example.exploreworld.activities.MainActivity { *; }
#-keep class com.example.exploreworld.activities.DetailActivity { *; }
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ✅ Razorpay ProGuard Rules
# हे नियम पेमेंट विंडो व्यवस्थित उघडण्यासाठी आवश्यक आहेत
-keepclassmembers class com.razorpay.Checkout {
    public *;
}
-keep class com.razorpay.** {*;}
-dontwarn com.razorpay.**

# ✅ GSON Rules (कारण आपण डेटा सेव्ह करण्यासाठी GSON वापरतोय)
-keep class com.google.gson.** { *; }
-keep class com.example.exploreworld.domain.** { *; }