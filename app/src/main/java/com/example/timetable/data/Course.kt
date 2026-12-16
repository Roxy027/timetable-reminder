package com.example.timetable.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 一条记录代表“每周固定一次课”。
 * 上课时间不再直接保存，而是保存“起始节次/结束节次”，实际时间由作息时间表（Period）提供。
 * 周次同时保存可读文本和位图（weeksMask），位图用于判断某一周是否生效。
 */
@Entity(tableName = "courses")
data class Course(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val teacher: String = "",
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val weeksText: String,
    val weeksMask: Long,
    val location: String,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 30,
) {
    val periodText: String
        get() = periodRangeText(startPeriod, endPeriod)

    val weeksLabel: String
        get() = weeksDisplayText(weeksText)

    val reminderText: String
        get() = if (reminderEnabled) "提前 $reminderMinutesBefore 分钟提醒" else "不提醒"
}

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatMinute(minute: Int): String =
    LocalTime.of(minute / 60, minute % 60).format(TIME_FORMATTER)

fun weekDayLabel(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "未知"
}
