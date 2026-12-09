package com.example.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

suspend fun refreshAllIdolWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    listOf(
        IdolCustomGlanceWidget(),
        IdolClockGlanceWidget(),
        IdolCalendarGlanceWidget()
    ).forEach { widget ->
        val ids = manager.getGlanceIds(widget::class.java)
        for (glanceId in ids) {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[WidgetKeys.KEY_REVISION] = (prefs[WidgetKeys.KEY_REVISION] ?: 0) + 1
            }
            widget.update(context, glanceId)
        }
    }
}

class SyncWidgetsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        refreshAllIdolWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        private const val PERIODIC_NAME = "idol_widget_periodic_sync"
        private const val IMMEDIATE_NAME = "idol_widget_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWidgetsWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWidgetsWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}

class RefreshIdolWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[WidgetKeys.KEY_REVISION] = (prefs[WidgetKeys.KEY_REVISION] ?: 0) + 1
        }
        IdolCustomGlanceWidget().updateAll(context)
        IdolClockGlanceWidget().updateAll(context)
        IdolCalendarGlanceWidget().updateAll(context)
    }
}
