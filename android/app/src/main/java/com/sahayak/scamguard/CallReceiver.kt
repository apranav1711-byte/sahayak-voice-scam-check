package com.sahayak.scamguard

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.TelephonyManager

/**
 * A call starts ringing -> show the floating circle, but only if the caller is NOT a saved contact.
 * Android sends this broadcast twice: first without the number, then with it. Hidden/unknown numbers keep the circle.
 */
class CallReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                val saved = number != null && isSavedContact(context, number)
                android.util.Log.i("Sahayak", "RINGING numberKnown=${number != null} savedContact=$saved overlay=${Settings.canDrawOverlays(context)}")
                if (saved) BubbleService.hide(context)
                else if (Settings.canDrawOverlays(context)) BubbleService.show(context)
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                android.util.Log.i("Sahayak", "IDLE -> remove circle")
                BubbleService.hide(context)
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
