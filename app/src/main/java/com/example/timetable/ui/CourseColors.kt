package com.example.timetable.ui

import androidx.compose.ui.graphics.Color

/** 课表卡片使用的浅色背景，配合深色文字保证对比度。 */
private val CoursePalette = listOf(
    Color(0xFFBBDEFB),
    Color(0xFFC8E6C9),
    Color(0xFFFFE0B2),
    Color(0xFFE1BEE7),
    Color(0xFFFFCDD2),
    Color(0xFFB2DFDB),
    Color(0xFFFFF9C4),
    Color(0xFFD1C4E9),
)

/** 按课程 id 取一个固定的颜色，同一门课在列表/课表中颜色一致。 */
fun courseColorFor(courseId: Long): Color {
    val safeId = if (courseId <= 0L) 1L else courseId
    val index = ((safeId - 1L) % CoursePalette.size).toInt()
    return CoursePalette[index]
}
