package com.sahayak.scamguard

import org.junit.Assert.*
import org.junit.Test

class RegressionTest {
    @Test fun shortSecretsAndSpokenInitials() {
        for (s in listOf("OTP","O T P","O.T.P","PIN","ओ टी पी","ওটিপি","ఓటీపీ","ஓடிபி","O\u200bTP"))
            assertEquals(s,Verdict.UNSURE,Analyzer.analyze(s).verdict)
    }

    @Test fun adviceCannotCancelDemand() {
        for (s in listOf("Never share your OTP. Tell me your OTP.", "Do not share with anyone, send me the PIN",
            "किसी को न बताएं, मुझे ओटीपी बताओ")) {
            assertEquals(Verdict.SCAM,Analyzer.analyze(s).verdict)
        }
    }

    @Test fun genuineAdviceAcrossScripts() {
        for (s in listOf("Don’t share your OTP", "OTP सांगू नका", "OTP பகிர வேண்டாம்", "OTP చెప్పవద్దు",
            "OTP শেয়ার করবেন না","ओटीपी किसी को न बताएं")) {
            assertTrue(s,Analyzer.analyze(s).genuineWarning)
            assertEquals(s,Verdict.SAFE,Analyzer.analyze(s).verdict)
        }
    }

    @Test fun shortReportsAndDuplicateSignals() {
        assertEquals(Verdict.UNSURE,Analyzer.analyze("link").verdict)
        assertEquals(Verdict.UNSURE,Analyzer.analyze("money").verdict)
        assertEquals(2,Analyzer.analyze("OTP pin OTP").score)
        assertEquals(15,Analyzer.analyze("bank se bol kyc block abhi otp").score)
        assertEquals(Verdict.LISTENING,Analyzer.analyze("  ").verdict)
    }

    @Test fun purposeBeforeVerdict() {
        assertEquals("purpose",Analyzer.analyze("OTP").context)
        assertEquals("parcelCheck",Analyzer.analyze("Amazon delivery OTP").context)
        assertEquals("parcelCheck",Analyzer.analyze("डिलीवरी ओटीपी").context)
        assertEquals("rideCheck",Analyzer.analyze("Uber trip PIN").context)
        for (text in listOf("bank OTP","login OTP","delivery bank OTP","Uber UPI pin",
            "install this application for a refund","send money immediately my friend is in hospital")) {
            assertEquals(text,Verdict.SCAM,Analyzer.analyze(text).verdict)
        }
    }

    @Test fun familyNumbers() {
        assertEquals("919876543210",familyNumber("98765 43210"))
        assertEquals("919876543210",familyNumber("+91 98765-43210"))
        assertEquals("12125550100",familyNumber("+1 (212) 555-0100"))
        for (n in listOf("","abc","12","++919876543210","foo9876543210")) assertNull(familyNumber(n))
    }

    @Test fun anonymousThenNumberThenIdle() {
        val state=RingState()
        val anonymous=state.ringing(false)!!
        assertTrue(state.current(anonymous))
        val numbered=state.ringing(true)!!
        assertFalse(state.current(anonymous))
        assertTrue(state.current(numbered))
        state.idle()
        assertFalse(state.current(numbered))
        assertNotNull(state.ringing(false))
    }

    @Test fun lateAnonymousBroadcastCannotUndoContactLookup() {
        val state=RingState()
        val numbered=state.ringing(true)!!
        assertNull(state.ringing(false))
        assertTrue(state.current(numbered))
    }
}
