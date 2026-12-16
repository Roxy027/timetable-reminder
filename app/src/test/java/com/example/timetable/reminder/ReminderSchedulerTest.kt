package com.example.timetable.reminder

import com.example.timetable.data.Course
import com.example.timetable.data.WeekRuleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    // 2026-12-14 是周一，作为学期第一周周一
    private val firstMonday: LocalDate = LocalDate.of(2026, 12, 14)
    private val defaultMask: Long = WeekRuleParser.parse("1-16", 16).mask

    private fun zdt(date: LocalDate, hour: Int, minute: Int): ZonedDateTime =
        date.atTime(hour, minute).atZone(zone)

    private fun weekMonday(week: Int): LocalDate =
        firstMonday.plusWeeks((week - 1).toLong())

    private fun course(
        day: DayOfWeek = DayOfWeek.MONDAY,
        weeksMask: Long = defaultMask,
        reminderMinutesBefore: Int = 30,
    ) = Course(
        id = 1L,
        name = "测试课程",
        teacher = "张老师",
        dayOfWeek = day.value,
        startPeriod = 1,
        endPeriod = 2,
        weeksText = "1-16",
        weeksMask = weeksMask,
        location = "A101",
        reminderEnabled = true,
        reminderMinutesBefore = reminderMinutesBefore,
    )

    @Test
    fun sameDayBeforeReminderTime_triggersToday() {
        val now = zdt(weekMonday(1), 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(1), 7, 30), trigger)
    }

    @Test
    fun exactlyAtTriggerTime_movesToNextWeek() {
        val now = zdt(weekMonday(1), 7, 30)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(2), 7, 30), trigger)
    }

    @Test
    fun triggerInThePastThisWeek_movesToNextWeek() {
        val now = zdt(weekMonday(1), 8, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(2), 7, 30), trigger)
    }

    @Test
    fun laterWeekday_triggersThisWeek() {
        val now = zdt(weekMonday(1), 10, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(day = DayOfWeek.WEDNESDAY),
            periodStartMinute = 10 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(firstMonday.plusDays(2), 9, 30), trigger)
    }

    @Test
    fun earlyMondayClass_beforeSemester_reminderFallsOnPreviousSundayEvening() {
        // 学期还没开始：周日 23:00，周一第 1 周 00:15 的课，提前 30 分钟 -> 周日 23:45
        val now = zdt(firstMonday.minusDays(1), 23, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 15,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(firstMonday.minusDays(1), 23, 45), trigger)
    }

    @Test
    fun earlyMondayClass_afterSundayReminderTime_movesToNextWeek() {
        // 周一 00:05，周一本周 00:15 的课的触发点在上一个周日 23:45，已经过去
        val now = zdt(weekMonday(1), 0, 5)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 15,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(2).minusDays(1), 23, 45), trigger)
    }

    @Test
    fun onlyWeeksInMaskTrigger() {
        val start = weekMonday(1)
        val mask = (1L shl (2 - 1)) or (1L shl (4 - 1)) // 只在第 2、4 周
        val now = zdt(start, 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(weeksMask = mask),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(2), 7, 30), trigger)
    }

    @Test
    fun noMatchingFutureWeek_returnsNull() {
        val onlyWeek1 = 1L
        val now = zdt(weekMonday(2), 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(weeksMask = onlyWeek1),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertNull(trigger)
    }

    @Test
    fun weekBeyondTotalWeeks_isIgnored() {
        val week17 = 1L shl (17 - 1)
        val now = zdt(weekMonday(1), 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(weeksMask = week17),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertNull(trigger)
    }

    @Test
    fun afterSemesterEnd_returnsNull() {
        val now = zdt(weekMonday(17), 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertNull(trigger)
    }

    @Test
    fun zeroLeadTime_triggersAtPeriodStart() {
        val now = zdt(weekMonday(1), 7, 0)
        val trigger = ReminderScheduler.computeNextTrigger(
            course = course(reminderMinutesBefore = 0),
            periodStartMinute = 8 * 60,
            firstWeekMonday = firstMonday,
            totalWeeks = 16,
            now = now,
        )
        assertEquals(zdt(weekMonday(1), 8, 0), trigger)
    }
}
