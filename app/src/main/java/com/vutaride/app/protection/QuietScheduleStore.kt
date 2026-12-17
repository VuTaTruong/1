package com.vutaride.app.protection

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

/**
 * Independent quiet-time schedules.
 *
 * Weekly rules use ISO weekdays (Monday=1 ... Sunday=7).
 * A date-specific rule is anchored to its start date; overnight windows
 * continue into the following calendar date.
 */
object QuietScheduleStore {
    private const val PREFS = "vuta_schedule"
    private const val KEY_RULES = "rules_json"

    data class Rule(
        val id: String,
        val name: String,
        val enabled: Boolean,
        val startMinute: Int,
        val endMinute: Int,
        val weekdays: Set<Int> = emptySet(),
        val specificDate: String? = null
    ) {
        fun validate() {
            require(id.isNotBlank()) { "Thiếu mã lịch" }
            require(name.isNotBlank()) { "Tên lịch không được để trống" }
            require(startMinute in 0..1439 && endMinute in 0..1439) { "Giờ không hợp lệ" }
            require(weekdays.all { it in 1..7 }) { "Thứ áp dụng không hợp lệ" }
            specificDate?.let { LocalDate.parse(it) }
            require(specificDate != null || weekdays.isNotEmpty()) { "Chọn ít nhất một thứ hoặc một ngày cụ thể" }
        }
    }

    fun list(context: Context): List<Rule> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RULES, null)
        if (raw == null) return legacyRule(context)?.let { listOf(it) }.orEmpty()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val days = o.optJSONArray("weekdays") ?: JSONArray()
                    add(Rule(
                        id = o.getString("id"),
                        name = o.optString("name", "Lịch"),
                        enabled = o.optBoolean("enabled", true),
                        startMinute = o.getInt("startMinute"),
                        endMinute = o.getInt("endMinute"),
                        weekdays = (0 until days.length()).map { days.getInt(it) }.toSet(),
                        specificDate = o.optString("specificDate").takeIf { it.isNotBlank() }
                    ))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, rule: Rule) {
        rule.validate()
        val rules = list(context).filterNot { it.id == rule.id } + rule
        persist(context, rules)
    }

    fun delete(context: Context, id: String) {
        persist(context, list(context).filterNot { it.id == id })
    }

    fun isConfigured(context: Context): Boolean = list(context).any { it.enabled }

    fun isActive(context: Context, now: ZonedDateTime = ZonedDateTime.now()): Boolean {
        val rules = list(context).filter { it.enabled }
        if (rules.isEmpty()) return false
        return rules.any { isActive(it, now) }
    }

    internal fun isActive(rule: Rule, now: ZonedDateTime): Boolean {
        if (!rule.enabled) return false
        val today = now.toLocalDate()
        val minute = now.hour * 60 + now.minute
        val start = rule.startMinute
        val end = rule.endMinute

        if (rule.specificDate != null) {
            val anchor = try { LocalDate.parse(rule.specificDate) } catch (_: DateTimeParseException) { return false }
            if (start == end) return today == anchor
            return if (start < end) today == anchor && minute in start until end
            else (today == anchor && minute >= start) || (today == anchor.plusDays(1) && minute < end)
        }

        fun selected(date: LocalDate): Boolean = date.dayOfWeek.value in rule.weekdays
        if (start == end) return selected(today)
        return if (start < end) selected(today) && minute in start until end
        else {
            (selected(today) && minute >= start) ||
                (selected(today.minusDays(1)) && minute < end)
        }
    }

    private fun persist(context: Context, rules: List<Rule>) {
        val array = JSONArray()
        rules.forEach { rule ->
            rule.validate()
            val days = JSONArray()
            rule.weekdays.sorted().forEach(days::put)
            array.put(JSONObject()
                .put("id", rule.id)
                .put("name", rule.name)
                .put("enabled", rule.enabled)
                .put("startMinute", rule.startMinute)
                .put("endMinute", rule.endMinute)
                .put("weekdays", days)
                .put("specificDate", rule.specificDate ?: ""))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, array.toString()).apply()
    }

    /** One-time compatibility view of the pre-Fix7 single weekly schedule. */
    private fun legacyRule(context: Context): Rule? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.getBoolean("enabled", false)) return null
        val calendarDays = p.getStringSet("days", (1..7).map { it.toString() }.toSet()).orEmpty()
        // Old format: Calendar Sunday=1 ... Saturday=7. New format: ISO Monday=1 ... Sunday=7.
        val isoDays = calendarDays.mapNotNull { it.toIntOrNull() }.map {
            when (it) { 1 -> 7; in 2..7 -> it - 1; else -> 0 }
        }.filter { it in 1..7 }.toSet()
        return Rule(
            id = "legacy_default",
            name = "Lịch cũ",
            enabled = true,
            startMinute = p.getInt("start", 22 * 60),
            endMinute = p.getInt("end", 7 * 60),
            weekdays = isoDays
        )
    }
}
