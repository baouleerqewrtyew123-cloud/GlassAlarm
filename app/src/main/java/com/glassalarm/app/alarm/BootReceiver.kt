package com.glassalarm.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val app = context.applicationContext
            val prefs = com.glassalarm.app.data.AppPrefs.get(app)
            val action = intent.action
            val rebootLike = action == Intent.ACTION_BOOT_COMPLETED ||
                action == "android.intent.action.QUICKBOOT_POWERON" ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED
            val ringingId = prefs.ringingAlarmId()
            if (rebootLike && ringingId > 0L) {
                // The phone was rebooted while an alarm was still ringing: ring again immediately.
                val alarm = prefs.getAlarm(ringingId)
                val wakeCheck = prefs.ringingWakeCheck()
                if (alarm != null && (alarm.enabled || wakeCheck)) {
                    AlarmScheduler.triggerRingNow(
                        app,
                        ringingId,
                        prefs.ringingSnoozeCount(),
                        wakeCheck,
                        prefs.ringingScheduledAt().takeIf { it > 0L } ?: System.currentTimeMillis(),
                    )
                    return@runCatching
                }
                prefs.clearRingingState()
            }
            AlarmScheduler.rescheduleAll(app)
        }
    }
}