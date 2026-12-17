package com.vutaride.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewSecurityPolicyTest {
    @Test fun allowsGoogleMapsHttpsOrigins() {
        assertTrue(WebViewSecurityPolicy.allowsMapGeolocation("https://www.google.com"))
        assertTrue(WebViewSecurityPolicy.allowsMapGeolocation("https://maps.google.com/maps"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://maps.google.co.uk"))
    }

    @Test fun rejectsInsecureAndLookalikeOrigins() {
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("http://www.google.com"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://google.com.attacker.test"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://notgoogle.com"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://www.youtube.com"))
    }

    @Test fun allowsOnlySecureWazeOwnedOrigins() {
        assertTrue(WebViewSecurityPolicy.allowsWazeGeolocation("https://www.waze.com/live-map"))
        assertTrue(WebViewSecurityPolicy.allowsWazeGeolocation("https://embed.waze.com/"))
        assertFalse(WebViewSecurityPolicy.allowsWazeGeolocation("http://www.waze.com"))
        assertFalse(WebViewSecurityPolicy.allowsWazeGeolocation("https://waze.com.attacker.test"))
        assertFalse(WebViewSecurityPolicy.allowsWazeGeolocation("https://www.google.com"))
    }

    @Test fun rejectsMalformedOrCredentialBearingOrigins() {
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation(null))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("not a url"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://user:pass@www.google.com"))
        assertFalse(WebViewSecurityPolicy.allowsMapGeolocation("https://www.google.com:8443"))
    }
}
