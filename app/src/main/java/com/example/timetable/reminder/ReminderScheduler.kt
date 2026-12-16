package com.example.timetable.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.timetable.data.Course
import com.example.timetable.data.Period
import com.example.timetable.data.SemesterSettings
import com.example.timetable.data.weeksMaskContains
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

object ReminderScheduler {
    const val ACTION_SHOW_REMINDER = "com.example.timetable.action.SHOW_REMINDER"
    const val EXTRA_COURSE_ID = "course_id"
    private const val TAG = "ReminderScheduler"
    private const val REMINDER_URI_PREFIX = "timetable://reminder/"

    /**
     * 设置（或更新）一门课的下一次提醒。
     *
     * 同一门课始终使用相同的 PendingIntent 身份，所以这里先 cancel 再 set，
     * 等于“取消旧提醒 + 安排新提醒”。
     *
     * @param periods 当前作息时间表（第 1~12 节）
     * @param semester 当前学期设置（第一周周一、总周数）
     */
    fun schedule(
        context: Context,
        course: Course,
        periods: List<Period>,
        semester: SemesterSettings,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, course.id)
        alarmManager.cancel(pendingIntent)

        if (!course.reminderEnabled) {
            Log.d(TAG, "取消提醒 courseId=${course.id}（提醒已关闭）")
            return
        }

        val startPeriod = periods.firstOrNull { it.number == course.startPeriod }
        if (startPeriod == null) {
            Log.w(
                TAG,
                "无法安排提醒 courseId=${course.id}：找不到开始节次 ${course.startPeriod}",
            )
            return
        }

        val triggerAt = computeNextTrigger(
            course = course,
            periodStartMinute = startPeriod.startMinute,
            firstWeekMonday = semester.firstWeekMonday,
            totalWeeks = semester.totalWeeks,
            now = ZonedDateTime.now(),
        )
        if (triggerAt == null) {
            Log.d(
                TAG,
                "不再安排提醒 courseId=${course.id}：本学期命中的周次中已没有未来的触发时间",
            )
            return
        }

        val triggerAtMillis = triggerAt.toInstant().toEpochMilli()
        val canExact = Permissions.canScheduleExactAlarms(context)

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
            Log.d(TAG, "scheduled courseId=${course.id} triggerAt=$triggerAt exact=$canExact")
        } catch (e: SecurityException) {
            Log.w(TAG, "精确闹钟失败，降级为 setAndAllowWhileIdle", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
            Log.d(
                TAG,
                "scheduled courseId=${course.id} triggerAt=$triggerAt exact=false (fallback)",
            )
        }
    }

    /** 删除课程时调用：取消闹钟和该课程的通知。 */
    fun cancel(context: Context, courseId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, courseId))
        NotificationHelper.cancel(context, courseId)
        Log.d(TAG, "cancel courseId=$courseId")
    }

    /**
     * 计算下一次触发时间：
     * - 只在课程 weeksMask 命中、且不超过学期总周数的周次里找；
     * - 上课开始时间 = 起始节次的开始时间；
     * - 触发时间 = 上课开始时间 - 提前分钟数（可以先于该周周一，例如周一 00:15 的课提前 30 分钟 → 周日 23:45）；
     * - 必须严格晚于 now；找不到未来触发时间时返回 null（本学期不再提醒）。
     */
    internal fun computeNextTrigger(
        course: Course,
        periodStartMinute: Int,
        firstWeekMonday: LocalDate,
        totalWeeks: Int,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (totalWeeks <= 0) return null

        val firstMonday = firstWeekMonday.with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY),
        )
        val todayMonday = now.toLocalDate().with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY),
        )
        val currentWeekNumber = ChronoUnit.WEEKS.between(firstMonday, todayMonday).toInt() + 1
        val startWeek = maxOf(1, currentWeekNumber)
        if (startWeek > totalWeeks) return null

        val startTime = LocalTime.of(periodStartMinute / 60, periodStartMinute % 60)

        for (week in startWeek..totalWeeks) {
            if (!weeksMaskContains(course.weeksMask, week)) continue

            val classDate = firstMonday.plusWeeks((week - 1).toLong())
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.of(course.dayOfWeek)))
            val classStart = classDate.atTime(startTime).atZone(now.zone)
            val triggerAt = classStart.minusMinutes(course.reminderMinutesBefore.toLong())
            if (triggerAt.isAfter(now)) {
                return triggerAt
            }
        }
        return null
    }

    private fun buildPendingIntent(context: Context, courseId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SHOW_REMINDER
            data = Uri.parse("$REMINDER_URI_PREFIX$courseId")
            putExtra(EXTRA_COURSE_ID, courseId)
        }
        return PendingIntent.getBroadcast(
            context,
            courseId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
