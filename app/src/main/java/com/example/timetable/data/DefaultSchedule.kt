package com.example.timetable.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

/** 默认作息时间表和学期设置，用于新安装以及从旧版本迁移。 */
object DefaultSchedule {
    const val DEFAULT_TOTAL_WEEKS = 16
    const val DEFAULT_WEEKS_TEXT = "1-16"

    val PERIODS: List<Period> = listOf(
        Period(1, 8 * 60, 8 * 60 + 45),
        Period(2, 8 * 60 + 55, 9 * 60 + 40),
        Period(3, 10 * 60, 10 * 60 + 45),
        Period(4, 10 * 60 + 55, 11 * 60 + 40),
        Period(5, 14 * 60, 14 * 60 + 45),
        Period(6, 14 * 60 + 55, 15 * 60 + 40),
        Period(7, 16 * 60, 16 * 60 + 45),
        Period(8, 16 * 60 + 55, 17 * 60 + 40),
        Period(9, 19 * 60, 19 * 60 + 45),
        Period(10, 19 * 60 + 55, 20 * 60 + 40),
        Period(11, 20 * 60 + 50, 21 * 60 + 35),
        Period(12, 21 * 60 + 45, 22 * 60 + 30),
    )

    fun defaultSemester(today: LocalDate = LocalDate.now()): SemesterSettings {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return SemesterSettings(
            id = 1,
            name = defaultSemesterName(today),
            firstWeekMondayEpochDay = monday.toEpochDay(),
            totalWeeks = DEFAULT_TOTAL_WEEKS,
        )
    }

    private fun defaultSemesterName(today: LocalDate): String {
        val year = today.year
        return when {
            today.monthValue >= 8 -> "${year}-${year + 1} 第一学期"
            today.monthValue <= 1 -> "${year - 1}-${year} 第一学期"
            else -> "${year - 1}-${year} 第二学期"
        }
    }

    fun defaultWeeksMask(): Long {
        var mask = 0L
        for (week in 1..DEFAULT_TOTAL_WEEKS) {
            mask = mask or (1L shl (week - 1))
        }
        return mask
    }

    /** 旧版本课程只保存了分钟数，迁移时把开始时间映射到最近的节次开始时间。 */
    fun nearestStartPeriod(minute: Int): Int =
        PERIODS.minByOrNull { abs(it.startMinute - minute) }?.number ?: 1

    /** 旧版本课程只保存了分钟数，迁移时把结束时间映射到最近的节次结束时间。 */
    fun nearestEndPeriod(minute: Int): Int =
        PERIODS.minByOrNull { abs(it.endMinute - minute) }?.number ?: PERIODS.last().number
}
