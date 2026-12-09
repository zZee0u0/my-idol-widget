package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.local.MediaStorageManager
import com.example.data.model.BackgroundMode
import com.example.data.model.BackgroundSpec
import com.example.data.model.BorderShadowSpec
import com.example.ui.components.parseHexColor
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object WidgetKeys {
    val KEY_PROJECT_ID = stringPreferencesKey("widget_project_id")
    val KEY_REVISION = intPreferencesKey("widget_revision")
}

fun calculateWidgetMemoryCapBytes(context: Context): Long {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bounds = context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            return 6L * bounds.width().toLong() * bounds.height().toLong()
        }
    }
    val dm = context.resources.displayMetrics
    return 6L * dm.widthPixels.toLong() * dm.heightPixels.toLong()
}

fun decodeDownsampledWidgetBitmap(
    context: Context,
    sourcePath: String?,
    distinctImageCount: Int = 1,
    maxWidthDp: Int = 260,
    maxHeightDp: Int = 260,
    config: Bitmap.Config = Bitmap.Config.RGB_565
): Bitmap? {
    if (sourcePath.isNullOrBlank()) return null
    val density = context.resources.displayMetrics.density
    val targetWidthPx = max(1, (maxWidthDp * density).toInt())
    val targetHeightPx = max(1, (maxHeightDp * density).toInt())
    val requestedBytesPerPixel = when (config) {
        Bitmap.Config.ALPHA_8 -> 1L
        Bitmap.Config.RGB_565 -> 2L
        else -> 4L
    }
    val perImageCapBytes = calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)

    if (sourcePath.startsWith(MediaStorageManager.DRAWABLE_PREFIX)) {
        val resId = MediaStorageManager.resolveBundledDrawable(
            sourcePath.removePrefix(MediaStorageManager.DRAWABLE_PREFIX)
        ) ?: return null
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inPreferredConfig = config
        }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sampleSize = computeBoundedSampleSize(bounds, targetWidthPx, targetHeightPx, requestedBytesPerPixel, perImageCapBytes)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = config
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    val sourceFile = File(sourcePath)
    if (!sourceFile.exists()) return null
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
        inPreferredConfig = config
    }
    BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
    val sampleSize = computeBoundedSampleSize(bounds, targetWidthPx, targetHeightPx, requestedBytesPerPixel, perImageCapBytes)
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = config
    }
    return BitmapFactory.decodeFile(sourceFile.absolutePath, opts)
}

private fun computeBoundedSampleSize(
    bounds: BitmapFactory.Options,
    targetWidthPx: Int,
    targetHeightPx: Int,
    bytesPerPixel: Long,
    perImageCapBytes: Long
): Int {
    var sampleSize = 1
    while (
        (bounds.outWidth / (sampleSize * 2) >= targetWidthPx &&
            bounds.outHeight / (sampleSize * 2) >= targetHeightPx) ||
        (bounds.outWidth / sampleSize > targetWidthPx * 2) ||
        (bounds.outHeight / sampleSize > targetHeightPx * 2)
    ) {
        sampleSize *= 2
    }
    while ((max(1, bounds.outWidth / sampleSize).toLong() * max(1, bounds.outHeight / sampleSize).toLong() * bytesPerPixel) > perImageCapBytes) {
        sampleSize *= 2
    }
    return sampleSize
}

fun renderWidgetBackgroundBitmap(
    context: Context,
    background: BackgroundSpec,
    borderShadow: BorderShadowSpec,
    widthPx: Int = 360,
    heightPx: Int = 360
): Bitmap {
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val radius = (borderShadow.cornerRadiusDp * 1.8f).coerceIn(0f, minOf(widthPx, heightPx) / 2f)
    val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
    val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

    canvas.save()
    canvas.clipPath(clipPath)

    val alphaInt = (background.opacity.coerceIn(0.1f, 1f) * 255).toInt()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }

    when (background.mode) {
        BackgroundMode.SOLID -> {
            paint.color = parseHexColor(background.solidHex).toArgb()
            canvas.drawRect(rect, paint)
        }
        BackgroundMode.GRADIENT -> {
            val stops = background.gradientStops.ifEmpty { listOf("#FFE0E6", "#FFE8C8") }
            val colors = if (stops.size == 1) {
                intArrayOf(parseHexColor(stops[0]).toArgb(), parseHexColor(stops[0]).toArgb())
            } else {
                stops.map { parseHexColor(it).toArgb() }.toIntArray()
            }
            val angleRad = background.gradientAngleDeg * (PI / 180.0)
            paint.shader = LinearGradient(
                0f, 0f,
                (cos(angleRad) * widthPx + widthPx / 2f).toFloat(),
                (sin(angleRad) * heightPx + heightPx / 2f).toFloat(),
                colors,
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(rect, paint)
        }
        BackgroundMode.IMAGE -> {
            val img = decodeDownsampledWidgetBitmap(
                context = context,
                sourcePath = background.imagePath,
                distinctImageCount = 2,
                maxWidthDp = 220,
                maxHeightDp = 220,
                config = Bitmap.Config.RGB_565
            )
            if (img != null) {
                canvas.drawBitmap(img, null, rect, paint)
                img.recycle()
            } else {
                paint.color = parseHexColor(background.solidHex).toArgb()
                canvas.drawRect(rect, paint)
            }
        }
    }
    canvas.restore()

    if (borderShadow.borderWidthDp > 0f) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderShadow.borderWidthDp * 2.2f
            color = parseHexColor(borderShadow.borderHex, Color.White).toArgb()
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    return bmp
}
