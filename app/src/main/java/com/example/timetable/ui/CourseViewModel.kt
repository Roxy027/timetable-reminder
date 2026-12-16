package com.example.timetable.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.timetable.data.AppDatabase
import com.example.timetable.data.Course
import com.example.timetable.data.CourseRepository
import com.example.timetable.data.Period
import com.example.timetable.data.SemesterSettings
import com.example.timetable.data.SettingsRepository
import com.example.timetable.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppData(
    val courses: List<Course>,
    val periods: List<Period>,
    val semester: SemesterSettings,
)

class CourseViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application

    private val database = AppDatabase.getInstance(application)
    private val courseRepository = CourseRepository(database.courseDao())
    private val settingsRepository = SettingsRepository(database.settingsDao())

    /**
     * null 表示数据库第一次读取还没完成；加载完成后包含课程、作息时间表和学期设置。
     */
    val appData: StateFlow<AppData?> = combine(
        courseRepository.courses,
        settingsRepository.periods,
        settingsRepository.semester,
    ) { courses, periods, semester ->
        if (semester == null || periods.isEmpty()) {
            null
        } else {
            AppData(
                courses = courses,
                periods = periods.sortedBy { it.number },
                semester = semester,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun save(course: Course) {
        viewModelScope.launch {
            val savedCourse = if (course.id == 0L) {
                val newId = courseRepository.insert(course)
                course.copy(id = newId)
            } else {
                courseRepository.update(course)
                course
            }
            // 写库完成后安排提醒（内部会先取消旧闹钟再设置新的）。
            scheduleOne(savedCourse)
        }
    }

    fun delete(course: Course) {
        viewModelScope.launch {
            // 先取消闹钟和通知，再删数据库记录。
            ReminderScheduler.cancel(app, course.id)
            courseRepository.delete(course)
        }
    }

    /** 保存学期设置和作息时间表，然后按新设置重排所有课程的提醒。 */
    fun saveSchedule(semester: SemesterSettings, periods: List<Period>) {
        viewModelScope.launch {
            settingsRepository.saveSchedule(semester, periods)
            rescheduleAllInternal()
        }
    }

    /** App 回到前台或权限变化后，按数据库重新安排所有课程的提醒。 */
    fun rescheduleAll() {
        viewModelScope.launch {
            rescheduleAllInternal()
        }
    }

    private suspend fun scheduleOne(course: Course) {
        val periods = settingsRepository.getPeriodsOnce()
        val semester = settingsRepository.getSemesterOnce()
        if (periods.isEmpty() || semester == null) {
            Log.w(TAG, "缺少作息时间或学期设置，无法安排提醒 courseId=${course.id}")
            return
        }
        ReminderScheduler.schedule(app, course, periods, semester)
    }

    private suspend fun rescheduleAllInternal() {
        val periods = settingsRepository.getPeriodsOnce()
        val semester = settingsRepository.getSemesterOnce()
        if (periods.isEmpty() || semester == null) {
            Log.w(TAG, "缺少作息时间或学期设置，跳过重排")
            return
        }
        courseRepository.getAllOnce().forEach { course ->
            ReminderScheduler.schedule(app, course, periods, semester)
        }
    }

    companion object {
        private const val TAG = "CourseViewModel"
    }
}
