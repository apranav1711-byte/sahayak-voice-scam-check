package com.sahayak.scamguard

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.TelephonyManager
import java.util.concurrent.Executors

/** Numbered and anonymous PHONE_STATE broadcasts can arrive in either order. */
class CallReceiver : BroadcastReceiver() {
    companion object {
        private val main = Handler(Looper.getMainLooper())
        private val lookup = Executors.newSingleThreadExecutor()
        private val state = RingState()
    }

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_IDLE -> {
                state.idle()
                Reputation.clear()
                BubbleService.hide(context)
            }
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)?.takeIf { it.isNotBlank() }
                val ticket = state.ringing(number != null) ?: return
                val pending = goAsync()
                val app = context.applicationContext
                fun update(saved: Boolean) {
                    try {
                        if (!state.current(ticket)) return
                        if (saved) BubbleService.hide(app)
                        else if (Settings.canDrawOverlays(app)) {
                            // Background starts may be denied by the OS. Manual checks remain available.
                            runCatching { BubbleService.show(app, caller = Reputation.current(number)) }
                        }
                    } finally { pending.finish() }
                }
                if (number == null) main.postDelayed({ update(false) },650)
                else lookup.execute {
                    val saved = isSavedContact(app,number)
                    main.post { update(saved) }
                }
            }
        }
    }

    private fun isSavedContact(context: Context, number: String): Boolean {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return false
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.moveToFirst() } ?: false
        } catch (_: Exception) { false }
    }
}
