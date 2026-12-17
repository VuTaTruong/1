package com.vutaride.app.protection

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Applies the language selected inside VutaCallGuard to UI-independent components
 * such as receivers, workers and notification channels.
 */
object VutaLocale {
    fun wrap(context: Context): Context {
        val language = context.getSharedPreferences("vuta_ui", Context.MODE_PRIVATE)
            .getString("language", "vi")
            ?.takeIf { it == "vi" || it == "en" } ?: "vi"
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }
        return context.createConfigurationContext(configuration)
    }
}
