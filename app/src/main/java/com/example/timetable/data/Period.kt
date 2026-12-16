package com.example.timetable.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 每天的第 number 节（1..12）的开始/结束时间，保存为当天分钟数。
 */
@Entity(tableName = "periods")
data class Period(
    @PrimaryKey
    val number: Int,
    val startMinute: Int,
    val endMinute: Int,
)

fun periodRangeText(startPeriod: Int, endPeriod: Int): String =
    if (startPeriod == endPeriod) {
        "第${startPeriod}节"
    } else {
        "第${startPeriod}-${endPeriod}节"
    }

fun periodTimeRangeText(
    periods: List<Period>,
    startPeriod: Int,
    endPeriod: Int,
): String? {
    val start = periods.firstOrNull { it.number == startPeriod }?.startMinute ?: return null
    val end = periods.firstOrNull { it.number == endPeriod }?.endMinute ?: return null
    return "${formatMinute(start)} - ${formatMinute(end)}"
}
