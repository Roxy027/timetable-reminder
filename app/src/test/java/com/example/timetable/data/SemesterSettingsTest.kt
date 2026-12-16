package com.example.timetable.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SemesterSettingsTest {

    private val firstMonday = LocalDate.of(2026, 12, 14) // 周一

    private val semester = SemesterSettings(
        id = 1,
        name = "测试学期",
        firstWeekMondayEpochDay = firstMonday.toEpochDay(),
        totalWeeks = 16,
    )

    @Test
    fun firstMonday_isWeek1() {
        assertEquals(1, weekNumberFor(semester, firstMonday))
    }

    @Test
    fun sundayOfFirstWeek_isStillWeek1() {
        assertEquals(1, weekNumberFor(semester, firstMonday.plusDays(6)))
    }

    @Test
    fun nextMonday_isWeek2() {
        assertEquals(2, weekNumberFor(semester, firstMonday.plusWeeks(1)))
    }

    @Test
    fun dayBeforeSemester_isWeek0() {
        assertEquals(0, weekNumberFor(semester, firstMonday.minusDays(1)))
    }

    @Test
    fun weekAfterTotalWeeks_isWeek17() {
        assertEquals(17, weekNumberFor(semester, firstMonday.plusWeeks(16)))
    }
}
