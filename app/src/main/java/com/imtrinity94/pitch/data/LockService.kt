package com.imtrinity94.pitch.data

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/** Exists only to turn the screen off on a double tap. It asks for no events and cannot read the screen. */
class LockService : AccessibilityService() {
    override fun onServiceConnected() { service = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { if (service === this) service = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        private var service: LockService? = null
        val supported get() = Build.VERSION.SDK_INT >= 28

        fun allowed(c: Context): Boolean =
            Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':')
                .any { ComponentName.unflattenFromString(it)?.packageName == c.packageName }

        /** Locks like the power button does, so a fingerprint or face still unlocks. */
        fun lock(): Boolean = Build.VERSION.SDK_INT >= 28 && service?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
    }
}
