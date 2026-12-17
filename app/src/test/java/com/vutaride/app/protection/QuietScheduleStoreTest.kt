package com.vutaride.app.protection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class QuietScheduleStoreTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test fun weeklyDaytimeWindowMatchesOnlySelectedDayAndTime() {
        val rule = QuietScheduleStore.Rule("r1", "Họp", true, 9 * 60, 11 * 60, setOf(1))
        assertTrue(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone))) // Monday
        assertFalse(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 8, 10, 0, 0, 0, zone))) // Tuesday
        assertFalse(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 7, 11, 0, 0, 0, zone)))
    }

    @Test fun overnightWindowUsesPreviousDayAsAnchor() {
        val rule = QuietScheduleStore.Rule("r2", "Ngủ", true, 22 * 60, 7 * 60, setOf(1))
        assertTrue(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 7, 23, 0, 0, 0, zone)))
        assertTrue(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 8, 6, 30, 0, 0, zone)))
        assertFalse(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone)))
    }

    @Test fun dateSpecificOvernightRuleDoesNotRepeatWeekly() {
        val rule = QuietScheduleStore.Rule("r3", "Cuộc họp", true, 18 * 60, 2 * 60, emptySet(), "2026-12-10")
        assertTrue(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 11, 1, 0, 0, 0, zone)))
        assertFalse(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 18, 1, 0, 0, 0, zone)))
    }

    @Test fun equalStartAndEndMeansFullSelectedDay() {
        val rule = QuietScheduleStore.Rule("r4", "Cả ngày", true, 0, 0, setOf(7))
        assertTrue(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 6, 23, 59, 0, 0, zone)))
        assertFalse(QuietScheduleStore.isActive(rule, ZonedDateTime.of(2026, 12, 7, 12, 0, 0, 0, zone)))
    }
}
