package com.example.timetable.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.timetable.R
import com.example.timetable.data.Course
import com.example.timetable.data.Period
import com.example.timetable.data.periodTimeRangeText
import com.example.timetable.data.weekDayLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseListScreen(
    courses: List<Course>,
    periods: List<Period>,
    notificationsEnabled: Boolean,
    exactAlarmAllowed: Boolean,
    notificationActionLabel: String,
    onAddClick: () -> Unit,
    onCourseClick: (Course) -> Unit,
    onDeleteClick: (Course) -> Unit,
    onEnableNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onTestNotification: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Course?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的课表") },
                actions = {
                    TextButton(onClick = onTestNotification) {
                        Text("测试通知")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "添加课程",
                )
            }
        },
        // 外层已经有底部导航栏，这里不再重复加系统底部 inset。
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!notificationsEnabled) {
                PermissionCard(
                    title = "通知权限未开启",
                    message = "没有通知权限，上课前无法通知你。开启后才能收到提醒。",
                    actionLabel = notificationActionLabel,
                    onAction = onEnableNotifications,
                )
            }
            if (!exactAlarmAllowed) {
                PermissionCard(
                    title = "精确闹钟未授权",
                    message = "未授权时提醒会降级，系统省电时可能延迟。授权后提醒更准时。",
                    actionLabel = "去授权",
                    onAction = onOpenExactAlarmSettings,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (courses.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "还没有课程\n可以在“设置”里配置作息时间，然后点右下角 + 添加课程",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = courses, key = { it.id }) { course ->
                            CourseCard(
                                course = course,
                                periods = periods,
                                onClick = { onCourseClick(course) },
                                onDeleteClick = { pendingDelete = course },
                            )
                        }
                    }
                }
            }
        }
    }

    val courseToDelete = pendingDelete
    if (courseToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除课程") },
            text = {
                Text("确定删除「${courseToDelete.name}」吗？删除后对应的提醒也会取消。")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteClick(courseToDelete)
                    pendingDelete = null
                }) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun PermissionCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun CourseCard(
    course: Course,
    periods: List<Period>,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val timeRange = periodTimeRangeText(periods, course.startPeriod, course.endPeriod)
    val scheduleText = buildString {
        append(weekDayLabel(course.dayOfWeek))
        append(' ')
        append(course.periodText)
        if (timeRange != null) {
            append(' ')
            append(timeRange)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = scheduleText,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = course.weeksLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (course.teacher.isNotBlank()) {
                    Text(
                        text = "教师：${course.teacher}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (course.location.isNotBlank()) {
                    Text(
                        text = "地点：${course.location}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = course.reminderText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "删除课程",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
