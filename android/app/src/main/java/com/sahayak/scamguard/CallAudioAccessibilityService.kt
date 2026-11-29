package com.sahayak.scamguard

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Does nothing on screen. Its only job: while enabled, Android treats Sahayak as an accessibility app, which is
 * allowed to keep using the microphone during a phone call (normal apps are silenced). It never reads the screen.
 */
class CallAudioAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
