package com.example.timetable.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.timetable.data.MAX_TOTAL_WEEKS
import com.example.timetable.data.Period
import com.example.timetable.data.SemesterSettings
import com.example.timetable.data.formatMinute
import com.example.timetable.data.mondayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val PeriodListSaver = listSaver<List<Period>, Int>(
    save = { list -> list.flatMap { listOf(it.number, it.startMinute, it.endMinute) } },
    restore = { values ->
        values.chunked(3).map { Period(it[0], it[1], it[2]) }
    },
)

private val DateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleSettingsScreen(
    semester: SemesterSettings,
    periods: List<Period>,
    onSave: (SemesterSettings, List<Period>) -> Unit,
) {
    val context = LocalContext.current

    var name by rememberSaveable { mutableStateOf(semester.name) }
    var firstWeekEpochDay by rememberSaveable {
        mutableStateOf(semester.firstWeekMondayEpochDay)
    }
    var totalWeeksText by rememberSaveable { mutableStateOf(semester.totalWeeks.toString()) }
    var editedPeriods by rememberSaveable(stateSaver = PeriodListSaver) {
        mutableStateOf(periods.sortedBy { it.number })
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var totalWeeksError by remember { mutableStateOf<String?>(null) }
    var periodError by remember { mutableStateOf<String?>(null) }

    val firstMonday = remember(firstWeekEpochDay) {
        LocalDate.ofEpochDay(firstWeekEpochDay).mondayOfWeek()
    }
    val sortedPeriods = editedPeriods.sortedBy { it.number }

    Scaffold(
        topBar = { TopAppBar(title = { Text("作息与学期") }) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("学期名称") },
                singleLine = true,
                isError = nameError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            nameError?.let { SettingsErrorText(it) }

            OutlinedTextField(
                value = totalWeeksText,
                onValueChange = { input ->
                    totalWeeksText = input.filter { it.isDigit() }.take(2)
                    totalWeeksError = null
                },
                label = { Text("学期总周数（1–$MAX_TOTAL_WEEKS）") },
                singleLine = true,
                isError = totalWeeksError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            totalWeeksError?.let { SettingsErrorText(it) }
            Text(
                text = "如果调小总周数，已经录入的课程里超出新总周数的周次将不会再触发，需要时请修改课程周次。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("第一周周一日期", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                // 自动对齐到所选日期所在周的周一
                                firstWeekEpochDay = LocalDate
                                    .of(year, month + 1, dayOfMonth)
                                    .mondayOfWeek()
                                    .toEpochDay()
                            },
                            firstMonday.year,
                            firstMonday.monthValue - 1,
                            firstMonday.dayOfMonth,
                        ).show()
                    },
                ) {
                    Text("选择日期")
                }
                Text(
                    text = "${firstMonday.format(DateFormatter)}（周一）",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text = "会把选择的日期对齐到该周周一。当前第几周、网格显示周次和提醒触发周次都以此为准。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider()

            Text("每日节次时间（第1–12节）", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "点击时间可修改；每节结束必须晚于开始，后一节开始不能早于前一节结束。修改后所有提醒会自动重新安排。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            sortedPeriods.forEach { period ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "第${period.number}节",
                        modifier = Modifier.width(54.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(
                        onClick = {
                            showMinutePicker(context, period.startMinute) { picked ->
                                editedPeriods = editedPeriods.map { item ->
                                    if (item.number == period.number) {
                                        item.copy(startMinute = picked)
                                    } else {
                                        item
                                    }
                                }
                                periodError = null
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(formatMinute(period.startMinute))
                    }
                    Text("–", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            showMinutePicker(context, period.endMinute) { picked ->
                                editedPeriods = editedPeriods.map { item ->
                                    if (item.number == period.number) {
                                        item.copy(endMinute = picked)
                                    } else {
                                        item
                                    }
                                }
                                periodError = null
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(formatMinute(period.endMinute))
                    }
                }
            }
            periodError?.let { SettingsErrorText(it) }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    var valid = true

                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "请输入学期名称"
                        valid = false
                    } else {
                        nameError = null
                    }

                    val totalWeeks = totalWeeksText.toIntOrNull()
                    if (totalWeeks == null || totalWeeks !in 1..MAX_TOTAL_WEEKS) {
                        totalWeeksError = "请输入 1–$MAX_TOTAL_WEEKS 之间的整数"
                        valid = false
                    } else {
                        totalWeeksError = null
                    }

                    val periodsToSave = editedPeriods
                        .sortedBy { it.number }
                        .map { it.copy() }
                    val validationError = validatePeriods(periodsToSave)
                    if (validationError != null) {
                        periodError = validationError
                        valid = false
                    } else {
                        periodError = null
                    }

                    if (valid && totalWeeks != null) {
                        onSave(
                            SemesterSettings(
                                id = 1,
                                name = trimmedName,
                                firstWeekMondayEpochDay = LocalDate
                                    .ofEpochDay(firstWeekEpochDay)
                                    .mondayOfWeek()
                                    .toEpochDay(),
                                totalWeeks = totalWeeks,
                            ),
                            periodsToSave,
                        )
                        Toast.makeText(
                            context,
                            "已保存，正在重新安排所有提醒",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存设置")
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun validatePeriods(periods: List<Period>): String? {
    var previousEnd = -1
    for (period in periods.sortedBy { it.number }) {
        if (
            period.startMinute !in 0..1439 ||
            period.endMinute !in 0..1439 ||
            period.startMinute >= period.endMinute
        ) {
            return "第${period.number}节的结束时间必须晚于开始时间"
        }
        if (previousEnd > period.startMinute) {
            return "第${period.number}节的开始时间不能早于第${period.number - 1}节的结束时间"
        }
        previousEnd = period.endMinute
    }
    return null
}

private fun showMinutePicker(
    context: Context,
    initialMinute: Int,
    onPicked: (Int) -> Unit,
) {
    val hour = initialMinute / 60
    val minute = initialMinute % 60
    TimePickerDialog(
        context,
        { _, pickedHour, pickedMinute -> onPicked(pickedHour * 60 + pickedMinute) },
        hour,
        minute,
        true,
    ).show()
}

@Composable
private fun SettingsErrorText(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}
