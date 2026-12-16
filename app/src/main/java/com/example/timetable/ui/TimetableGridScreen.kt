package com.example.timetable.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timetable.R
import com.example.timetable.data.Course
import com.example.timetable.data.Period
import com.example.timetable.data.SemesterSettings
import com.example.timetable.data.formatMinute
import com.example.timetable.data.periodTimeRangeText
import com.example.timetable.data.weekDayLabel
import com.example.timetable.data.weekNumberFor
import com.example.timetable.data.weeksMaskContains
import java.time.LocalDate

private data class GridGroup(val label: String, val periods: IntRange)

/** 大节分组：1-4、5-7、8-9、10-12。 */
private val GridGroups = listOf(
    GridGroup("1-4节", 1..4),
    GridGroup("5-7节", 5..7),
    GridGroup("8-9节", 8..9),
    GridGroup("10-12节", 10..12),
)

private val DayHeaderHeight = 34.dp
private val GroupHeaderHeight = 20.dp
private val PeriodRowHeight = 58.dp
private val PeriodLabelWidth = 40.dp
private val MinLaneWidth = 40.dp
private val GridTextColor = Color(0xFF1B1B1F)

private data class LaidOutCourse(val course: Course, val lane: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableGridScreen(
    courses: List<Course>,
    periods: List<Period>,
    semester: SemesterSettings,
    onEditCourse: (Course) -> Unit,
) {
    val thisWeek = weekNumberFor(semester, LocalDate.now())
    var selectedWeek by rememberSaveable {
        mutableStateOf(thisWeek.takeIf { it in 1..semester.totalWeeks } ?: 1)
    }
    var overview by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var detailCourse by remember { mutableStateOf<Course?>(null) }

    LaunchedEffect(semester.totalWeeks) {
        if (selectedWeek > semester.totalWeeks) {
            selectedWeek = semester.totalWeeks.coerceAtLeast(1)
        }
    }

    val visibleCourses = if (overview) {
        courses
    } else {
        courses.filter { course ->
            selectedWeek in 1..semester.totalWeeks &&
                weeksMaskContains(course.weeksMask, selectedWeek)
        }
    }

    val currentWeekLabel = when {
        thisWeek in 1..semester.totalWeeks -> "当前第 $thisWeek 周"
        thisWeek < 1 -> "尚未开学"
        else -> "本学期已结束"
    }
    val viewLabel = when {
        overview -> "全局总览"
        selectedWeek == thisWeek -> "第 $selectedWeek 周（本周）"
        else -> "第 $selectedWeek 周"
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("周课表") }) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = semester.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = currentWeekLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (!overview && selectedWeek > 1) selectedWeek -= 1
                        },
                        enabled = !overview && selectedWeek > 1,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "上一周",
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = viewLabel,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_drop_down),
                                contentDescription = null,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("全局总览") },
                                onClick = {
                                    overview = true
                                    menuExpanded = false
                                },
                            )
                            for (week in 1..semester.totalWeeks) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (week == thisWeek) {
                                                "第 $week 周（本周）"
                                            } else {
                                                "第 $week 周"
                                            },
                                        )
                                    },
                                    onClick = {
                                        selectedWeek = week
                                        overview = false
                                        menuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (!overview && selectedWeek < semester.totalWeeks) selectedWeek += 1
                        },
                        enabled = !overview && selectedWeek < semester.totalWeeks,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "下一周",
                        )
                    }
                }
            }

            if (visibleCourses.isEmpty()) {
                Text(
                    text = if (overview) {
                        "还没有课程"
                    } else {
                        "第 $selectedWeek 周没有课程"
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                WeekGrid(
                    courses = visibleCourses,
                    periods = periods,
                    onCourseClick = { detailCourse = it },
                )
            }
        }
    }

    val selected = detailCourse
    if (selected != null) {
        CourseDetailDialog(
            course = selected,
            periods = periods,
            onDismiss = { detailCourse = null },
            onEdit = {
                detailCourse = null
                onEditCourse(selected)
            },
        )
    }
}

