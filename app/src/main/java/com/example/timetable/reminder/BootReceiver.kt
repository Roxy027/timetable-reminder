package com.example.timetable.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.timetable.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 开机、App 更新、系统时间/时区变化后，重新安排所有启用提醒的课程。
 * 注意：
 * - 应用第一次启动前，BOOT_COMPLETED 不会发给它；
 * - 用户“强行停止”应用后，广播和闹钟都会失效，直到重新打开 App；
 * - 部分厂商 ROM 会拦截开机自启，需要在系统设置里允许“自启动”。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getInstance(context)
                val courses = database.courseDao().getAllOnce()
                val periods = database.settingsDao().getPeriodsOnce()
                val semester = database.settingsDao().getSemesterOnce()

                if (semester == null || periods.isEmpty()) {
                    Log.w(TAG, "缺少作息时间或学期设置，无法重排提醒")
                } else {
                    val enabledCourses = courses.filter { it.reminderEnabled }
                    enabledCourses.forEach { course ->
                        ReminderScheduler.schedule(context, course, periods, semester)
                    }
                    Log.d(TAG, "rescheduled ${enabledCourses.size} course(s) after $action")
                }
            } catch (e: Exception) {
                Log.e(TAG, "reschedule failed after $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            // 常量值就是 "android.intent.action.TIME_SET"
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
