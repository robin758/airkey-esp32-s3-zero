# BLE HID Keyboard & CareKey Lite ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# 允许 R8 裁剪应用内死代码，同时保留 ViewModel 构造器、枚举、蓝牙与协程相关类
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers enum com.hidble.phonekeyboard.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class android.bluetooth.** { *; }
-keep class kotlinx.coroutines.** { *; }
