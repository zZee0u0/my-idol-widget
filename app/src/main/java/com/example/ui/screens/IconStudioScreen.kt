package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.data.local.MediaStorageManager
import com.example.data.model.CustomIconConfig
import com.example.data.model.IconShapeOption
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class LaunchableAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String
)

@Composable
fun IconStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Custom App Icon") }
    var config by remember {
        mutableStateOf(
            CustomIconConfig(imagePath = MediaStorageManager.SAMPLE_SUNSET)
        )
    }
    var currentProjectId by remember { mutableStateOf(projectId) }
    var showAppPicker by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<LaunchableAppInfo>>(emptyList()) }

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<CustomIconConfig>()?.let {
                    config = it
                }
            }
        }
        installedApps = loadLaunchableApps(context)
    }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri, preserveTransparency = true) ?: return@launch
                config = config.copy(imagePath = path)
            }
        }
    }

    Scaffold(
        topBar = {
            StudioEditorTopBar(
                title = title,
                onTitleChange = { title = it },
                onBack = onBack,
                onSave = {
                    scope.launch {
                        val thumb = config.imagePath?.let { repository.mediaStorage.createThumbnailFromPath(it) }
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.ICON_PACK,
                            title = title,
                            payloadJson = config.toStudioJson(),
                            thumbnailPath = thumb
                        )
                        currentProjectId = saved.id
                        onMessage("Saved custom icon \"$title\"")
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
            // Live Icon Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val iconShape = when (config.shape) {
                        IconShapeOption.CIRCLE -> CircleShape
                        IconShapeOption.SQUIRCLE -> RoundedCornerShape(30.dp)
                        IconShapeOption.HEXAGON -> GenericShape { size, _ ->
                            val r = minOf(size.width, size.height) / 2f
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            for (i in 0 until 6) {
                                val a = (i * 60.0 - 90.0) * (PI / 180.0)
                                val x = cx + (r * cos(a)).toFloat()
                                val y = cy + (r * sin(a)).toFloat()
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(config.cornerRadiusDp.dp)
                    }

                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(iconShape)
                            .background(parseHexColor(config.backgroundHex))
                            .then(
                                if (config.borderWidthDp > 0f) {
                                    Modifier.border(
                                        config.borderWidthDp.dp,
                                        parseHexColor(config.borderHex),
                                        iconShape
                                    )
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!config.imagePath.isNullOrBlank()) {
                            StudioImageView(
                                sourcePath = config.imagePath,
                                contentDescription = config.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = config.imageScale
                                        scaleY = config.imageScale
                                    }
                            )
                        } else {
                            Icon(Icons.Default.Apps, null, modifier = Modifier.size(44.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = config.label.ifBlank { "App" },
                        style = MaterialTheme.typography.labelLarge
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("icon_upload_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Icon Image")
                    }
                    OutlinedButton(onClick = {
                        config = config.copy(imagePath = MediaStorageManager.SAMPLE_BOTANICAL)
                    }) {
                        Text("Sample Art")
                    }
                }

                OutlinedTextField(
                    value = config.label,
                    onValueChange = { config = config.copy(label = it) },
                    label = { Text("Shortcut Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.collectionName,
                    onValueChange = { config = config.copy(collectionName = it) },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Icon Shape", style = MaterialTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    IconShapeOption.entries.forEach { shape ->
                        FilterChip(
                            selected = config.shape == shape,
                            onClick = { config = config.copy(shape = shape) },
                            label = { Text(shape.label) }
                        )
                    }
                }

                if (config.shape == IconShapeOption.ROUNDED_SQUARE) {
                    StudioSliderRow(
                        label = "Corner Radius",
                        valueText = "${config.cornerRadiusDp.toInt()} dp",
                        value = config.cornerRadiusDp,
                        range = 0f..44f,
                        onValueChange = { config = config.copy(cornerRadiusDp = it) }
                    )
                }
                StudioSliderRow(
                    label = "Icon Image Scale / Crop",
                    valueText = "${String.format("%.2f", config.imageScale)}x",
                    value = config.imageScale,
                    range = 0.5f..2.2f,
                    onValueChange = { config = config.copy(imageScale = it) }
                )

                ColorSwatchPickerRow(
                    label = "Background Fill",
                    selectedHex = config.backgroundHex,
                    onColorSelected = { config = config.copy(backgroundHex = it) }
                )
                StudioSliderRow(
                    label = "Border Width",
                    valueText = "${config.borderWidthDp.toInt()} dp",
                    value = config.borderWidthDp,
                    range = 0f..8f,
                    onValueChange = { config = config.copy(borderWidthDp = it) }
                )
                if (config.borderWidthDp > 0f) {
                    ColorSwatchPickerRow(
                        label = "Border Color",
                        selectedHex = config.borderHex,
                        onColorSelected = { config = config.copy(borderHex = it) }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Assign to App Shortcut", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Android creates a custom pinned shortcut on your home screen (note: launchers do not allow apps to universally replace system app icons).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val targetDesc = if (!config.targetPackageName.isNullOrBlank()) {
                            "Target App: ${config.targetPackageName}"
                        } else {
                            "No target app selected yet (defaults to opening My Idol Widget)"
                        }
                        Text(targetDesc, style = MaterialTheme.typography.labelMedium)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showAppPicker = true }) {
                                Text("Choose App")
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val ok = pinCustomAppShortcut(context, repository.mediaStorage, config)
                                        if (ok) {
                                            onMessage("Shortcut pin dialog requested for \"${config.label}\"")
                                        } else {
                                            onMessage("Current launcher does not support pinned shortcuts.")
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("pin_custom_shortcut_button")
                            ) {
                                Icon(Icons.Default.AddToHomeScreen, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pin Shortcut")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Select Target App") },
            text = {
                Column(
                    modifier = Modifier
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (installedApps.isEmpty()) {
                        Text("No launchable apps returned by launcher query.")
                    } else {
                        installedApps.forEach { app ->
                            ListItem(
                                headlineContent = { Text(app.label) },
                                supportingContent = { Text(app.packageName) },
                                modifier = Modifier.clickable {
                                    config = config.copy(
                                        targetPackageName = app.packageName,
                                        targetActivityName = app.activityName,
                                        label = if (config.label == "My App") app.label else config.label
                                    )
                                    showAppPicker = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) { Text("Close") }
            }
        )
    }
}

private suspend fun loadLaunchableApps(context: Context): List<LaunchableAppInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val mainIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(mainIntent, 0)
    }
    resolves.mapNotNull { info ->
        val ai = info.activityInfo ?: return@mapNotNull null
        LaunchableAppInfo(
            label = info.loadLabel(pm).toString(),
            packageName = ai.packageName,
            activityName = ai.name
        )
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
}

private suspend fun pinCustomAppShortcut(
    context: Context,
    mediaStorage: MediaStorageManager,
    config: CustomIconConfig
): Boolean = withContext(Dispatchers.IO) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return@withContext false

    val size = 192
    val outBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outBitmap)
    val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
    val clipPath = Path().apply {
        when (config.shape) {
            IconShapeOption.CIRCLE -> addOval(rect, Path.Direction.CW)
            IconShapeOption.SQUIRCLE -> addRoundRect(rect, 56f, 56f, Path.Direction.CW)
            IconShapeOption.ROUNDED_SQUARE -> {
                val r = (config.cornerRadiusDp / 104f) * size
                addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShapeOption.HEXAGON -> {
                val rad = size / 2f
                for (i in 0 until 6) {
                    val a = (i * 60.0 - 90.0) * (PI / 180.0)
                    val x = rad + (rad * cos(a)).toFloat()
                    val y = rad + (rad * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
    }
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawColor(parseHexColor(config.backgroundHex).toArgb())

    mediaStorage.loadBitmapSync(config.imagePath, 256)?.let { src ->
        val scaledSize = size * config.imageScale
        val left = (size - scaledSize) / 2f
        val top = (size - scaledSize) / 2f
        canvas.drawBitmap(src, null, RectF(left, top, left + scaledSize, top + scaledSize), Paint(Paint.ANTI_ALIAS_FLAG))
        src.recycle()
    }
    canvas.restore()

    if (config.borderWidthDp > 0f) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (config.borderWidthDp / 104f) * size
            color = parseHexColor(config.borderHex).toArgb()
        }
        canvas.drawPath(clipPath, borderPaint)
    }

    val launchIntent = if (!config.targetPackageName.isNullOrBlank()) {
        context.packageManager.getLaunchIntentForPackage(config.targetPackageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                setClassName(config.targetPackageName, config.targetActivityName ?: "")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    } else {
        context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, com.example.MainActivity::class.java).apply { action = Intent.ACTION_MAIN }
    }

    val shortcutId = "idol_icon_${config.label.hashCode()}_${System.currentTimeMillis()}"
    val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
        .setShortLabel(config.label.ifBlank { "My App" })
        .setIcon(IconCompat.createWithBitmap(outBitmap))
        .setIntent(launchIntent)
        .build()

    ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
}
