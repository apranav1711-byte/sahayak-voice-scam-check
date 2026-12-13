package com.sahayak.scamguard

import org.junit.Assert.assertEquals
import org.junit.Test

class SharedPhraseTest {
    @Test fun matchesWebFixtures() {
        requireNotNull(javaClass.getResourceAsStream("/phrases.tsv")).bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val (expected, text) = line.split('\t')
                assertEquals(text, expected, Analyzer.analyze(text).verdict.name.lowercase())
            }
        }
    }
}
