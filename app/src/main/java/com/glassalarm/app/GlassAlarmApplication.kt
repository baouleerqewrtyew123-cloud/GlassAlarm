package com.glassalarm.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.glassalarm.app.data.AppPrefs
import java.util.Locale

class GlassAlarmApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val language = AppPrefs.get(this).loadSettings().language
        runCatching {
            Locale.setDefault(Locale(language))
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))
        }
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val ring = NotificationChannel(
            RING_CHANNEL_ID,
            getString(R.string.ring_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.ring_channel_desc)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        val sleep = NotificationChannel(
            SLEEP_CHANNEL_ID,
            getString(R.string.sleep_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.sleep_channel_desc)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(ring)
        manager.createNotificationChannel(sleep)
    }

    companion object {
        const val RING_CHANNEL_ID = "glass_alarm_ringing"
        const val SLEEP_CHANNEL_ID = "glass_alarm_sleep"
        const val SLEEP_NOTIFICATION_ID = 4401
    }
}