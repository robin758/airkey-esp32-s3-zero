package com.hidble.phonekeyboard

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import java.util.concurrent.atomic.AtomicInteger

class InpatientApplication : Application() {

    companion object {
        private val startedActivities = AtomicInteger(0)

        fun isAppInForeground(): Boolean = startedActivities.get() > 0

        fun applySavedTheme(mode: Int) {
            val nightMode = when (mode) {
                PcClipboardStore.THEME_DARK,
                PcClipboardStore.THEME_DUSK,
                PcClipboardStore.THEME_OLED -> AppCompatDelegate.MODE_NIGHT_YES
                PcClipboardStore.THEME_SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                else -> AppCompatDelegate.MODE_NIGHT_NO
            }
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }
    }

    override fun onCreate() {
        super.onCreate()
        applySavedTheme(PcClipboardStore.getThemeMode(this))
        KeyboardRuntime.initialize(this)
        PcClipboardStore.initialize(this)
        com.hidble.phonekeyboard.clinical.ClinicalTemplateStore.initialize(this)
        com.hidble.phonekeyboard.clinical.AiPolishStore.initialize(this)
        PatientNotesStore.initialize(this)

        // 全局挂载 BLE 0x1237 剪贴板回传接收，不随 Activity.onPause 解绑
        BoardLink.get(this).onClipboardPacketReceived = { packet ->
            PcClipboardStore.onBlePacket(this, packet)
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivities.incrementAndGet()
            }

            override fun onActivityStopped(activity: Activity) {
                val remaining = startedActivities.decrementAndGet()
                if (remaining < 0) startedActivities.set(0)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
