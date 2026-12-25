# Airkey BLE HID Keyboard ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 允许 R8 裁剪应用与依赖库死代码（kotlinx-coroutines 自带 consumer rules）
# 仅显式保留 ViewModel 构造器与业务枚举反射入口
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers enum com.hidble.phonekeyboard.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
