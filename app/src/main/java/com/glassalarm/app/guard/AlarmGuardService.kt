package com.glassalarm.app.guard

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.TextView
import com.glassalarm.app.R
import com.glassalarm.app.alarm.AlarmRingActivity

/**
 * "Alarm guard" accessibility service. It is active ONLY while a GlassAlarm alarm is ringing:
 *  - closes the system power dialog with GLOBAL_ACTION_BACK;
 *  - brings the ringing screen back when the user goes Home, opens Recents, Settings or another app;
 *  - shows a full-screen TYPE_ACCESSIBILITY_OVERLAY while the ringing activity is not in front,
 *    so the launcher/desktop cannot be used to bypass the alarm.
 *
 * It never reads or stores personal data and does nothing when no alarm is ringing.
 */
class AlarmGuardService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var lastBringAt: Long = 0L
    private var hiddenSince: Long = 0L

    private val syncRunnable = object : Runnable {
        override fun run() {
            syncOverlay()
            handler.postDelayed(this, 180L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        instance = this
        AlarmGuardState.onChange = { handler.post { syncOverlay() } }
        handler.post(syncRunnable)
        syncOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !AlarmGuardState.ringing) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isEmpty() || pkg == packageName) return
        val cls = event.className?.toString().orEmpty()
        val text = buildString {
            event.text.forEach { append(it).append(' ') }
            event.contentDescription?.let { append(it) }
        }

        // 1) Power menu / shutdown dialog: close immediately with the global Back action.
        if (isPowerDialog(pkg, cls, text)) {
            performGlobalAction(GLOBAL_ACTION_BACK)
            handler.postDelayed({
                if (AlarmGuardState.ringing) performGlobalAction(GLOBAL_ACTION_BACK)
            }, 170L)
            return
        }

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        // Never fight with the keyboard or with the system camera/microphone permission dialog.
        if (isInputMethodWindow(event, pkg) || isPermissionController(pkg)) return

        // Recents / overview from SystemUI must not stay in front either.
        if (pkg == "com.android.systemui" || pkg == "android") {
            val hay = cls.lowercase()
            if (hay.contains("recents") || hay.contains("overview")) bringRingToFrontThrottled()
            return
        }

        // Any other app, launcher, or Settings: immediately bring the ringing screen back.
        bringRingToFrontThrottled()
        handler.postDelayed({
            if (AlarmGuardState.ringing) bringRingToFrontThrottled()
        }, 280L)
    }

    private fun isPowerDialog(pkg: String, cls: String, text: String): Boolean {
        val system = pkg == "android" || pkg == "com.android.systemui" || pkg.contains("server")
        if (!system) return false
        val hay = "$cls $text".lowercase()
        return hay.contains("globalactions") ||
            hay.contains("powermenu") ||
            hay.contains("power menu") ||
            hay.contains("shutdown") ||
            hay.contains("reboot") ||
            hay.contains("power off") ||
            hay.contains("turn off") ||
            hay.contains("выключ") ||
            hay.contains("перезагруз") ||
            hay.contains("отключ")
    }

    private fun isInputMethodWindow(event: AccessibilityEvent, pkg: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val type = runCatching {
                windows?.firstOrNull { it.id == event.windowId }?.type
            }.getOrNull()
            if (type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) return true
        }
        return isImePackage(pkg)
    }

    private fun isImePackage(pkg: String): Boolean {
        if (pkg.isEmpty()) return false
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabled = runCatching { imm?.enabledInputMethodList }.getOrNull().orEmpty()
        return enabled.any { it.packageName == pkg }
    }

    private fun isPermissionController(pkg: String): Boolean =
        pkg.contains("permissioncontroller", ignoreCase = true)

    private fun bringRingToFrontThrottled() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBringAt < 320L) return
        lastBringAt = now
        bringRingToFront()
    }

    private fun bringRingToFront() {
        val id = AlarmGuardState.alarmId
        if (!AlarmGuardState.ringing || id <= 0L) return
        val intent = AlarmRingActivity.createIntent(
            context = this,
            alarmId = id,
            snoozeCount = AlarmGuardState.snoozeCount,
            wakeCheck = AlarmGuardState.wakeCheck,
            scheduledAt = AlarmGuardState.scheduledAt,
        ).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun syncOverlay() {
        if (!AlarmGuardState.ringing || AlarmGuardState.ringActivityVisible) {
            hiddenSince = 0L
            removeOverlay()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (hiddenSince == 0L) hiddenSince = now

        // Let the system permission dialog and the keyboard work above the ringing screen.
        val activePkg = runCatching { rootInActiveWindow?.packageName?.toString().orEmpty() }
            .getOrDefault("")
        if (activePkg.contains("permissioncontroller", ignoreCase = true) || isImePackage(activePkg)) {
            removeOverlay()
            return
        }
        // Short grace period so a dialog or a quick return to the ringing activity is not covered.
        val shouldShow = now - hiddenSince >= 420L
        if (shouldShow) {
            if (overlayView == null) addOverlay()
        } else {
            removeOverlay()
        }
    }

    private fun addOverlay() {
        if (!::windowManager.isInitialized) return
        val dp = resources.displayMetrics.density
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F20A070B"))
            isClickable = true
            contentDescription = getString(R.string.guard_overlay_text)
            setOnClickListener { bringRingToFront() }
        }
        val label = TextView(this).apply {
            text = getString(R.string.guard_overlay_text)
            setTextColor(Color.WHITE)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding((36 * dp).toInt(), (36 * dp).toInt(), (36 * dp).toInt(), (36 * dp).toInt())
            isClickable = true
            setOnClickListener { bringRingToFront() }
        }
        root.addView(
            label,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER,
            ),
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            title = "GlassAlarm alarm guard"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        runCatching {
            windowManager.addView(root, params)
            overlayView = root
        }.onFailure {
            overlayView = null
        }
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        overlayView = null
        runCatching { windowManager.removeViewImmediate(view) }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        handler.removeCallbacks(syncRunnable)
        removeOverlay()
        if (instance === this) instance = null
        AlarmGuardState.onChange = null
    }

    companion object {
        @Volatile
        var instance: AlarmGuardService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, AlarmGuardService::class.java)
            val raw = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                )
            }.getOrNull() ?: return false
            return raw.split(':').any { entry ->
                val name = ComponentName.unflattenFromString(entry.trim())
                name == expected
            }
        }
    }
}