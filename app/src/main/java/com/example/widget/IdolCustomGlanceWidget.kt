package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.IdolWidgetApplication
import com.example.MainActivity
import com.example.data.local.MediaStorageManager
import com.example.data.model.StudioType
import com.example.data.model.WidgetDesignConfig
import com.example.data.model.fromStudioJsonOrNull
import com.example.ui.components.parseHexColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class IdolCustomGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IdolCustomGlanceWidget()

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

class IdolCustomGlanceWidget : GlanceAppWidget() {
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
            ?: repo.getLatestByType(StudioType.WIDGET)

        val config = project?.payloadJson?.fromStudioJsonOrNull<WidgetDesignConfig>()
            ?: WidgetDesignConfig(
                photoPaths = listOf(MediaStorageManager.SAMPLE_SUNSET),
                titleText = "My Idol Widget",
                subtitleText = "Tap to customize"
            )

        val bgBitmap = renderWidgetBackgroundBitmap(
            context = context,
            background = config.background,
            borderShadow = config.borderShadow,
            widthPx = 360,
            heightPx = 360
        )

        val photos = config.photoPaths.ifEmpty {
            listOf(MediaStorageManager.SAMPLE_SUNSET)
        }
        val decodedPhotos = photos.take(3).mapNotNull { path ->
            decodeDownsampledWidgetBitmap(
                context = context,
                sourcePath = path,
                distinctImageCount = photos.size.coerceIn(1, 3) + 1,
                maxWidthDp = 240,
                maxHeightDp = 240,
                config = Bitmap.Config.RGB_565
            )
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val _revision = prefs[WidgetKeys.KEY_REVISION] ?: 0
            GlanceTheme {
                CustomWidgetContent(
                    config = config,
                    bgBitmap = bgBitmap,
                    photos = decodedPhotos
                )
            }
        }
    }

    @Composable
    private fun CustomWidgetContent(
        config: WidgetDesignConfig,
        bgBitmap: Bitmap,
        photos: List<Bitmap>
    ) {
        val size = LocalSize.current
        val cornerDp = config.borderShadow.cornerRadiusDp.coerceIn(0f, 28f).dp
        val padDp = config.borderShadow.paddingDp.coerceIn(4f, 20f).dp
        val textColor = parseHexColor(config.textStyle.colorHex, Color.White)
        val glanceFont = when (config.textStyle.fontKey) {
            "playfair", "serif" -> FontFamily.Serif
            "jetbrains_mono" -> FontFamily.Monospace
            else -> FontFamily.SansSerif
        }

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
                contentAlignment = Alignment.BottomStart
            ) {
                if (photos.size == 1) {
                    Image(
                        provider = ImageProvider(photos[0]),
                        contentDescription = config.titleText,
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius((config.borderShadow.cornerRadiusDp - 6f).coerceAtLeast(8f).dp)
                    )
                } else if (photos.size > 1) {
                    Row(modifier = GlanceModifier.fillMaxSize()) {
                        photos.forEachIndexed { idx, bmp ->
                            if (idx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = config.titleText,
                                contentScale = ContentScale.Crop,
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .fillMaxHeight()
                                    .cornerRadius(12.dp)
                            )
                        }
                    }
                }

                if (config.showTextOverlay && (config.titleText.isNotBlank() || config.subtitleText.isNotBlank())) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (config.titleText.isNotBlank()) {
                            Text(
                                text = config.titleText,
                                style = TextStyle(
                                    color = ColorProvider(textColor, textColor),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (size.width < 150.dp) 14.sp else 17.sp,
                                    fontFamily = glanceFont
                                ),
                                maxLines = 1
                            )
                        }
                        if (config.subtitleText.isNotBlank() && size.height > 120.dp) {
                            Text(
                                text = config.subtitleText,
                                style = TextStyle(
                                    color = ColorProvider(textColor, textColor),
                                    fontSize = 11.sp,
                                    fontFamily = glanceFont
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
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
            setTextViewText(android.R.id.text1, "Tap to configure My Idol Widget")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        private val RESPONSIVE_BUCKETS = setOf(
            DpSize(120.dp, 120.dp),
            DpSize(250.dp, 120.dp),
            DpSize(250.dp, 250.dp)
        )
    }
}
