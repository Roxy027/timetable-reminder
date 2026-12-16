package com.example.timetable

import android.app.Application
import com.example.timetable.reminder.NotificationHelper

class TimetableApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // 通知渠道必须在发通知前创建；放在 Application 里保证 App 一启动就存在。
        NotificationHelper.createChannel(this)
    }
}
