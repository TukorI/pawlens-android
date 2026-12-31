# Keep Room entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep TensorFlow Lite Task Vision native bridge classes
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Keep Tesseract4Android / Leptonica JNI bridge classes
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
-dontwarn com.googlecode.tesseract.android.**
-dontwarn com.googlecode.leptonica.android.**

# OkHttp optional platform classes
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ZXing barcode decoder & QR generator (pure Java, offline)
-dontwarn com.google.zxing.**
-keepclassmembers enum com.google.zxing.BarcodeFormat {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.google.zxing.EncodeHintType {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.google.zxing.qrcode.decoder.ErrorCorrectionLevel {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
