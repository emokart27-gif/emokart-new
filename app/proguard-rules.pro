# ==============================================================================
# Aaharee Production R8 / ProGuard Configuration
# ==============================================================================

# Preserve stack trace line numbers for Google Play Console crash deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Keep classes & members explicitly annotated with @androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Firestore / domain data models used via reflection or serialization
-keep class com.example.model.** { *; }
-keep class com.example.payment.** { *; }
-keep class com.example.update.** { *; }

# Preserve WebView JavaScript bridge methods (Razorpay / Paytm checkout callbacks)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.ui.components.GatewayCheckoutWebViewDialogKt** {
    @android.webkit.JavascriptInterface <methods>;
}

# Firebase Auth & Firestore reflective serializers
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.Exclude <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.DocumentId <fields>;
}

# Jetpack Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Google Play In-App Updates
-keep class com.google.android.play.core.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Strip verbose and debug Android logs in production release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
