package com.example.timetable.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.timetable.MainActivity
import com.example.timetable.R
import com.example.timetable.data.Course
import com.example.timetable.data.formatMinute
import com.example.timetable.data.weekDayLabel

object NotificationHelper {
    const val CHANNEL_ID = "class_reminder_channel"
    private const val CHANNEL_NAME = "上课提醒"
    private const val TEST_NOTIFICATION_ID = 100_000
    private const val TAG = "NotificationHelper"

    fun createChannel(context: Context) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "上课前的本地提醒"
        }
        manager.createNotificationChannel(channel)
    }

    fun showClassReminder(
        context: Context,
        course: Course,
        startMinute: Int,
        endMinute: Int,
    ) {
        if (!Permissions.canPostNotifications(context)) {
            Log.d(TAG, "通知未开启，跳过课程提醒 courseId=${course.id}")
            return
        }
        createChannel(context)

        val timeText =
            "${weekDayLabel(course.dayOfWeek)} ${course.periodText} ${formatMinute(startMinute)} - ${formatMinute(endMinute)}"
        val locationText = course.location.ifBlank { "未填写" }
        val leadText = if (course.reminderMinutesBefore <= 0) {
            "现在上课"
        } else {
            "${course.reminderMinutesBefore} 分钟后上课"
        }
        val teacherLine = if (course.teacher.isNotBlank()) {
            "\n教师：${course.teacher}"
        } else {
            ""
        }
        val bigText =
            "《${course.name}》$leadText。\n上课时间：$timeText$teacherLine\n地点：$locationText"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("上课提醒：${course.name}")
            .setContentText("$timeText · $locationText")
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(appPendingIntent(context, course.id.toInt()))
            .build()

        notifySafely(context, course.id.toInt(), notification)
    }

    fun showTestNotification(context: Context) {
        if (!Permissions.canPostNotifications(context)) {
            Log.d(TAG, "通知未开启，跳过测试通知")
            return
        }
        createChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("测试通知")
            .setContentText("通知链路正常，点击打开课表")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "通知链路正常。\n如果你看到这条通知，说明通知渠道、权限和点击打开 App 都正常。",
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(appPendingIntent(context, TEST_NOTIFICATION_ID))
            .build()

        notifySafely(context, TEST_NOTIFICATION_ID, notification)
    }

    /** 删除课程时取消该课程的通知。 */
    fun cancel(context: Context, courseId: Long) {
        NotificationManagerCompat.from(context).cancel(courseId.toInt())
    }

    private fun notifySafely(
        context: Context,
        id: Int,
        notification: android.app.Notification,
    ) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "发送通知失败：没有通知权限", e)
        }
    }

    private fun appPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
