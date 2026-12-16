package com.example.timetable.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.timetable.R
import com.example.timetable.reminder.NotificationHelper
import com.example.timetable.reminder.Permissions

private enum class MainTab(val label: String, val iconRes: Int) {
    Courses("课程", R.drawable.ic_list),
    Grid("周课表", R.drawable.ic_calendar),
    Settings("设置", R.drawable.ic_settings),
}

/**
 * 单 Activity + 状态切换：
 * - 底部三个页签：课程列表、周课表、作息/学期设置；
 * - 添加/编辑课程时显示全屏编辑页（隐藏底部页签）。
 */
@Composable
fun TimetableApp(viewModel: CourseViewModel = viewModel()) {
    val appData by viewModel.appData.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isEditing by rememberSaveable { mutableStateOf(false) }
    var editingCourseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var currentTabIndex by rememberSaveable { mutableStateOf(0) }

    var notificationsEnabled by remember {
        mutableStateOf(Permissions.canPostNotifications(context))
    }
    var exactAlarmAllowed by remember {
        mutableStateOf(Permissions.canScheduleExactAlarms(context))
    }
    var notificationAsked by rememberSaveable {
        mutableStateOf(Permissions.hasAskedNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        notificationsEnabled = Permissions.canPostNotifications(context)
    }

    // 从系统设置页返回时重新检查权限，并按最新权限重排闹钟。
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = Permissions.canPostNotifications(context)
                exactAlarmAllowed = Permissions.canScheduleExactAlarms(context)
                viewModel.rescheduleAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 冷启动时也按数据库重排一次。
    LaunchedEffect(Unit) {
        viewModel.rescheduleAll()
    }

    if (isEditing) {
        val currentId = editingCourseId
        val data = appData
        val existingCourse = currentId?.let { id ->
            data?.courses?.firstOrNull { it.id == id }
        }
        key(currentId) {
            CourseEditScreen(
                courseId = currentId,
                existingCourse = existingCourse,
                periods = data?.periods,
                semester = data?.semester,
                isLoading = data == null,
                onSave = { course ->
                    viewModel.save(course)
                    isEditing = false
                    editingCourseId = null
                },
                onCancel = {
                    isEditing = false
                    editingCourseId = null
                },
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val data = appData
                if (data == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (MainTab.entries[currentTabIndex]) {
                        MainTab.Courses -> {
                            val notificationActionLabel = if (
                                Permissions.needsRuntimeNotificationPermission(context) &&
                                !notificationAsked
                            ) {
                                "允许通知"
                            } else {
                                "去设置开启"
                            }

                            CourseListScreen(
                                courses = data.courses,
                                periods = data.periods,
                                notificationsEnabled = notificationsEnabled,
                                exactAlarmAllowed = exactAlarmAllowed,
                                notificationActionLabel = notificationActionLabel,
                                onAddClick = {
                                    editingCourseId = null
                                    isEditing = true
                                },
                                onCourseClick = { course ->
                                    editingCourseId = course.id
                                    isEditing = true
                                },
                                onDeleteClick = { course ->
                                    viewModel.delete(course)
                                },
                                onEnableNotifications = {
                                    if (
                                        Permissions.needsRuntimeNotificationPermission(context) &&
                                        !notificationAsked
                                    ) {
                                        notificationAsked = true
                                        Permissions.markNotificationPermissionAsked(context)
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        )
                                    } else {
                                        Permissions.openNotificationSettings(context)
                                    }
                                },
                                onOpenExactAlarmSettings = {
                                    Permissions.openExactAlarmSettings(context)
                                },
                                onTestNotification = {
                                    if (notificationsEnabled) {
                                        NotificationHelper.showTestNotification(context)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "请先开启通知权限",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                            )
                        }

                        MainTab.Grid -> {
                            TimetableGridScreen(
                                courses = data.courses,
                                periods = data.periods,
                                semester = data.semester,
                                onEditCourse = { course ->
                                    editingCourseId = course.id
                                    isEditing = true
                                },
                            )
                        }

                        MainTab.Settings -> {
                            ScheduleSettingsScreen(
                                semester = data.semester,
                                periods = data.periods,
                                onSave = { semester, periods ->
                                    viewModel.saveSchedule(semester, periods)
                                },
                            )
                        }
                    }
                }
            }

            NavigationBar {
                MainTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = currentTabIndex == index,
                        onClick = { currentTabIndex = index },
                        icon = {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = null,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    }
}
