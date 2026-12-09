package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.MediaStorageManager
import com.example.data.model.BackgroundMode
import com.example.data.model.BackgroundSpec
import com.example.data.model.BorderShadowSpec
import com.example.data.model.TextAlignOption
import com.example.data.model.TextStyleSpec
import com.example.ui.theme.StudioFont
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StudioImageView(
    sourcePath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    blurDp: Dp = 0.dp
) {
    val imgModifier = if (blurDp > 0.dp) modifier.blur(blurDp) else modifier
    if (sourcePath.isNullOrBlank()) return

    if (sourcePath.startsWith(MediaStorageManager.DRAWABLE_PREFIX)) {
        val resId = MediaStorageManager.resolveBundledDrawable(
            sourcePath.removePrefix(MediaStorageManager.DRAWABLE_PREFIX)
        )
        if (resId != null) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = imgModifier
            )
        }
    } else {
        val context = LocalContext.current
        val model = remember(sourcePath) {
            if (sourcePath.startsWith("content://")) Uri.parse(sourcePath) else File(sourcePath)
        }
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = imgModifier
        )
    }
}

@Composable
fun StudioBackgroundBox(
    background: BackgroundSpec,
    borderShadow: BorderShadowSpec,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(borderShadow.cornerRadiusDp.dp)
    val shadowMod = if (borderShadow.shadowDp > 0f) {
        modifier.shadow(borderShadow.shadowDp.dp, shape, clip = false)
    } else {
        modifier
    }
    val borderMod = if (borderShadow.borderWidthDp > 0f) {
        shadowMod.border(
            width = borderShadow.borderWidthDp.dp,
            color = parseHexColor(borderShadow.borderHex, Color.White),
            shape = shape
        )
    } else {
        shadowMod
    }

    Box(
        modifier = borderMod.clip(shape)
    ) {
        // Background Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(background.opacity.coerceIn(0.05f, 1f))
                .let { mod ->
                    if (background.blurRadiusDp > 0f) mod.blur(background.blurRadiusDp.dp) else mod
                }
        ) {
            when (background.mode) {
                BackgroundMode.SOLID -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(parseHexColor(background.solidHex))
                    )
                }
                BackgroundMode.GRADIENT -> {
                    val stops = background.gradientStops.ifEmpty { listOf("#FFE0E6", "#FFE8C8") }
                    val colors = if (stops.size == 1) {
                        listOf(parseHexColor(stops[0]), parseHexColor(stops[0]))
                    } else {
                        stops.map { parseHexColor(it) }
                    }
                    val angleRad = background.gradientAngleDeg * (PI / 180.0)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = colors,
                                    start = Offset(0f, 0f),
                                    end = Offset(
                                        (cos(angleRad) * 900f + 500f).toFloat(),
                                        (sin(angleRad) * 900f + 500f).toFloat()
                                    )
                                )
                            )
                    )
                }
                BackgroundMode.IMAGE -> {
                    if (!background.imagePath.isNullOrBlank()) {
                        StudioImageView(
                            sourcePath = background.imagePath,
                            contentDescription = "Background image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(parseHexColor(background.solidHex))
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(borderShadow.paddingDp.dp)
        ) {
            content()
        }
    }
}

fun TextStyleSpec.toComposeTextStyle(): TextStyle {
    return TextStyle(
        fontFamily = StudioFont.fromKey(fontKey).family,
        color = parseHexColor(colorHex, Color(0xFF1F172C)),
        fontSize = sizeSp.sp,
        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
        letterSpacing = letterSpacingSp.sp,
        textAlign = when (alignment) {
            TextAlignOption.START -> TextAlign.Start
            TextAlignOption.CENTER -> TextAlign.Center
            TextAlignOption.END -> TextAlign.End
        }
    )
}

