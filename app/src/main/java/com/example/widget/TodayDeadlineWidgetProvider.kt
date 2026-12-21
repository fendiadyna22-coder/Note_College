package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.MONTH_SHORT_ID
import com.example.data.NoteCollegeDatabase
import com.example.data.dayOfWeekNameId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class TodayDeadlineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, TodayDeadlineWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val EXTRA_OPEN_ADD_REMINDER = "extra_open_add_reminder"
        const val EXTRA_OPEN_TODAY_DETAIL = "extra_open_today_detail"

        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, TodayDeadlineWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgetsInternal(appContext, manager, ids)
            }
        }

        fun isPinSupported(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, TodayDeadlineWidgetProvider::class.java)
            return manager.requestPinAppWidget(provider, null, null)
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val cal = Calendar.getInstance()
            val todayYear = cal.get(Calendar.YEAR)
            val todayMonth = cal.get(Calendar.MONTH) + 1
            val todayDay = cal.get(Calendar.DAY_OF_MONTH)

            val allTasks = runCatching {
                NoteCollegeDatabase.getDatabase(context).taskDao().getAllTasksSync()
            }.getOrDefault(emptyList())

            val todayTasks = allTasks
                .filter { it.year == todayYear && it.month == todayMonth && it.dayOfMonth == todayDay }
                .sortedWith(compareBy({ it.isDone }, { it.hour }, { it.minute }))

            val pendingCount = todayTasks.count { !it.isDone }
            val dayName = dayOfWeekNameId(todayYear, todayMonth, todayDay)
            val monthShort = MONTH_SHORT_ID.getOrElse(todayMonth - 1) { "" }
            val dateText = "$dayName, $todayDay $monthShort $todayYear"

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_TODAY_DETAIL, true)
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                401,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val addIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_ADD_REMINDER, true)
            }
            val addPending = PendingIntent.getActivity(
                context,
                402,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val rowIds = listOf(
                Triple(R.id.widget_row_1, R.id.widget_row_1_time, R.id.widget_row_1_title to R.id.widget_row_1_course),
                Triple(R.id.widget_row_2, R.id.widget_row_2_time, R.id.widget_row_2_title to R.id.widget_row_2_course),
                Triple(R.id.widget_row_3, R.id.widget_row_3_time, R.id.widget_row_3_title to R.id.widget_row_3_course),
                Triple(R.id.widget_row_4, R.id.widget_row_4_time, R.id.widget_row_4_title to R.id.widget_row_4_course),
            )

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_today_deadline)
                views.setTextViewText(R.id.widget_date, dateText)
                views.setTextViewText(
                    R.id.widget_count_badge,
                    when {
                        todayTasks.isEmpty() -> "0 tugas"
                        pendingCount == 0 -> "${todayTasks.size} selesai"
                        else -> "$pendingCount tenggat"
                    },
                )
                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_add_button, addPending)

                if (todayTasks.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_list_container, View.GONE)
                } else {
                    views.setViewVisibility(R.id.widget_empty_container, View.GONE)
                    views.setViewVisibility(R.id.widget_list_container, View.VISIBLE)

                    rowIds.forEachIndexed { idx, (rowId, timeId, titleCoursePair) ->
                        val task = todayTasks.getOrNull(idx)
                        if (task == null) {
                            views.setViewVisibility(rowId, View.GONE)
                        } else {
                            views.setViewVisibility(rowId, View.VISIBLE)
                            views.setTextViewText(timeId, String.format("%02d:%02d", task.hour, task.minute))
                            val prefix = if (task.isDone) "✓ " else ""
                            views.setTextViewText(titleCoursePair.first, "$prefix${task.title}")
                            views.setTextViewText(titleCoursePair.second, task.courseCode)
                        }
                    }

                    if (todayTasks.size > 4) {
                        views.setViewVisibility(R.id.widget_more_label, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_more_label,
                            "+${todayTasks.size - 4} tenggat lainnya hari ini",
                        )
                    } else {
                        views.setViewVisibility(R.id.widget_more_label, View.GONE)
                    }
                }

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
