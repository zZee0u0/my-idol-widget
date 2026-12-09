package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class StorageStats(
    val mediaBytes: Long,
    val thumbnailBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = mediaBytes + thumbnailBytes + cacheBytes
}

class MediaStorageManager(private val context: Context) {
    private val mediaDir: File
        get() = File(context.filesDir, "studio_media").apply { mkdirs() }

    private val thumbDir: File
        get() = File(context.filesDir, "studio_thumbnails").apply { mkdirs() }

    suspend fun importImageFromUri(
        uri: Uri,
        preserveTransparency: Boolean = false,
        maxDimensionPx: Int = 1600
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeUriToBitmap(uri) ?: return@runCatching null
            val scaled = scaleDownIfNeeded(bitmap, maxDimensionPx)
            val ext = if (preserveTransparency || scaled.hasAlpha()) "png" else "jpg"
            val outFile = File(mediaDir, "${UUID.randomUUID()}.$ext")
            FileOutputStream(outFile).use { stream ->
                if (ext == "png") {
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } else {
                    scaled.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                }
            }
            if (scaled !== bitmap) bitmap.recycle()
            scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveBitmapThumbnail(
        bitmap: Bitmap,
        namePrefix: String = "thumb"
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = scaleDownIfNeeded(bitmap, 480)
            val outFile = File(thumbDir, "${namePrefix}_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { stream ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, stream)
            }
            if (scaled !== bitmap) scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun createThumbnailFromPath(
        sourcePath: String,
        maxDimensionPx: Int = 420
    ): String? = withContext(Dispatchers.IO) {
        val bmp = loadBitmapSync(sourcePath, maxDimensionPx) ?: return@withContext null
        val saved = saveBitmapThumbnail(bmp, "preview")
        bmp.recycle()
        saved
    }

    fun loadBitmapSync(sourcePath: String?, maxDimensionPx: Int = 1024): Bitmap? {
        if (sourcePath.isNullOrBlank()) return null
        if (sourcePath.startsWith(DRAWABLE_PREFIX)) {
            val resId = resolveBundledDrawable(sourcePath.removePrefix(DRAWABLE_PREFIX)) ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, maxDimensionPx)
            opts.inJustDecodeBounds = false
            return BitmapFactory.decodeResource(context.resources, resId, opts)
        }
        val file = File(sourcePath)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, maxDimensionPx)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        StorageStats(
            mediaBytes = folderSize(mediaDir),
            thumbnailBytes = folderSize(thumbDir),
            cacheBytes = folderSize(context.cacheDir)
        )
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        val before = folderSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        before
    }

    private fun decodeUriToBitmap(uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxSide = max(w, h)
                if (maxSide > 2048) {
                    val ratio = 2048f / maxSide
                    decoder.setTargetSize((w * ratio).roundToInt(), (h * ratio).roundToInt())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimensionPx) return bitmap
        val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim * 2 || height / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    companion object {
        const val DRAWABLE_PREFIX = "drawable:"
        const val SAMPLE_SUNSET = "drawable:sample_sunset"
        const val SAMPLE_BOTANICAL = "drawable:sample_botanical"
        const val SAMPLE_HERO = "drawable:sample_hero"

        fun resolveBundledDrawable(key: String): Int? = when (key) {
            "sample_sunset" -> R.drawable.img_sample_sunset_1796781166935
            "sample_botanical" -> R.drawable.img_sample_botanical_1796781167349
            "sample_hero" -> R.drawable.img_studio_hero_1796781166730
            else -> null
        }

        val bundledSampleOptions: List<Pair<String, String>> = listOf(
            SAMPLE_SUNSET to "Twilight Ocean",
            SAMPLE_BOTANICAL to "Golden Botanical",
            SAMPLE_HERO to "Studio Tiles"
        )
    }
}
