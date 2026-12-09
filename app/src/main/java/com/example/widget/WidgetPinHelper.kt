package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.IdolWidgetApplication
import com.example.data.model.StudioType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

sealed interface PinWidgetResult {
    data object PromptLaunched : PinWidgetResult
    data object LauncherUnsupported : PinWidgetResult
}

object WidgetPinHelper {
    const val ACTION_PIN_SUCCESS = "com.example.widget.ACTION_PIN_WIDGET_SUCCESS"
    const val EXTRA_PROJECT_ID = "extra_project_id"
    const val EXTRA_WIDGET_KIND = "extra_widget_kind"
    private const val PREF_NAME = "pending_pin_prefs"
    private const val KEY_LAST_PROJECT_ID = "last_project_id"
    private const val KEY_LAST_WIDGET_KIND = "last_widget_kind"

    fun requestPinWidget(
        context: Context,
        projectId: String,
        type: StudioType
    ): PinWidgetResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return PinWidgetResult.LauncherUnsupported
        }
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            return PinWidgetResult.LauncherUnsupported
        }

        val (receiverClass, kind) = when (type) {
            StudioType.CLOCK -> IdolClockGlanceWidgetReceiver::class.java to KIND_CLOCK
            StudioType.CALENDAR -> IdolCalendarGlanceWidgetReceiver::class.java to KIND_CALENDAR
            else -> IdolCustomGlanceWidgetReceiver::class.java to KIND_WIDGET
        }

        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_PROJECT_ID, projectId)
            .putString(KEY_LAST_WIDGET_KIND, kind)
            .apply()

        val callbackIntent = Intent(context, PinWidgetSuccessReceiver::class.java).apply {
            action = ACTION_PIN_SUCCESS
            putExtra(EXTRA_PROJECT_ID, projectId)
            putExtra(EXTRA_WIDGET_KIND, kind)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val successCallback = PendingIntent.getBroadcast(
            context,
            projectId.hashCode(),
            callbackIntent,
            flags
        )
        val provider = ComponentName(context, receiverClass)
        val requested = appWidgetManager.requestPinAppWidget(provider, Bundle(), successCallback)
        return if (requested) PinWidgetResult.PromptLaunched else PinWidgetResult.LauncherUnsupported
    }

    fun consumePendingPin(context: Context): Pair<String, String>? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val projectId = prefs.getString(KEY_LAST_PROJECT_ID, null) ?: return null
        val kind = prefs.getString(KEY_LAST_WIDGET_KIND, KIND_WIDGET) ?: KIND_WIDGET
        prefs.edit().remove(KEY_LAST_PROJECT_ID).remove(KEY_LAST_WIDGET_KIND).apply()
        return projectId to kind
    }

    suspend fun syncProjectToPlacedWidgets(context: Context, projectId: String, type: StudioType) {
        val app = context.applicationContext as IdolWidgetApplication
        val manager = GlanceAppWidgetManager(context)
        val glanceWidget = when (type) {
            StudioType.CLOCK -> IdolClockGlanceWidget()
            StudioType.CALENDAR -> IdolCalendarGlanceWidget()
            else -> IdolCustomGlanceWidget()
        }
        val glanceIds = manager.getGlanceIds(glanceWidget::class.java)
        for (glanceId in glanceIds) {
            val appWidgetId = manager.getAppWidgetId(glanceId)
            val binding = app.repository.getWidgetBinding(appWidgetId)
            if (binding?.projectId == projectId || binding == null) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetKeys.KEY_PROJECT_ID] = projectId
                    prefs[WidgetKeys.KEY_REVISION] = (prefs[WidgetKeys.KEY_REVISION] ?: 0) + 1
                }
                glanceWidget.update(context, glanceId)
            }
        }
    }

    const val KIND_WIDGET = "WIDGET"
    const val KIND_CLOCK = "CLOCK"
    const val KIND_CALENDAR = "CALENDAR"
}

class PinWidgetSuccessReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val extraProjectId = intent.getStringExtra(WidgetPinHelper.EXTRA_PROJECT_ID)
        val extraKind = intent.getStringExtra(WidgetPinHelper.EXTRA_WIDGET_KIND)
        val fallback = WidgetPinHelper.consumePendingPin(context)
        val projectId = extraProjectId ?: fallback?.first ?: return
        val kind = extraKind ?: fallback?.second ?: WidgetPinHelper.KIND_WIDGET

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as IdolWidgetApplication
                app.repository.bindAppWidget(appWidgetId, projectId, kind)
                val manager = GlanceAppWidgetManager(context)
                val glanceId = manager.getGlanceIdBy(appWidgetId)
                val glanceWidget = when (kind) {
                    WidgetPinHelper.KIND_CLOCK -> IdolClockGlanceWidget()
                    WidgetPinHelper.KIND_CALENDAR -> IdolCalendarGlanceWidget()
                    else -> IdolCustomGlanceWidget()
                }
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetKeys.KEY_PROJECT_ID] = projectId
                    prefs[WidgetKeys.KEY_REVISION] = (prefs[WidgetKeys.KEY_REVISION] ?: 0) + 1
                }
                glanceWidget.update(context, glanceId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
