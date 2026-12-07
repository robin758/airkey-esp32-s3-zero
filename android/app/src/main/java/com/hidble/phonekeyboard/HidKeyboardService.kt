package com.hidble.phonekeyboard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat

/**
 * 前台服务：键盘注册期间保持 App 处于“前台”地位。
 *
 * Android 官方文档规定：BluetoothHidDevice 注册的 App 如果不是前台状态，
 * 系统会自动注销注册并断开连接（切子页面/切后台都会触发）。
 * Android 14+ (targetSdk 35) 必须显式传入 FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE 并捕获权限/后台启动异常。
 */
class HidKeyboardService : Service() {

    companion object {
        private const val TAG = "HidKeyboardService"
        private const val CHANNEL_ID = "hid_keyboard"
        private const val NOTIF_ID = 1001
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val openIntent = Intent(this, LiteKeyboardActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Airkey · 蓝牙输出运行中")
            .setContentText("蓝牙键盘连接保持中，点击返回工作台")
            .setSmallIcon(R.drawable.ic_notif_airkey)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .build()
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, notification, serviceType)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enter foreground (Android 14+ permission or background restriction)", e)
            LogStore.append(LogChannel.SYSTEM, LogLevel.WARN, "蓝牙保活前台服务启动受限：${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }
        // 进程被杀后不自动复活：避免出现“通知在但键盘未注册”的假象
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "蓝牙键盘连接", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }
}
