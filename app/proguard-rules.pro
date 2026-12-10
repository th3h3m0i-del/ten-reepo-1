# ProGuard / R8 rules — DrawUI (chuẩn android-build API 37.2 / AGP 9.5.3 + OpenCV 5.1.0)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OpenCV JNI & Java bindings
-keep class org.opencv.** { *; }
-dontwarn org.opencv.**

# org.json (tránh R8 cảnh báo reflection/optional refs)
-dontwarn org.json.**
