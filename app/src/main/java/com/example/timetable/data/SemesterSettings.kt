package com.example.timetable.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * 学期设置：学期名称、第一周周一的日期、学期总周数。
 * 只保存一行，id 固定为 1。
 */
@Entity(tableName = "semester_settings")
data class SemesterSettings(
    @PrimaryKey
    val id: Int = 1,
    val name: String,
    val firstWeekMondayEpochDay: Long,
    val totalWeeks: Int,
) {
    val firstWeekMonday: LocalDate
        get() = LocalDate.ofEpochDay(firstWeekMondayEpochDay)
}

fun LocalDate.mondayOfWeek(): LocalDate =
    with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/**
 * 计算某天属于第几周：第一周从 firstWeekMonday 所在的周一开始。
 * 返回值小于 1 表示还没开学，大于 totalWeeks 表示学期已结束。
 */
fun weekNumberFor(semester: SemesterSettings, date: LocalDate): Int {
    val firstMonday = semester.firstWeekMonday.mondayOfWeek()
    val dateMonday = date.mondayOfWeek()
    return ChronoUnit.WEEKS.between(firstMonday, dateMonday).toInt() + 1
}
