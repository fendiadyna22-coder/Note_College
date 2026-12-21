package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.TaskEntity
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_ID_REMINDERS = "note_college_reminders"
    const val CHANNEL_NAME_REMINDERS = "Pengingat Tugas & Jadwal"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_COURSE_CODE = "extra_course_code"
    const val EXTRA_TIME_TEXT = "extra_time_text"
    const val EXTRA_NOTE = "extra_note"
    const val EXTRA_ALARM_ENABLED = "extra_alarm_enabled"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID_REMINDERS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_REMINDERS,
                    CHANNEL_NAME_REMINDERS,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Notifikasi tenggat tugas kuliah, pengingat jadwal, dan alarm Note College."
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    @SuppressLint("MissingPermission")
    fun showTaskReminderNotification(
        context: Context,
        taskId: Long,
        title: String,
        courseCode: String,
        timeText: String,
        note: String,
        withSoundAndVibration: Boolean = true,
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_notecollege_logo)
        }.getOrNull()

        val bodyText = buildString {
            append("$courseCode · $timeText")
            if (note.isNotBlank()) {
                append("\n$note")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_notecollege)
            .setContentTitle(title)
            .setContentText("$courseCode · $timeText")
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }
        if (!withSoundAndVibration) {
            builder.setSilent(true)
        } else {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        val notifId = ((taskId.takeIf { it > 0 } ?: System.currentTimeMillis()) % Int.MAX_VALUE).toInt()
        NotificationManagerCompat.from(context).notify(notifId, builder.build())
        return true
    }

    fun showStatusOrTestNotification(
        context: Context,
        title: String,
        body: String,
        withSoundAndVibration: Boolean = true,
        notificationId: Int = 9001,
    ): Boolean {
        return showTaskReminderNotification(
            context = context,
            taskId = notificationId.toLong(),
            title = title,
            courseCode = "Note College",
            timeText = "Aktif",
            note = body,
            withSoundAndVibration = withSoundAndVibration,
        )
    }

    fun scheduleTaskReminder(
        context: Context,
        task: TaskEntity,
        leadTimeKey: String,
        withSoundAndVibration: Boolean,
        postImmediateBanner: Boolean = false,
    ): Boolean {
        ensureChannels(context)
        val leadMinutes = when (leadTimeKey) {
            "15m" -> 15
            "1h" -> 60
            else -> 30
        }
        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, task.year)
            set(Calendar.MONTH, (task.month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, task.dayOfMonth.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, task.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, task.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -leadMinutes)
        }

        val alarmIntent = Intent(context, ReminderNotificationReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_COURSE_CODE, task.courseCode)
            putExtra(EXTRA_TIME_TEXT, task.formattedTime)
            putExtra(EXTRA_NOTE, task.note)
            putExtra(EXTRA_ALARM_ENABLED, withSoundAndVibration)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id.takeIf { it > 0 } ?: task.title.hashCode().toLong()).toInt(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val now = System.currentTimeMillis()
        val triggerMs = triggerCal.timeInMillis
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager != null && triggerMs > now) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMs,
                pendingIntent,
            )
        }

        return if (postImmediateBanner || triggerMs <= now) {
            showTaskReminderNotification(
                context = context,
                taskId = task.id.takeIf { it > 0 } ?: System.currentTimeMillis(),
                title = "Pengingat: ${task.title}",
                courseCode = task.courseCode,
                timeText = task.formattedTime,
                note = task.note,
                withSoundAndVibration = withSoundAndVibration,
            )
        } else {
            hasNotificationPermission(context)
        }
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val alarmIntent = Intent(context, ReminderNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            alarmIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
    }
}
