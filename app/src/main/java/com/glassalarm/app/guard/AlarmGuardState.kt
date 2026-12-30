package com.glassalarm.app.guard

/**
 * Shared in-process state for the ringing alarm. The accessibility guard and the overlays only
 * act while [ringing] is true, i.e. while a GlassAlarm alarm is actually ringing.
 */
object AlarmGuardState {
    @Volatile
    var ringing: Boolean = false
        private set

    @Volatile
    var ringActivityVisible: Boolean = false
        private set

    @Volatile
    var alarmId: Long = -1L
        private set

    @Volatile
    var snoozeCount: Int = 0
        private set

    @Volatile
    var wakeCheck: Boolean = false
        private set

    @Volatile
    var scheduledAt: Long = 0L
        private set

    /** Set by [AlarmGuardService] to refresh its accessibility overlay immediately. */
    @Volatile
    var onChange: (() -> Unit)? = null

    fun update(
        alarmId: Long,
        snoozeCount: Int,
        wakeCheck: Boolean,
        scheduledAt: Long,
    ) {
        this.alarmId = alarmId
        this.snoozeCount = snoozeCount
        this.wakeCheck = wakeCheck
        this.scheduledAt = scheduledAt
        this.ringing = true
        onChange?.invoke()
    }

    fun setRingActivityVisible(visible: Boolean) {
        if (ringActivityVisible != visible) {
            ringActivityVisible = visible
            onChange?.invoke()
        }
    }

    fun clear() {
        ringing = false
        ringActivityVisible = false
        alarmId = -1L
        snoozeCount = 0
        wakeCheck = false
        scheduledAt = 0L
        onChange?.invoke()
    }
}