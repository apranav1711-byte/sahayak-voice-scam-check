package com.sahayak.scamguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.telephony.TelephonyManager

/** A call starts ringing -> show the floating circle. Call ends -> remove it. */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING ->
                if (Settings.canDrawOverlays(context)) BubbleService.show(context)
            TelephonyManager.EXTRA_STATE_IDLE -> BubbleService.hide(context)
        }
    }
}
