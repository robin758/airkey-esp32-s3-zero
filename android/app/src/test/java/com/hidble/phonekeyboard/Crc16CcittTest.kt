package com.hidble.phonekeyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class Crc16CcittTest {

    @Test
    fun standardCheckVectorMatches0x29B1() {
        val bytes = "123456789".toByteArray(Charsets.US_ASCII)
        assertEquals(0x29B1, Crc16Ccitt.compute(bytes))
    }

    @Test
    fun emptyAndSingleByteVectors() {
        assertEquals(0xFFFF, Crc16Ccitt.compute(ByteArray(0)))
        assertEquals(0xE1F0, Crc16Ccitt.compute(byteArrayOf(0x00)))
    }

    @Test
    fun sliceOffsetAndLengthMatchSubarray() {
        val padded = "XX123456789YY".toByteArray(Charsets.US_ASCII)
        assertEquals(0x29B1, Crc16Ccitt.compute(padded, offset = 2, length = 9))
    }

    @Test
    fun chineseUtf8MatchesExpectedDeterministically() {
        val sample = "患者男，SpO₂ 98%，kg/m²。".toByteArray(Charsets.UTF_8)
        val full = Crc16Ccitt.compute(sample)
        val withWrap = ByteArray(sample.size + 4)
        System.arraycopy(sample, 0, withWrap, 2, sample.size)
        assertEquals(full, Crc16Ccitt.compute(withWrap, offset = 2, length = sample.size))
    }
}
