package com.example.ui.screens

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.data.model.BackgroundMode
import com.example.data.model.BorderShadowSpec
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.ShapeKind
import com.example.data.model.StickerItemConfig
import com.example.data.model.StudioType
import com.example.data.model.WallpaperDesignConfig
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.FreeformStageCanvas
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Idol Wallpaper") }
    var config by remember {
        mutableStateOf(
            WallpaperDesignConfig(baseImagePath = MediaStorageManager.SAMPLE_SUNSET)
        )
    }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }
    var showApplyDialog by remember { mutableStateOf(false) }

    val savedStickers by repository.observeByType(StudioType.STICKER).collectAsState(initial = emptyList())

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<WallpaperDesignConfig>()?.let {
                    config = it
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri) ?: return@launch
                config = config.copy(baseImagePath = path)
            }
        }
    }

    Scaffold(
        topBar = {
            StudioEditorTopBar(
                title = title,
                onTitleChange = { title = it },
                onBack = onBack,
                extraActionLabel = "Apply",
                onExtraAction = { showApplyDialog = true },
                onSave = {
                    scope.launch {
                        val thumb = (config.baseImagePath ?: config.background.imagePath)?.let {
                            repository.mediaStorage.createThumbnailFromPath(it)
                        }
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.WALLPAPER,
                            title = title,
                            payloadJson = config.toStudioJson(),
                            thumbnailPath = thumb
                        )
                        currentProjectId = saved.id
                        onMessage("Saved wallpaper \"$title\"")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Phone-proportioned Wallpaper Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(230.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    StudioBackgroundBox(
                        background = config.background,
                        borderShadow = BorderShadowSpec(cornerRadiusDp = 22f, paddingDp = 0f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (!config.baseImagePath.isNullOrBlank()) {
                            StudioImageView(
                                sourcePath = config.baseImagePath,
                                contentDescription = "Wallpaper base image",
                                contentScale = ContentScale.Crop,
                                blurDp = config.blurRadiusDp.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = config.imageScale
                                        scaleY = config.imageScale
                                        rotationZ = config.imageRotationDeg
                                        translationX = config.imageOffsetX * size.width
                                        translationY = config.imageOffsetY * size.height
                                    }
                            )
                        }
                        if (config.overlayAlpha > 0.01f) {
                            val colors = config.overlayGradientHexes.map {
                                parseHexColor(it).copy(alpha = config.overlayAlpha)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colors))
                            )
                        }
                        FreeformStageCanvas(
                            aspectRatio = 9f / 16f,
                            background = com.example.data.model.BackgroundSpec(
                                mode = BackgroundMode.SOLID,
                                solidHex = "#000000",
                                opacity = 0f
                            ),
                            borderShadow = BorderShadowSpec(cornerRadiusDp = 0f, paddingDp = 0f, shadowDp = 0f),
                            elements = config.elements,
                            selectedElementId = selectedElementId,
                            onSelectElement = { selectedElementId = it },
                            onMoveElement = { id, nx, ny ->
                                config = config.copy(
                                    elements = config.elements.map {
                                        if (it.id == id) it.copy(xFraction = nx, yFraction = ny) else it
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Image", "Effects", "Decorate", "Apply").forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, maxLines = 1) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("wallpaper_import_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Photo")
                            }
                            OutlinedButton(onClick = { config = config.copy(baseImagePath = null) }) {
                                Text("Gradient Only")
                            }
                        }
                        StudioSliderRow(
                            label = "Zoom / Crop",
                            valueText = "${String.format("%.2f", config.imageScale)}x",
                            value = config.imageScale,
                            range = 0.7f..2.6f,
                            onValueChange = { config = config.copy(imageScale = it) }
                        )
                        StudioSliderRow(
                            label = "Reposition X",
                            valueText = "${(config.imageOffsetX * 100).toInt()}%",
                            value = config.imageOffsetX,
                            range = -0.5f..0.5f,
                            onValueChange = { config = config.copy(imageOffsetX = it) }
                        )
                        StudioSliderRow(
                            label = "Reposition Y",
                            valueText = "${(config.imageOffsetY * 100).toInt()}%",
                            value = config.imageOffsetY,
                            range = -0.5f..0.5f,
                            onValueChange = { config = config.copy(imageOffsetY = it) }
                        )
                        StudioSliderRow(
                            label = "Rotate",
                            valueText = "${config.imageRotationDeg.toInt()}°",
                            value = config.imageRotationDeg,
                            range = -180f..180f,
                            onValueChange = { config = config.copy(imageRotationDeg = it) }
                        )
                    }

                    1 -> {
                        BackgroundEditorPanel(
                            spec = config.background,
                            onUpdate = { config = config.copy(background = it) }
                        )
                        StudioSliderRow(
                            label = "Photo Blur",
                            valueText = "${config.blurRadiusDp.toInt()} dp",
                            value = config.blurRadiusDp,
                            range = 0f..24f,
                            onValueChange = { config = config.copy(blurRadiusDp = it) }
                        )
                        ColorSwatchPickerRow(
                            label = "Overlay Top Color",
                            selectedHex = config.overlayGradientHexes.firstOrNull() ?: "#000000",
                            onColorSelected = { hex ->
                                val second = config.overlayGradientHexes.getOrElse(1) { "#000000" }
                                config = config.copy(overlayGradientHexes = listOf(hex, second))
                            }
                        )
                        StudioSliderRow(
                            label = "Overlay Opacity",
                            valueText = "${(config.overlayAlpha * 100).toInt()}%",
                            value = config.overlayAlpha,
                            range = 0f..0.75f,
                            onValueChange = { config = config.copy(overlayAlpha = it) }
                        )
                    }

                    2 -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Button(onClick = {
                                val el = FreeformElement(
                                    kind = FreeformElementKind.TEXT,
                                    text = "Stay Golden",
                                    widthFraction = 0.7f,
                                    heightFraction = 0.14f,
                                    textStyle = com.example.data.model.TextStyleSpec(colorHex = "#FFFFFF", sizeSp = 22f)
                                )
                                config = config.copy(elements = config.elements + el)
                                selectedElementId = el.id
                            }) {
                                Icon(Icons.Default.TextFields, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Text")
                            }
                            Button(onClick = {
                                val el = FreeformElement(
                                    kind = FreeformElementKind.SHAPE,
                                    shapeKind = ShapeKind.STAR,
                                    fillHex = "#FFD166",
                                    widthFraction = 0.25f,
                                    heightFraction = 0.16f
                                )
                                config = config.copy(elements = config.elements + el)
                                selectedElementId = el.id
                            }) {
                                Icon(Icons.Default.Category, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Shape")
                            }
                        }

                        if (savedStickers.isNotEmpty()) {
                            Text("Add Sticker from Collection", style = MaterialTheme.typography.labelLarge)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                savedStickers.forEach { sticker ->
                                    val cfg = sticker.payloadJson.fromStudioJsonOrNull<StickerItemConfig>()
                                    OutlinedButton(onClick = {
                                        val el = FreeformElement(
                                            kind = FreeformElementKind.STICKER,
                                            imagePath = cfg?.imagePath,
                                            widthFraction = 0.32f,
                                            heightFraction = 0.2f
                                        )
                                        config = config.copy(elements = config.elements + el)
                                        selectedElementId = el.id
                                    }) {
                                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(sticker.title)
                                    }
                                }
                            }
                        }

                        selectedElementId?.let { selId ->
                            val el = config.elements.firstOrNull { it.id == selId }
                            if (el != null && el.kind == FreeformElementKind.TEXT) {
                                OutlinedTextField(
                                    value = el.text,
                                    onValueChange = { txt ->
                                        config = config.copy(elements = config.elements.map {
                                            if (it.id == selId) it.copy(text = txt) else it
                                        })
                                    },
                                    label = { Text("Selected Text") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (el != null) {
                                OutlinedButton(onClick = {
                                    config = config.copy(elements = config.elements.filterNot { it.id == selId })
                                    selectedElementId = null
                                }) {
                                    Text("Remove Selected Layer")
                                }
                            }
                        }
                    }

                    3 -> {
                        Text("Apply Wallpaper to Device", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Renders your custom composition at high resolution and applies it using Android WallpaperManager.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showApplyDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_wallpaper_button")
                        ) {
                            Icon(Icons.Default.Wallpaper, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Set as Device Wallpaper")
                        }
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Set Wallpaper") },
            text = { Text("Choose where to apply this custom wallpaper:") },
            confirmButton = {
                Button(onClick = {
                    showApplyDialog = false
                    scope.launch {
                        val ok = applyWallpaperDesign(context, repository.mediaStorage, config, WallpaperManager.FLAG_SYSTEM)
                        onMessage(if (ok) "Home-screen wallpaper updated!" else "Could not apply wallpaper on this device.")
                    }
                }) {
                    Text("Home Screen")
                }
            },
            dismissButton = {
                Row {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        TextButton(onClick = {
                            showApplyDialog = false
                            scope.launch {
                                val ok = applyWallpaperDesign(
                                    context,
                                    repository.mediaStorage,
                                    config,
                                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                )
                                onMessage(if (ok) "Home & Lock wallpapers updated!" else "Could not apply wallpaper.")
                            }
                        }) {
                            Text("Both")
                        }
                    }
                    TextButton(onClick = { showApplyDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

private suspend fun applyWallpaperDesign(
    context: Context,
    mediaStorage: MediaStorageManager,
    config: WallpaperDesignConfig,
    flags: Int
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val w = 1080
        val h = 1920
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw Background
        val bg = config.background
        when (bg.mode) {
            BackgroundMode.SOLID -> {
                canvas.drawColor(parseHexColor(bg.solidHex).toArgb())
            }
            BackgroundMode.GRADIENT -> {
                val stops = bg.gradientStops.ifEmpty { listOf("#F9DDE4", "#FFF2DF") }
                val colors = stops.map { parseHexColor(it).toArgb() }.toIntArray()
                val paint = Paint().apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundMode.IMAGE -> {
                canvas.drawColor(parseHexColor(bg.solidHex).toArgb())
            }
        }

        // Draw Base Photo
        mediaStorage.loadBitmapSync(config.baseImagePath, 1920)?.let { src ->
            canvas.save()
            canvas.translate(w / 2f + config.imageOffsetX * w, h / 2f + config.imageOffsetY * h)
            canvas.rotate(config.imageRotationDeg)
            canvas.scale(config.imageScale, config.imageScale)
            val aspectSrc = src.width.toFloat() / src.height.toFloat()
            val aspectDst = w.toFloat() / h.toFloat()
            val drawW: Float
            val drawH: Float
            if (aspectSrc > aspectDst) {
                drawH = h.toFloat()
                drawW = drawH * aspectSrc
            } else {
                drawW = w.toFloat()
                drawH = drawW / aspectSrc
            }
            canvas.drawBitmap(src, null, RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f), Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
            src.recycle()
        }

        // Overlay Gradient
        if (config.overlayAlpha > 0.01f) {
            val colors = config.overlayGradientHexes.map {
                parseHexColor(it).copy(alpha = config.overlayAlpha).toArgb()
            }.toIntArray()
            val paint = Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors, null, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }

        // Elements (stickers, shapes, text)
        config.elements.sortedBy { it.zIndex }.forEach { el ->
            val cx = el.xFraction * w
            val cy = el.yFraction * h
            val ew = el.widthFraction * w * el.scale
            val eh = el.heightFraction * h * el.scale
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(el.rotationDeg)
            when (el.kind) {
                FreeformElementKind.TEXT -> {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = parseHexColor(el.textStyle.colorHex, Color.White).toArgb()
                        textSize = el.textStyle.sizeSp * 3.2f
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(el.text, 0f, 0f, tp)
                }
                FreeformElementKind.STICKER, FreeformElementKind.PHOTO -> {
                    mediaStorage.loadBitmapSync(el.imagePath, 720)?.let { bmp ->
                        canvas.drawBitmap(bmp, null, RectF(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f), Paint(Paint.ANTI_ALIAS_FLAG))
                        bmp.recycle()
                    }
                }
                FreeformElementKind.SHAPE -> {
                    val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = parseHexColor(el.fillHex).toArgb()
                    }
                    canvas.drawOval(RectF(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f), sp)
                }
            }
            canvas.restore()
        }

        val wm = WallpaperManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            wm.setBitmap(out, null, true, flags)
        } else {
            wm.setBitmap(out)
        }
        out.recycle()
        true
    }.getOrDefault(false)
}
