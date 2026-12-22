# SEC-15: Cleaned ProGuard/R8 rules (removed duplicate -repackageclasses directives)
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,JavascriptInterface
-keepattributes SourceFile,LineNumberTable

-dontwarn rx.**
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.osmdroid.**

# Retrofit & Gson models
-keep class com.cscodetech.freshfastfooddeliveryboy.model.** { *; }
-keep interface com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService { *; }
-keep interface com.cscodetech.freshfastfooddeliveryboy.retrofit.UserService { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclasseswithmembers class * {
    public void onPayment*(...);
}

# Strip verbose debug logs in minified builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int d(...);
}