@Composable
fun BackgroundEditorPanel(
    spec: BackgroundSpec,
    onUpdate: (BackgroundSpec) -> Unit,
    onPickBackgroundImage: (() -> Unit)? = null
) {
    var editingStopIndex by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Background Style", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = spec.mode == BackgroundMode.SOLID,
                onClick = { onUpdate(spec.copy(mode = BackgroundMode.SOLID)) },
                label = { Text("Solid") }
            )
            FilterChip(
                selected = spec.mode == BackgroundMode.GRADIENT,
                onClick = { onUpdate(spec.copy(mode = BackgroundMode.GRADIENT)) },
                label = { Text("Gradient") }
            )
            if (onPickBackgroundImage != null) {
                FilterChip(
                    selected = spec.mode == BackgroundMode.IMAGE,
                    onClick = { onUpdate(spec.copy(mode = BackgroundMode.IMAGE)) },
                    label = { Text("Photo") }
                )
            }
        }

        when (spec.mode) {
            BackgroundMode.SOLID -> {
                ColorSwatchPickerRow(
                    label = "Background Color",
                    selectedHex = spec.solidHex,
                    onColorSelected = { onUpdate(spec.copy(solidHex = it)) }
                )
            }
            BackgroundMode.GRADIENT -> {
                val stops = spec.gradientStops.ifEmpty { listOf("#FFE0E6", "#FFE8C8") }
                val safeIndex = editingStopIndex.coerceIn(0, stops.lastIndex)
                Text("Gradient Color Stops", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    stops.forEachIndexed { idx, hex ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (idx == safeIndex) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { editingStopIndex = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stop ${idx + 1}", style = MaterialTheme.typography.labelMedium)
                            if (stops.size > 2) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove gradient stop",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            val updated = stops.toMutableList().apply { removeAt(idx) }
                                            editingStopIndex = 0
                                            onUpdate(spec.copy(gradientStops = updated))
                                        }
                                )
                            }
                        }
                    }
                    if (stops.size < 5) {
                        OutlinedButton(
                            onClick = {
                                val updated = stops + "#D9F3EE"
                                editingStopIndex = updated.lastIndex
                                onUpdate(spec.copy(gradientStops = updated))
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Stop")
                        }
                    }
                }
                ColorSwatchPickerRow(
                    label = "Edit Stop ${safeIndex + 1}",
                    selectedHex = stops[safeIndex],
                    onColorSelected = { newHex ->
                        val updated = stops.toMutableList().apply { set(safeIndex, newHex) }
                        onUpdate(spec.copy(gradientStops = updated))
                    }
                )
                StudioSliderRow(
                    label = "Gradient Angle",
                    valueText = "${spec.gradientAngleDeg.toInt()}°",
                    value = spec.gradientAngleDeg,
                    range = 0f..360f,
                    onValueChange = { onUpdate(spec.copy(gradientAngleDeg = it)) }
                )
            }
            BackgroundMode.IMAGE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onPickBackgroundImage?.invoke() }) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                    MediaStorageManager.bundledSampleOptions.take(2).forEach { (path, label) ->
                        OutlinedButton(onClick = { onUpdate(spec.copy(imagePath = path)) }) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        StudioSliderRow(
            label = "Transparency / Opacity",
            valueText = "${(spec.opacity * 100).toInt()}%",
            value = spec.opacity,
            range = 0.1f..1f,
            onValueChange = { onUpdate(spec.copy(opacity = it)) }
        )
        StudioSliderRow(
            label = "Background Blur",
            valueText = "${spec.blurRadiusDp.toInt()} dp",
            value = spec.blurRadiusDp,
            range = 0f..24f,
            onValueChange = { onUpdate(spec.copy(blurRadiusDp = it)) }
        )
    }
}

