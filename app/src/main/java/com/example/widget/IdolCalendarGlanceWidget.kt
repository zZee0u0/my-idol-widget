package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.IdolWidgetApplication
import com.example.MainActivity
import com.example.data.model.CalendarDesignConfig
import com.example.data.model.CalendarLayoutMode
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.ui.components.parseHexColor
import com.example.ui.screens.buildMonthCalendarGrid
import com.example.ui.screens.weekdayHeaders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class IdolCalendarGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IdolCalendarGlanceWidget()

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

class IdolCalendarGlanceWidget : GlanceAppWidget() {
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
            ?: repo.getLatestByType(StudioType.CALENDAR)

        val config = project?.payloadJson?.fromStudioJsonOrNull<CalendarDesignConfig>()
            ?: CalendarDesignConfig()

        val bgBitmap = renderWidgetBackgroundBitmap(
            context = context,
            background = config.background,
            borderShadow = config.borderShadow,
            widthPx = 380,
            heightPx = 300
        )

        val sidePhoto = if (config.layoutMode == CalendarLayoutMode.SPLIT_PHOTO_DATE) {
            decodeDownsampledWidgetBitmap(
                context = context,
                sourcePath = config.photoPath,
                distinctImageCount = 2,
                maxWidthDp = 150,
                maxHeightDp = 220,
                config = Bitmap.Config.RGB_565
            )
        } else null

        val gridBitmap = if (config.layoutMode != CalendarLayoutMode.MINIMAL_DATE) {
            renderCalendarGridBitmap(config)
        } else null

        provideContent {
            val prefs = currentState<Preferences>()
            val _revision = prefs[WidgetKeys.KEY_REVISION] ?: 0
            GlanceTheme {
                CalendarGlanceContent(
                    config = config,
                    bgBitmap = bgBitmap,
                    sidePhoto = sidePhoto,
                    gridBitmap = gridBitmap
                )
            }
        }
    }

    @Composable
    private fun CalendarGlanceContent(
        config: CalendarDesignConfig,
        bgBitmap: Bitmap,
        sidePhoto: Bitmap?,
        gridBitmap: Bitmap?
    ) {
        val cornerDp = config.borderShadow.cornerRadiusDp.coerceIn(0f, 28f).dp
        val padDp = config.borderShadow.paddingDp.coerceIn(6f, 18f).dp
        val now = Calendar.getInstance()
        val todayDay = now.get(Calendar.DAY_OF_MONTH).toString()
        val monthShort = SimpleDateFormat("MMM", Locale.getDefault()).format(now.time).uppercase()
        val dayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(now.time)
        val ink = parseHexColor(config.textStyle.colorHex, Color(0xFF1F172C))
        val accent = parseHexColor(config.highlightHex, Color(0xFFE85D75))

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(cornerDp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Image(
                provider = ImageProvider(bgBitmap),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize()
            )
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(padDp),
                contentAlignment = Alignment.Center
            ) {
                when (config.layoutMode) {
                    CalendarLayoutMode.MINIMAL_DATE -> {
                        Column(
                            modifier = GlanceModifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = monthShort,
                                style = TextStyle(
                                    color = ColorProvider(accent, accent),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                            Text(
                                text = todayDay,
                                style = TextStyle(
                                    color = ColorProvider(ink, ink),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 40.sp
                                )
                            )
                            Text(
                                text = dayName,
                                style = TextStyle(
                                    color = ColorProvider(ink, ink),
                                    fontSize = 13.sp
                                )
                            )
                        }
                    }

                    CalendarLayoutMode.SPLIT_PHOTO_DATE -> {
                        Row(modifier = GlanceModifier.fillMaxSize()) {
                            if (sidePhoto != null) {
                                Image(
                                    provider = ImageProvider(sidePhoto),
                                    contentDescription = "Calendar photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .fillMaxHeight()
                                        .cornerRadius(12.dp)
                                )
                                Spacer(modifier = GlanceModifier.width(8.dp))
                            }
                            if (gridBitmap != null) {
                                Image(
                                    provider = ImageProvider(gridBitmap),
                                    contentDescription = "Monthly calendar",
                                    contentScale = ContentScale.Fit,
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }

                    CalendarLayoutMode.MONTHLY_GRID -> {
                        if (gridBitmap != null) {
                            Image(
                                provider = ImageProvider(gridBitmap),
                                contentDescription = "Monthly calendar",
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    private fun renderCalendarGridBitmap(config: CalendarDesignConfig): Bitmap {
        val w = 440
        val h = 340
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val now = Calendar.getInstance()
        val today = now.get(Calendar.DAY_OF_MONTH)
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time)
        val headers = weekdayHeaders(config.weekStartDay)
        val cells = buildMonthCalendarGrid(now, config.weekStartDay)

        val ink = parseHexColor(config.textStyle.colorHex, Color(0xFF1F172C)).toArgb()
        val accent = parseHexColor(config.highlightHex, Color(0xFFE85D75)).toArgb()
        val accentText = parseHexColor(config.highlightTextHex, Color.White).toArgb()

        var yCursor = 28f
        if (config.showMonthHeader) {
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                textSize = 26f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(monthTitle, 14f, yCursor, headerPaint)
            yCursor += 34f
        }

        val colW = w / 7f
        val dayHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        headers.forEachIndexed { idx, label ->
            canvas.drawText(label, idx * colW + colW / 2f, yCursor, dayHeaderPaint)
        }
        yCursor += 20f

        val weeks = cells.chunked(7)
        val rowH = ((h - yCursor) / weeks.size.coerceAtLeast(1)).coerceAtLeast(32f)
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 19f
            textAlign = Paint.Align.CENTER
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
        }

        weeks.forEachIndexed { rIdx, row ->
            val cy = yCursor + rIdx * rowH + rowH / 2f
            row.forEachIndexed { cIdx, dayNum ->
                if (dayNum != null) {
                    val cx = cIdx * colW + colW / 2f
                    if (dayNum == today) {
                        val r = minOf(colW, rowH) * 0.36f
                        canvas.drawOval(RectF(cx - r, cy - r, cx + r, cy + r), badgePaint)
                        dayPaint.color = accentText
                        dayPaint.typeface = Typeface.DEFAULT_BOLD
                    } else {
                        dayPaint.color = ink
                        dayPaint.typeface = Typeface.DEFAULT
                    }
                    canvas.drawText(dayNum.toString(), cx, cy + 6f, dayPaint)
                }
            }
        }
        return bmp
    }

    companion object {
        private val RESPONSIVE_BUCKETS = setOf(
            DpSize(140.dp, 140.dp),
            DpSize(250.dp, 200.dp),
            DpSize(280.dp, 250.dp)
        )
    }
}
