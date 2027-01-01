# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /Users/willi/android/sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}
-keepattributes Signature
-keepattributes *Annotation*

# Keep Fragment class names and public no-arg constructors for reflection
# instantiation, fragment cache lookup, shortcuts, and preference keys.
-keep class * extends androidx.fragment.app.Fragment {
    public <init>();
}

# Keep custom Preference subclasses inflated from res/xml/settings.xml.
-keep class com.venny.kerneltune.views.preference.** {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public <init>(android.content.Context, android.util.AttributeSet, int, int);
}

# Keep libsu RootService subclasses instantiated by reflection in the root process.
-keep class * extends com.topjohnwu.superuser.ipc.RootService {
    public <init>();
}
