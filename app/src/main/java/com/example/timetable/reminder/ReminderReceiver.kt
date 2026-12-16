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

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_SHOW_REMINDER) return

        val courseId = intent.getLongExtra(ReminderScheduler.EXTRA_COURSE_ID, -1L)
        if (courseId <= 0L) {
            Log.w(TAG, "收到无效的提醒广播 courseId=$courseId")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getInstance(context)
                val course = database.courseDao().getById(courseId)
                when {
                    course == null -> {
                        Log.w(TAG, "课程不存在，跳过提醒 courseId=$courseId")
                    }

                    !course.reminderEnabled -> {
                        Log.d(TAG, "提醒已关闭，跳过 courseId=$courseId")
                    }

                    else -> {
                        val periods = database.settingsDao().getPeriodsOnce()
                        val semester = database.settingsDao().getSemesterOnce()
                        val startPeriod = periods.firstOrNull { it.number == course.startPeriod }
                        val endPeriod = periods.firstOrNull { it.number == course.endPeriod }

                        if (semester == null || startPeriod == null || endPeriod == null) {
                            Log.w(TAG, "缺少作息时间或学期设置，无法处理提醒 courseId=$courseId")
                        } else {
                            NotificationHelper.showClassReminder(
                                context = context,
                                course = course,
                                startMinute = startPeriod.startMinute,
                                endMinute = endPeriod.endMinute,
                            )
                            // 一次性闹钟触发后，再按周次规则安排下一次。
                            ReminderScheduler.schedule(context, course, periods, semester)
                            Log.d(TAG, "提醒已处理 courseId=$courseId，已安排下一次")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "处理提醒失败 courseId=$courseId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ReminderReceiver"
    }
}
