package com.sahayak.scamguard

import org.junit.Test
import org.junit.Assert.*

class MicWindowTest {
    private val quiet=ShortArray(1600)
    private val speech=ShortArray(1600){ if (it%2==0) 100 else -100 }

    @Test fun silenceAndIsolatedClickAreNotSpeech() {
        val w=MicWindow()
        repeat(300){ assertFalse(w.append(quiet,1600)) }
        assertEquals(0,w.peak)
        w.append(ShortArray(1600){ if(it==400) Short.MAX_VALUE else 0 },1600)
        repeat(10){ w.append(quiet,1600) }
        assertNull(w.take())
    }

    @Test fun lowLevelSpeechGetsGainAndSecondPhraseIsIndependent() {
        val w=MicWindow()
        repeat(2) {
            repeat(5){ assertFalse(w.append(speech,1600)) }
            repeat(9){ assertFalse(w.append(quiet,1600)) }
            assertTrue(w.append(quiet,1600))
            val pcm=w.take()!!
            assertEquals(24000,pcm.size)
            assertTrue(pcm[0]>0.04f)
            assertTrue(pcm[1]<-0.04f)
        }
    }

    @Test fun partialFramesAndFullScaleStayBounded() {
        val w=MicWindow()
        val loud=ShortArray(1599){Short.MIN_VALUE}
        repeat(320){
            if(w.append(loud,loud.size)) {
                val pcm=w.take()!!
                assertTrue(pcm.size<=128000)
                assertEquals(-1f,pcm[0],0f)
            }
        }
    }
}
