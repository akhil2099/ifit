# Methods called from JavaScript (WebView bridge) must keep their names.
-keepclassmembers class com.akhil.ifit.MainActivity$Bridge { @android.webkit.JavascriptInterface <methods>; }
-keepattributes JavascriptInterface