@Composable
fun BorderShadowEditorPanel(
    spec: BorderShadowSpec,
    onUpdate: (BorderShadowSpec) -> Unit,
    showSpacing: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Frame, Borders & Shadows", style = MaterialTheme.typography.titleMedium)
        StudioSliderRow(
            label = "Corner Radius",
            valueText = "${spec.cornerRadiusDp.toInt()} dp",
            value = spec.cornerRadiusDp,
            range = 0f..48f,
            onValueChange = { onUpdate(spec.copy(cornerRadiusDp = it)) }
        )
        StudioSliderRow(
            label = "Border Width",
            valueText = "${spec.borderWidthDp.toInt()} dp",
            value = spec.borderWidthDp,
            range = 0f..10f,
            onValueChange = { onUpdate(spec.copy(borderWidthDp = it)) }
        )
        if (spec.borderWidthDp > 0f) {
            ColorSwatchPickerRow(
                label = "Border Color",
                selectedHex = spec.borderHex,
                onColorSelected = { onUpdate(spec.copy(borderHex = it)) }
            )
        }
        StudioSliderRow(
            label = "Shadow Elevation",
            valueText = "${spec.shadowDp.toInt()} dp",
            value = spec.shadowDp,
            range = 0f..24f,
            onValueChange = { onUpdate(spec.copy(shadowDp = it)) }
        )
        StudioSliderRow(
            label = "Inner Margin / Padding",
            valueText = "${spec.paddingDp.toInt()} dp",
            value = spec.paddingDp,
            range = 0f..32f,
            onValueChange = { onUpdate(spec.copy(paddingDp = it)) }
        )
        if (showSpacing) {
            StudioSliderRow(
                label = "Item Spacing",
                valueText = "${spec.spacingDp.toInt()} dp",
                value = spec.spacingDp,
                range = 0f..24f,
                onValueChange = { onUpdate(spec.copy(spacingDp = it)) }
            )
        }
    }
}

@Composable
fun TextStyleEditorPanel(
    spec: TextStyleSpec,
    onUpdate: (TextStyleSpec) -> Unit,
    showAlignment: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Typography & Color", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            StudioFont.entries.forEach { font ->
                FilterChip(
                    selected = spec.fontKey == font.key,
                    onClick = { onUpdate(spec.copy(fontKey = font.key)) },
                    label = {
                        Text(
                            text = font.displayName,
                            fontFamily = font.family
                        )
                    }
                )
            }
        }
        ColorSwatchPickerRow(
            label = "Text Color",
            selectedHex = spec.colorHex,
            onColorSelected = { onUpdate(spec.copy(colorHex = it)) }
        )
        StudioSliderRow(
            label = "Text Size",
            valueText = "${spec.sizeSp.toInt()} sp",
            value = spec.sizeSp,
            range = 10f..56f,
            onValueChange = { onUpdate(spec.copy(sizeSp = it)) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = spec.isBold,
                onClick = { onUpdate(spec.copy(isBold = !spec.isBold)) },
                label = { Text("Bold", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = spec.isItalic,
                onClick = { onUpdate(spec.copy(isItalic = !spec.isItalic)) },
                label = { Text("Italic", fontStyle = FontStyle.Italic) }
            )
            if (showAlignment) {
                TextAlignOption.entries.forEach { align ->
                    FilterChip(
                        selected = spec.alignment == align,
                        onClick = { onUpdate(spec.copy(alignment = align)) },
                        label = { Text(align.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioEditorTopBar(
    title: String,
    onTitleChange: (String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    var editingTitle by remember { mutableStateOf(false) }
    var draftTitle by remember(title) { mutableStateOf(title) }

    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        CenterAlignedTopAppBar(
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = {
                if (editingTitle) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = {
                                onTitleChange(draftTitle.ifBlank { title })
                                editingTitle = false
                            }) {
                                Icon(Icons.Default.Check, contentDescription = "Done")
                            }
                        }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            draftTitle = title
                            editingTitle = true
                        }
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "Tap to rename",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            actions = {
                if (extraActionLabel != null && onExtraAction != null) {
                    TextButton(
                        onClick = onExtraAction,
                        modifier = Modifier.testTag("editor_extra_action")
                    ) {
                        Text(extraActionLabel)
                    }
                }
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save design",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )
    }
}
