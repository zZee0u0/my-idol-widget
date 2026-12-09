package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.IdolWidgetApplication
import com.example.MainActivity
import com.example.R
import com.example.data.model.ClockDesignConfig
import com.example.data.model.ClockStyle
import com.example.data.model.StudioType
import com.example.data.model.TextAlignOption
import com.example.data.model.fromStudioJsonOrNull
import com.example.ui.components.parseHexColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class IdolClockGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IdolClockGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        SyncWidgetsWorker.schedulePeriodic(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as IdolWidgetApplication).repository
                appWidgetIds.forEach { repo.removeWidgetBinding(it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class IdolClockGlanceWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as IdolWidgetApplication
        val repo = app.repository
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

        val binding = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            repo.getWidgetBinding(appWidgetId)
        } else null

        val project = binding?.let { repo.getProject(it.projectId) }
            ?: repo.getLatestByType(StudioType.CLOCK)

        val config = project?.payloadJson?.fromStudioJsonOrNull<ClockDesignConfig>()
            ?: ClockDesignConfig()

        val bgBitmap = renderWidgetBackgroundBitmap(
            context = context,
            background = config.background,
            borderShadow = config.borderShadow,
            widthPx = 360,
            heightPx = 220
        )

        val clockRemoteViews = buildLiveClockRemoteViews(context, config)

        provideContent {
            val prefs = currentState<Preferences>()
            val _revision = prefs[WidgetKeys.KEY_REVISION] ?: 0
            GlanceTheme {
                val cornerDp = config.borderShadow.cornerRadiusDp.coerceIn(0f, 28f).dp
                val padDp = config.borderShadow.paddingDp.coerceIn(6f, 20f).dp
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(cornerDp)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(bgBitmap),
                        contentDescription = null,
                        contentScale = androidx.glance.layout.ContentScale.FillBounds,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(padDp),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidRemoteViews(clockRemoteViews)
                    }
                }
            }
        }
    }

    private fun buildLiveClockRemoteViews(
        context: Context,
        config: ClockDesignConfig
    ): RemoteViews {
        val textColor = parseHexColor(config.textStyle.colorHex, Color(0xFF1F172C)).toArgb()
        return if (config.style == ClockStyle.ANALOG) {
            RemoteViews(context.packageName, R.layout.glance_clock_analog).apply {
                setViewVisibility(R.id.widget_analog_date, if (config.showDate) View.VISIBLE else View.GONE)
                setTextColor(R.id.widget_analog_date, textColor)
            }
        } else {
            val timeFormat = buildString {
                append(if (config.is24Hour) "HH:mm" else "h:mm")
                if (config.showSeconds) append(":ss")
                if (!config.is24Hour) append(" a")
            }
            val gravity = when (config.textStyle.alignment) {
                TextAlignOption.START -> Gravity.START or Gravity.CENTER_VERTICAL
                TextAlignOption.CENTER -> Gravity.CENTER
                TextAlignOption.END -> Gravity.END or Gravity.CENTER_VERTICAL
            }
            RemoteViews(context.packageName, R.layout.glance_clock_digital).apply {
                setCharSequence(R.id.widget_digital_clock, "setFormat12Hour", timeFormat)
                setCharSequence(R.id.widget_digital_clock, "setFormat24Hour", timeFormat)
                setTextColor(R.id.widget_digital_clock, textColor)
                setTextViewTextSize(
                    R.id.widget_digital_clock,
                    TypedValue.COMPLEX_UNIT_SP,
                    (config.textStyle.sizeSp * config.clockSizeScale).coerceIn(18f, 52f)
                )
                setInt(R.id.widget_clock_container, "setGravity", gravity)
                setViewVisibility(R.id.widget_digital_date, if (config.showDate) View.VISIBLE else View.GONE)
                setTextColor(R.id.widget_digital_date, textColor)
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Idol Clock Widget")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        private val RESPONSIVE_BUCKETS = setOf(
            DpSize(130.dp, 110.dp),
            DpSize(250.dp, 120.dp),
            DpSize(250.dp, 220.dp)
        )
    }
}
