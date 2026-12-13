package com.sahayak.scamguard

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.telecom.Call
import android.telecom.CallScreeningService
import java.security.MessageDigest

object Reputation {
    private var screened: String? = null
    private var failed = false
    private var until = 0L

    fun key(raw: String?): String? {
        val number = raw?.let { familyNumber(android.telephony.PhoneNumberUtils.stripSeparators(it)) } ?: return null
        return MessageDigest.getInstance("SHA-256").digest(number.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun screen(raw: String?, rejected: Boolean) {
        screened = key(raw)
        failed = rejected
        until = SystemClock.elapsedRealtime()+15000
    }

    fun current(number: String?) = key(number) ?: if (number==null && SystemClock.elapsedRealtime()<until) screened else null
    fun clear() { screened=null; failed=false; until=0 }
    fun prefs(c:Context) = c.getSharedPreferences("caller_checks",0)
    fun status(c:Context,key:String?): String {
        if (key==null) return "unrated"
        val prefs=prefs(c)
        return when {
            prefs.getBoolean(key,false) -> "marked"
            key==screened && failed -> "failed"
            System.currentTimeMillis()-prefs.getLong("syncTime",0) in 0L..604800000L &&
                prefs.getStringSet("approved",emptySet())!!.contains(key) -> "community"
            else -> "unrated"
        }
    }
}

/** Advisory only. Never wait for the network, silence or reject a call. */
class ScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        if (Build.VERSION.SDK_INT < 29 || details.callDirection != Call.Details.DIRECTION_INCOMING) return
        try {
            Reputation.screen(details.handle?.schemeSpecificPart, Build.VERSION.SDK_INT>=30 &&
                details.callerNumberVerificationStatus == android.telecom.Connection.VERIFICATION_STATUS_FAILED)
        } finally {
            respondToCall(details,CallResponse.Builder().build())
        }
    }
}
