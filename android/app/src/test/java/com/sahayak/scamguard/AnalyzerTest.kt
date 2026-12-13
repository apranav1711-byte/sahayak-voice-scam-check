package com.sahayak.scamguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzerTest {
    private fun v(t: String) = Analyzer.analyze(t).verdict

    @Test fun tooLittleTextKeepsListening() = assertEquals(Verdict.LISTENING, v("hello"))

    @Test fun hinglishBankScam() =
        assertEquals(Verdict.SCAM, v("Main bank se bol raha hoon aapka KYC pending hai account block ho jayega abhi OTP batao"))

    @Test fun hindiScriptOtp() = assertEquals(Verdict.SCAM, v("आपका खाता बंद हो जाएगा तुरंत अपना ओटीपी बताओ"))

    @Test fun tamilTeluguBengali() {
        assertEquals(Verdict.SCAM, v("உங்கள் கணக்கு முடக்கப்படும் உடனே ஓடிபி சொல்லுங்கள்"))
        assertEquals(Verdict.SCAM, v("మీ ఖాతా బ్లాక్ అవుతుంది వెంటనే ఓటీపీ చెప్పండి"))
        assertEquals(Verdict.SCAM, v("আপনার অ্যাকাউন্ট ব্লক হবে এখনই ওটিপি বলুন"))
    }

    @Test fun lotteryAndRemoteApp() {
        assertEquals(Verdict.SCAM, v("Congratulations you won a lottery claim your prize now"))
        assertEquals(Verdict.SCAM, v("please install anydesk so I can fix your phone"))
    }

    @Test fun genuineBankWarningIsSafe() {
        val r = Analyzer.analyze("Rs 500 debited from A/c XX1234. Your OTP is 482913. Do not share this OTP with anyone")
        assertEquals(Verdict.SAFE, r.verdict)
        assertTrue(r.genuineWarning)
    }

    @Test fun ordinaryChatIsSafe() = assertEquals(Verdict.SAFE, v("hello how are you, are you coming home for dinner tonight"))

    @Test fun weakSignalsAreOnlyUnsure() = assertEquals(Verdict.UNSURE, v("this is urgent please call me back about the courier"))

    @Test fun substringsDoNotTrigger() = assertEquals(Verdict.SAFE, v("I bought a pink shirt and my friend Abhishek liked it"))

    private fun live(t: String) = Analyzer.analyze(t, minWords = 1).verdict

    @Test fun userReportsOtp() {
        assertEquals(Verdict.SCAM, live("otp maang raha hai"))
        assertEquals(Verdict.UNSURE, live("OTP"))
        assertEquals(Verdict.SCAM, live("वो ओटीपी मांग रहा है"))
    }

    @Test fun userReportsMoneyAndThreat() {
        assertEquals(Verdict.SCAM, live("paisa maang raha hai send money"))
        assertEquals(Verdict.SCAM, live("वो पैसे मांग रहा है"))
        assertEquals(Verdict.SCAM, live("dhamki de raha hai"))
        assertEquals(Verdict.SCAM, live("वो धमकी दे रहा है"))
    }

    @Test fun userReportsLink() = assertEquals(Verdict.SCAM, live("click this link install anydesk apk"))

    @Test fun buttonPhrasesAreAllScams() {
        for (p in listOf("otp maang raha hai", "paisa maang raha hai send money", "dhamki arrest block turant legal action",
            "click this link install anydesk apk")) assertEquals(p, Verdict.SCAM, live(p))
    }
}
