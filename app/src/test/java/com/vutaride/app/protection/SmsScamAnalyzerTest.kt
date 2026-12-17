package com.vutaride.app.protection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsScamAnalyzerTest {
    @Test fun detectsOtpAndLinkSignals() {
        val result = SmsScamAnalyzer.analyze("Thong bao tai khoan bi khoa, xac minh tai https://fake.example va cung cap OTP")
        assertTrue(result.score >= 30)
        assertTrue(result.urls.isNotEmpty())
        assertTrue(result.reasons.isNotEmpty())
    }

    @Test fun benignMessageHasLowRisk() {
        val result = SmsScamAnalyzer.analyze("Chuc ban mot ngay tot lanh")
        assertEquals("LOW", result.level)
        assertEquals(0, result.score)
    }
}
