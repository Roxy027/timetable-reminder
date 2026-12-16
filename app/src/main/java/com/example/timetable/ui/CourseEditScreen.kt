package com.example.timetable.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.timetable.R
import com.example.timetable.data.Course
import com.example.timetable.data.DefaultSchedule
import com.example.timetable.data.Period
import com.example.timetable.data.SemesterSettings
import com.example.timetable.data.WeekRuleParser
import com.example.timetable.data.periodTimeRangeText
import com.example.timetable.data.weekDayLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseEditScreen(
    courseId: Long?,
    existingCourse: Course?,
    periods: List<Period>?,
    semester: SemesterSettings?,
    isLoading: Boolean,
    onSave: (Course) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler(onBack = onCancel)

    // 表单用 rememberSaveable，旋转/进程重建后不丢用户输入。
    var initialized by rememberSaveable(courseId) { mutableStateOf(false) }
    var name by rememberSaveable(courseId) { mutableStateOf("") }
    var teacher by rememberSaveable(courseId) { mutableStateOf("") }
    var location by rememberSaveable(courseId) { mutableStateOf("") }
    var dayOfWeek by rememberSaveable(courseId) { mutableStateOf(1) }
    var startPeriod by rememberSaveable(courseId) { mutableStateOf(1) }
    var endPeriod by rememberSaveable(courseId) { mutableStateOf(2) }
    var weeksText by rememberSaveable(courseId) {
        mutableStateOf(DefaultSchedule.DEFAULT_WEEKS_TEXT)
    }
    var reminderEnabled by rememberSaveable(courseId) { mutableStateOf(true) }
    var reminderMinutesText by rememberSaveable(courseId) { mutableStateOf("30") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var periodError by remember { mutableStateOf<String?>(null) }
    var weeksError by remember { mutableStateOf<String?>(null) }
    var reminderError by remember { mutableStateOf<String?>(null) }

    // 数据加载完成（或从进程重建恢复）后，只在第一次填充表单。
    LaunchedEffect(existingCourse, semester, periods) {
        if (initialized) return@LaunchedEffect
        val sem = semester ?: return@LaunchedEffect
        val existing = existingCourse
        if (existing != null) {
            name = existing.name
            teacher = existing.teacher
            location = existing.location
            dayOfWeek = existing.dayOfWeek
            startPeriod = existing.startPeriod
            endPeriod = existing.endPeriod
            weeksText = existing.weeksText
            reminderEnabled = existing.reminderEnabled
            reminderMinutesText = existing.reminderMinutesBefore.toString()
            initialized = true
        } else if (courseId == null) {
            name = ""
            teacher = ""
            location = ""
            dayOfWeek = 1
            startPeriod = 1
            endPeriod = 2
            weeksText = "1-${sem.totalWeeks}"
            reminderEnabled = true
            reminderMinutesText = "30"
            initialized = true
        }
    }

    val title = if (courseId == null) "添加课程" else "编辑课程"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val schedulePeriods = periods
        val semesterSettings = semester

        when {
            isLoading || schedulePeriods == null || semesterSettings == null -> {
                LoadingContent(innerPadding)
            }

            courseId != null && existingCourse == null -> {
                MissingCourseContent(innerPadding, onCancel)
            }

            !initialized -> {
                LoadingContent(innerPadding)
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null) nameError = null
                        },
                        label = { Text("课程名") },
                        singleLine = true,
                        isError = nameError != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    nameError?.let { ErrorText(it) }

                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = { Text("教师") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("上课地点") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SelectionField(
                        label = "星期",
                        value = weekDayLabel(dayOfWeek),
                        options = (1..7).map { it to weekDayLabel(it) },
                        onSelected = { dayOfWeek = it },
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SelectionField(
                            label = "开始节次",
                            value = "第${startPeriod}节",
                            options = schedulePeriods.map { it.number to "第${it.number}节" },
                            onSelected = { selected ->
                                startPeriod = selected
                                if (endPeriod < selected) {
                                    endPeriod = selected
                                }
                                periodError = null
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SelectionField(
                            label = "结束节次",
                            value = "第${endPeriod}节",
                            options = schedulePeriods
                                .filter { it.number >= startPeriod }
                                .map { it.number to "第${it.number}节" },
                            onSelected = { selected ->
                                endPeriod = selected
                                periodError = null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    periodError?.let { ErrorText(it) }

                    periodTimeRangeText(schedulePeriods, startPeriod, endPeriod)?.let { timeRange ->
                        Text(
                            text = "上课时间：$timeRange",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    OutlinedTextField(
                        value = weeksText,
                        onValueChange = {
                            weeksText = it
                            weeksError = null
                        },
                        label = { Text("周次规则") },
                        singleLine = true,
                        isError = weeksError != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    weeksError?.let { ErrorText(it) }
                    Text(
                        text = "示例：1-16、1,9,14-16、1-16单周、1-16双周；周次不能超过本学期 ${semesterSettings.totalWeeks} 周。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("启用提醒", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "按起始节次的开始时间提前提醒",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = {
                                reminderEnabled = it
                                if (!it) reminderError = null
                            },
                        )
                    }

                    OutlinedTextField(
                        value = reminderMinutesText,
                        onValueChange = { input ->
                            reminderMinutesText = input.filter { it.isDigit() }.take(4)
                            reminderError = null
                        },
                        label = { Text("提前提醒（分钟）") },
                        enabled = reminderEnabled,
                        singleLine = true,
                        isError = reminderError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    reminderError?.let { ErrorText(it) }
                    Text(
                        text = "范围 0–720，默认 30，0 表示准点提醒。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            var valid = true

                            val trimmedName = name.trim()
                            if (trimmedName.isEmpty()) {
                                nameError = "请输入课程名"
                                valid = false
                            } else {
                                nameError = null
                            }

                            val availablePeriods = schedulePeriods.map { it.number }.toSet()
                            if (
                                startPeriod !in availablePeriods ||
                                endPeriod !in availablePeriods ||
                                endPeriod < startPeriod
                            ) {
                                periodError = "请选择有效的起止节次，结束节次不能早于开始节次"
                                valid = false
                            } else {
                                periodError = null
                            }

                            val parsedWeeks = WeekRuleParser.parse(
                                weeksText,
                                semesterSettings.totalWeeks,
                            )
                            if (parsedWeeks.error != null) {
                                weeksError = parsedWeeks.error
                                valid = false
                            } else {
                                weeksError = null
                            }

                            val minutes = if (reminderEnabled) {
                                val parsed = reminderMinutesText.toIntOrNull()
                                if (parsed == null || parsed !in 0..720) {
                                    reminderError = "请输入 0–720 之间的整数"
                                    valid = false
                                    30
                                } else {
                                    reminderError = null
                                    parsed
                                }
                            } else {
                                reminderError = null
                                reminderMinutesText.toIntOrNull()?.coerceIn(0, 720) ?: 30
                            }

                            if (valid) {
                                onSave(
                                    Course(
                                        id = courseId ?: 0L,
                                        name = trimmedName,
                                        teacher = teacher.trim(),
                                        dayOfWeek = dayOfWeek,
                                        startPeriod = startPeriod,
                                        endPeriod = endPeriod,
                                        weeksText = weeksText.trim(),
                                        weeksMask = parsedWeeks.mask,
                                        location = location.trim(),
                                        reminderEnabled = reminderEnabled,
                                        reminderMinutesBefore = minutes,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("保存")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LoadingContent(innerPadding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MissingCourseContent(
    innerPadding: PaddingValues,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("这门课程不存在，可能已经被删除了。")
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onCancel) {
            Text("返回课表")
        }
    }
}

@Composable
private fun SelectionField(
    label: String,
    value: String,
    options: List<Pair<Int, String>>,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = value,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down),
                    contentDescription = null,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { (key, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            expanded = false
                            onSelected(key)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}
