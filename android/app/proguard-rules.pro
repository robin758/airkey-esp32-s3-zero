# BLE HID Keyboard & CareKey Lite ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# 完整保留本应用包类，仅让 R8 裁剪未使用的 material-icons-extended 与第三方冗余类
-keep class com.hidble.phonekeyboard.** { *; }

# 保留 BLE 与协程相关类
-keep class android.bluetooth.** { *; }
-keep class kotlinx.coroutines.** { *; }
