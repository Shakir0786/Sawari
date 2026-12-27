# Sawari ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,Exceptions,RuntimeVisibleAnnotations

# Preserve Sawari models, ViewModels, and BuildConfig
-keep class Sawari.com.BuildConfig { *; }
-keep class Sawari.com.model.** { *; }
-keepclassmembers class Sawari.com.model.** { *; }
-keep class Sawari.com.viewmodel.** { *; }
-keep @androidx.annotation.Keep class * { *; }

# Preserve Firebase Realtime Database, Auth, Messaging, and ComponentRegistrars
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepclassmembers class * {
    @com.google.firebase.database.PropertyName <fields>;
    @com.google.firebase.database.PropertyName <methods>;
}
-keep @com.google.firebase.database.IgnoreExtraProperties class * { *; }

# Preserve Kotlin Coroutines Main dispatcher & ServiceLoader factories
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Razorpay Android Checkout SDK keep rules
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-dontwarn com.razorpay.**
-keep class com.razorpay.** { *; }
-keepclasseswithmembers class * {
    public void onPayment*(...);
}

# Play Services ML Kit Face Detection, AdMob & CameraX keep rules
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# OkHttp optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Preserve RoomDatabase implementations & WorkManager (R8 Full Mode strips RoomDatabase_Impl.<init>() and DAO getters)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
    *;
}
-keep class * extends androidx.room.RoomDatabase$Callback { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.impl.WorkDatabase_Impl$* { *; }
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
-keep class * extends androidx.work.WorkerFactory { *; }

# Preserve Sawari manifest components
-keep class Sawari.com.MainActivity { *; }
-keep class Sawari.com.notifications.IncomingRideAlertActivity { *; }
-keep class Sawari.com.notifications.SawariFirebaseMessagingService { *; }