@Composable
private fun WeekGrid(
    courses: List<Course>,
    periods: List<Period>,
    onCourseClick: (Course) -> Unit,
) {
    val layoutsByDay = remember(courses) { buildDayLayouts(courses) }
    val periodsByNumber = remember(periods) { periods.associateBy { it.number } }
    val maxLanes = (1..7).maxOfOrNull { day ->
        laneCountOf(layoutsByDay[day].orEmpty())
    } ?: 1

    val rowTop = remember {
        val tops = mutableMapOf<Int, Dp>()
        var y = DayHeaderHeight
        GridGroups.forEach { group ->
            y += GroupHeaderHeight
            group.periods.forEach { period ->
                tops[period] = y
                y += PeriodRowHeight
            }
        }
        tops
    }
    val totalPeriods = GridGroups.sumOf { it.periods.count() }
    val totalHeight = DayHeaderHeight +
        GroupHeaderHeight * GridGroups.size.toFloat() +
        PeriodRowHeight * totalPeriods.toFloat()

    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val headerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val groupBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val baseDayWidth = availableWidth / 7f
        val dayWidth = if (maxLanes > 1) {
            maxOf(baseDayWidth, MinLaneWidth * maxLanes.toFloat())
        } else {
            baseDayWidth
        }
        val gridWidth = dayWidth * 7f

        val verticalScrollState = rememberScrollState()
        val horizontalScrollState = rememberScrollState()

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScrollState),
        ) {
            // 固定在最左侧的节次标签列，横向滚动课表时仍保持可见。
            Column(modifier = Modifier.width(PeriodLabelWidth)) {
                Box(
                    modifier = Modifier.height(DayHeaderHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "节次",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                GridGroups.forEach { group ->
                    Box(
                        modifier = Modifier.height(GroupHeaderHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = group.label,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    for (periodNumber in group.periods) {
                        Column(
                            modifier = Modifier.height(PeriodRowHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = periodNumber.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            periodsByNumber[periodNumber]?.let { period ->
                                Text(
                                    text = formatMinute(period.startMinute),
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState),
            ) {
                Box(
                    modifier = Modifier
                        .width(gridWidth)
                        .height(totalHeight),
                ) {
                    // 背景网格：星期表头 + 大节分隔行 + 12 行节次
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .height(DayHeaderHeight)
                                .fillMaxWidth()
                                .background(headerBg),
                        ) {
                            for (day in 1..7) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(0.5.dp, gridLineColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = weekDayLabel(day),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        GridGroups.forEach { group ->
                            Row(
                                modifier = Modifier
                                    .height(GroupHeaderHeight)
                                    .fillMaxWidth()
                                    .background(groupBg),
                            ) {
                                repeat(7) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                            for (ignored in group.periods) {
                                Row(
                                    modifier = Modifier
                                        .height(PeriodRowHeight)
                                        .fillMaxWidth(),
                                ) {
                                    repeat(7) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .border(0.5.dp, gridLineColor),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 课程卡片浮层：按起止节次设置 top/height，同一天重叠时左右分栏。
                    for (day in 1..7) {
                        val layouts = layoutsByDay[day].orEmpty()
                        val laneCount = laneCountOf(layouts)
                        val laneWidth = dayWidth / laneCount.toFloat()
                        layouts.forEach { item ->
                            val course = item.course
                            val top = rowTop[course.startPeriod]
                            val endTop = rowTop[course.endPeriod]
                            if (top != null && endTop != null) {
                                val cardHeight = endTop + PeriodRowHeight - top
                                CourseGridCard(
                                    course = course,
                                    cardHeight = cardHeight - 2.dp,
                                    modifier = Modifier
                                        .offset(
                                            x = dayWidth * (day - 1).toFloat() +
                                                laneWidth * item.lane.toFloat() + 1.dp,
                                            y = top + 1.dp,
                                        )
                                        .width((laneWidth - 2.dp).coerceAtLeast(1.dp))
                                        .height((cardHeight - 2.dp).coerceAtLeast(1.dp)),
                                    onClick = { onCourseClick(course) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseGridCard(
    course: Course,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val compact = cardHeight < 76.dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(courseColorFor(course.id))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 3.dp),
    ) {
        Text(
            text = course.name,
            color = GridTextColor,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (cardHeight >= 52.dp) {
            Text(
                text = course.weeksLabel,
                color = GridTextColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = course.periodText,
                color = GridTextColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (compact) {
                // 单节课程高度不够分别显示教师和地点，合并成一行，详细信息可点卡片查看。
                val extra = listOf(course.teacher, course.location)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (extra.isNotEmpty()) {
                    Text(
                        text = extra,
                        color = GridTextColor,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (cardHeight >= 112.dp) {
            if (course.teacher.isNotBlank()) {
                Text(
                    text = course.teacher,
                    color = GridTextColor,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (course.location.isNotBlank()) {
                Text(
                    text = course.location,
                    color = GridTextColor,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CourseDetailDialog(
    course: Course,
    periods: List<Period>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(course.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine("教师", course.teacher.ifBlank { "未填写" })
                DetailLine("周次", course.weeksLabel)
                DetailLine("节次", course.periodText)
                periodTimeRangeText(periods, course.startPeriod, course.endPeriod)?.let { timeRange ->
                    DetailLine("时间", "${weekDayLabel(course.dayOfWeek)} $timeRange")
                }
                DetailLine("地点", course.location.ifBlank { "未填写" })
                DetailLine("提醒", course.reminderText)
            }
        },
        confirmButton = {
            TextButton(onClick = onEdit) {
                Text("编辑")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text(
            text = "$label：",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** 返回 1..7 每个星期几的 (课程, 分栏索引) 列表。 */
private fun buildDayLayouts(courses: List<Course>): Map<Int, List<LaidOutCourse>> {
    val result = mutableMapOf<Int, List<LaidOutCourse>>()
    for (day in 1..7) {
        val dayCourses = courses
            .filter { it.dayOfWeek == day }
            .sortedWith(
                compareBy<Course> { it.startPeriod }
                    .thenByDescending { it.endPeriod }
                    .thenBy { it.id },
            )

        val laneEnds = mutableListOf<Int>()
        val laidOut = mutableListOf<LaidOutCourse>()
        for (course in dayCourses) {
            var lane = laneEnds.indexOfFirst { lastEnd -> lastEnd < course.startPeriod }
            if (lane == -1) {
                lane = laneEnds.size
                laneEnds.add(course.endPeriod)
            } else {
                laneEnds[lane] = course.endPeriod
            }
            laidOut.add(LaidOutCourse(course, lane))
        }
        result[day] = laidOut
    }
    return result
}

private fun laneCountOf(layouts: List<LaidOutCourse>): Int =
    (layouts.maxOfOrNull { it.lane } ?: 0) + 1
