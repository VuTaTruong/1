package com.vutaride.app.protection

import java.util.Locale
import android.content.Context

/** Offline Vietnamese-first rule engine. It flags patterns; it does not prove fraud. */
data class SmsRisk(val score: Int, val level: String, val reasons: List<String>, val urls: List<String>)

object SmsScamAnalyzer {
    private data class PatternRule(val regex: Regex, val score: Int, val resourceId: Int, val fallbackVi: String)
    private val patterns = listOf(
        PatternRule(Regex("\\b(otp|mã xác thực|mã bảo mật)\\b", RegexOption.IGNORE_CASE), 25, com.vutaride.app.R.string.sms_reason_otp, "Nhắc đến OTP hoặc mã xác thực"),
        PatternRule(Regex("(chuyển khoản|chuyển tiền|nộp phí|đóng phí)", RegexOption.IGNORE_CASE), 25, com.vutaride.app.R.string.sms_reason_money, "Yêu cầu chuyển tiền hoặc nộp phí"),
        PatternRule(Regex("(tài khoản.*(khóa|đóng băng)|xác minh.*tài khoản)", RegexOption.IGNORE_CASE), 20, com.vutaride.app.R.string.sms_reason_account, "Tạo áp lực xác minh hoặc khóa tài khoản"),
        PatternRule(Regex("(trúng thưởng|nhận quà|hoàn tiền|cơ hội cuối)", RegexOption.IGNORE_CASE), 15, com.vutaride.app.R.string.sms_reason_reward, "Nội dung thúc giục nhận thưởng hoặc hoàn tiền"),
        PatternRule(Regex("(công an|tòa án|viện kiểm sát).*(xử lý|điều tra|lệnh bắt)", RegexOption.IGNORE_CASE), 30, com.vutaride.app.R.string.sms_reason_authority, "Có dấu hiệu giả danh cơ quan chức năng"),
        PatternRule(Regex("(cài đặt|tải).{0,20}\\.apk", RegexOption.IGNORE_CASE), 30, com.vutaride.app.R.string.sms_reason_apk, "Yêu cầu cài đặt tệp APK")
    )
    private val urlRegex = Regex("https?://[^\\s<>\\\"]+|www\\.[^\\s<>\\\"]+", RegexOption.IGNORE_CASE)

    fun analyze(body: String, context: Context? = null): SmsRisk {
        val text = body.lowercase(Locale.ROOT)
        val localized = context?.let { VutaLocale.wrap(it) }
        fun reason(id: Int, fallback: String): String = localized?.getString(id) ?: fallback
        var score = 0
        val reasons = mutableListOf<String>()
        patterns.forEach { rule -> if (rule.regex.containsMatchIn(text)) { score += rule.score; reasons += reason(rule.resourceId, rule.fallbackVi) } }
        val urls = urlRegex.findAll(body).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().take(10).toList()
        if (urls.isNotEmpty()) {
            score += 20
            reasons += reason(com.vutaride.app.R.string.sms_reason_url, "Tin nhắn có đường dẫn cần kiểm tra")
            if (urls.any { it.endsWith(".apk", true) }) { score += 20; reasons += reason(com.vutaride.app.R.string.sms_reason_url_apk, "Đường dẫn có dấu hiệu trỏ tới APK") }
        }
        score = score.coerceIn(0, 100)
        val level = when { score >= 80 -> "CRITICAL"; score >= 60 -> "HIGH"; score >= 30 -> "MEDIUM"; else -> "LOW" }
        if (reasons.isEmpty()) reasons += reason(com.vutaride.app.R.string.sms_reason_no_signal, "Không phát hiện mẫu lừa đảo phổ biến trong bộ quy tắc cục bộ")
        return SmsRisk(score, level, reasons, urls)
    }
}
