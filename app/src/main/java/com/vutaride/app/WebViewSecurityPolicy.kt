package com.vutaride.app

import java.net.URI
import java.util.Locale

/** Security policy for sensitive WebView capabilities used by the in-app Maps page. */
object WebViewSecurityPolicy {
    /**
     * Location is granted only to HTTPS pages served by Google-owned hosts.
     * Exact suffix matching prevents lookalike hosts such as google.com.attacker.test.
     */
    fun allowsMapGeolocation(origin: String?): Boolean {
        if (origin.isNullOrBlank()) return false
        val uri = runCatching { URI(origin) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.rawUserInfo != null || uri.port !in listOf(-1, 443)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host == "google.com" || host.endsWith(".google.com")
    }

    /** Waze location is limited to HTTPS Waze-owned hosts, never arbitrary embedded pages. */
    fun allowsWazeGeolocation(origin: String?): Boolean {
        if (origin.isNullOrBlank()) return false
        val uri = runCatching { URI(origin) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.rawUserInfo != null || uri.port !in listOf(-1, 443)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host == "waze.com" || host.endsWith(".waze.com")
    }
}
