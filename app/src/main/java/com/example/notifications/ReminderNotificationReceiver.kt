package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, System.currentTimeMillis())
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Pengingat Tugas Kuliah"
        val courseCode = intent.getStringExtra(NotificationHelper.EXTRA_COURSE_CODE) ?: "Note College"
        val timeText = intent.getStringExtra(NotificationHelper.EXTRA_TIME_TEXT) ?: "Hari ini"
        val note = intent.getStringExtra(NotificationHelper.EXTRA_NOTE) ?: ""
        val alarmEnabled = intent.getBooleanExtra(NotificationHelper.EXTRA_ALARM_ENABLED, true)

        NotificationHelper.showTaskReminderNotification(
            context = context,
            taskId = taskId,
            title = title,
            courseCode = courseCode,
            timeText = timeText,
            note = note,
            withSoundAndVibration = alarmEnabled,
        )
    }
}
