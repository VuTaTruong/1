package com.vutaride.app

import java.text.Normalizer

/** Maps explicit Vietnamese voice phrases to safe, read-only navigation actions. */
enum class VoiceCommand { OPEN_RIDE, OPEN_MAP, OPEN_SAFETY, OPEN_EMERGENCY, OPEN_MUSIC, OPEN_DASHBOARD, READ_STATUS, UNKNOWN }

object VoiceCommandRouter {
    fun resolve(transcript: String): VoiceCommand {
        val normalized = Normalizer.normalize(transcript.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
        if (normalized.isBlank()) return VoiceCommand.UNKNOWN
        return when {
            listOf("mo ban do", "ban do", "dieu huong", "navigation").any(normalized::contains) -> VoiceCommand.OPEN_MAP
            listOf("mo nhac", "nhac", "music").any(normalized::contains) -> VoiceCommand.OPEN_MUSIC
            listOf("mo khan cap", "trung tam khan cap", "goi khan cap", "sos").any(normalized::contains) -> VoiceCommand.OPEN_EMERGENCY
            listOf("mo an toan", "trung tam an toan").any(normalized::contains) -> VoiceCommand.OPEN_SAFETY
            listOf("mo dashboard", "bang dieu khien", "cockpit").any(normalized::contains) -> VoiceCommand.OPEN_DASHBOARD
            listOf("mo the thao", "the thao", "hanh trinh", "chuyen di").any(normalized::contains) -> VoiceCommand.OPEN_RIDE
            listOf("doc trang thai", "trang thai", "toc do hien tai").any(normalized::contains) -> VoiceCommand.READ_STATUS
            else -> VoiceCommand.UNKNOWN
        }
    }
}
