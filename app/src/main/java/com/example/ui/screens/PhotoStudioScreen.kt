package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.data.model.PhotoArrangement
import com.example.data.model.PhotoFrameStyle
import com.example.data.model.PhotoLayoutConfig
import com.example.data.model.PhotoSlot
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.BorderShadowEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStyleEditorPanel
import com.example.ui.components.parseHexColor
import com.example.ui.components.toComposeTextStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PhotoStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Photo Collage") }
    var config by remember { mutableStateOf(defaultPhotoLayoutConfig()) }
    var selectedSlotIndex by remember { mutableIntStateOf(0) }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<PhotoLayoutConfig>()?.let {
                    config = it
                }
            }
        }
    }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.mapNotNull { repository.mediaStorage.importImageFromUri(it) }
                if (imported.isNotEmpty()) {
                    val slots = config.slots.toMutableList()
                    imported.forEachIndexed { idx, path ->
                        val targetIdx = (selectedSlotIndex + idx) % slots.size
                        slots[targetIdx] = slots[targetIdx].copy(imagePath = path)
                    }
                    config = config.copy(slots = slots)
                }
            }
        }
    }

    val singleSlotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri) ?: return@launch
                val slots = config.slots.toMutableList()
                if (selectedSlotIndex in slots.indices) {
                    slots[selectedSlotIndex] = slots[selectedSlotIndex].copy(imagePath = path)
                    config = config.copy(slots = slots)
                }
            }
        }
    }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri)
                if (path != null) {
                    config = config.copy(background = config.background.copy(imagePath = path))
                }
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
                        val firstImg = config.slots.firstOrNull { !it.imagePath.isNullOrBlank() }?.imagePath
                        val thumb = firstImg?.let { repository.mediaStorage.createThumbnailFromPath(it) }
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.PHOTO_LAYOUT,
                            title = title,
                            payloadJson = config.toStudioJson(),
                            thumbnailPath = thumb
                        )
                        currentProjectId = saved.id
                        onSaved("Saved \"$title\"")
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
            // Live Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                PhotoLayoutPreviewCanvas(
                    config = config,
                    selectedSlotIndex = selectedSlotIndex,
                    onSelectSlot = { selectedSlotIndex = it },
                    onDragFreeformSlot = { index, nx, ny ->
                        val updated = config.slots.toMutableList()
                        if (index in updated.indices) {
                            updated[index] = updated[index].copy(xFraction = nx, yFraction = ny)
                            config = config.copy(slots = updated)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Layout", "Slot Edit", "Frame", "Style").forEachIndexed { idx, label ->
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        Text("Photo Arrangement", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            PhotoArrangement.entries.forEach { arr ->
                                FilterChip(
                                    selected = config.arrangement == arr,
                                    onClick = {
                                        config = config.copy(
                                            arrangement = arr,
                                            slots = resizeSlotsForArrangement(config.slots, arr)
                                        )
                                        selectedSlotIndex = 0
                                    },
                                    label = { Text(arr.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Freeform Photo Positioning", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Drag and freely overlap any photo slot",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.isFreeformSlots,
                                onCheckedChange = { config = config.copy(isFreeformSlots = it) }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    multiPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("photo_import_multi_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Photos")
                            }
                            OutlinedButton(
                                onClick = {
                                    val updated = config.slots.mapIndexed { idx, slot ->
                                        val sample = MediaStorageManager.bundledSampleOptions[idx % MediaStorageManager.bundledSampleOptions.size].first
                                        slot.copy(imagePath = sample)
                                    }
                                    config = config.copy(slots = updated)
                                }
                            ) {
                                Text("Fill Samples")
                            }
                        }
                    }

                    1 -> {
                        val safeIdx = selectedSlotIndex.coerceIn(0, (config.slots.size - 1).coerceAtLeast(0))
                        val slot = config.slots.getOrNull(safeIdx)
                        if (slot != null) {
                            Text("Editing Slot #${safeIdx + 1}", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        singleSlotLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Replace Photo")
                                }
                                OutlinedButton(
                                    enabled = safeIdx > 0,
                                    onClick = {
                                        val list = config.slots.toMutableList()
                                        val tmp = list[safeIdx - 1]
                                        list[safeIdx - 1] = list[safeIdx]
                                        list[safeIdx] = tmp
                                        config = config.copy(slots = list)
                                        selectedSlotIndex = safeIdx - 1
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move slot earlier")
                                }
                                OutlinedButton(
                                    enabled = safeIdx < config.slots.lastIndex,
                                    onClick = {
                                        val list = config.slots.toMutableList()
                                        val tmp = list[safeIdx + 1]
                                        list[safeIdx + 1] = list[safeIdx]
                                        list[safeIdx] = tmp
                                        config = config.copy(slots = list)
                                        selectedSlotIndex = safeIdx + 1
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move slot later")
                                }
                            }

                            StudioSliderRow(
                                label = "Zoom / Crop Scale",
                                valueText = "${String.format("%.2f", slot.scale)}x",
                                value = slot.scale,
                                range = 0.6f..3.0f,
                                onValueChange = { updateSlot(config, safeIdx, slot.copy(scale = it)) { config = it } }
                            )
                            StudioSliderRow(
                                label = "Pan Horizontal",
                                valueText = "${(slot.offsetXFraction * 100).toInt()}%",
                                value = slot.offsetXFraction,
                                range = -0.6f..0.6f,
                                onValueChange = { updateSlot(config, safeIdx, slot.copy(offsetXFraction = it)) { config = it } }
                            )
                            StudioSliderRow(
                                label = "Pan Vertical",
                                valueText = "${(slot.offsetYFraction * 100).toInt()}%",
                                value = slot.offsetYFraction,
                                range = -0.6f..0.6f,
                                onValueChange = { updateSlot(config, safeIdx, slot.copy(offsetYFraction = it)) { config = it } }
                            )
                            StudioSliderRow(
                                label = "Rotate Photo",
                                valueText = "${slot.rotationDeg.toInt()}°",
                                value = slot.rotationDeg,
                                range = -180f..180f,
                                onValueChange = { updateSlot(config, safeIdx, slot.copy(rotationDeg = it)) { config = it } }
                            )
                            StudioSliderRow(
                                label = "Slot Corner Radius",
                                valueText = "${slot.cornerRadiusDp.toInt()} dp",
                                value = slot.cornerRadiusDp,
                                range = 0f..36f,
                                onValueChange = { updateSlot(config, safeIdx, slot.copy(cornerRadiusDp = it)) { config = it } }
                            )
                            if (config.isFreeformSlots) {
                                StudioSliderRow(
                                    label = "Freeform Width",
                                    valueText = "${(slot.widthFraction * 100).toInt()}%",
                                    value = slot.widthFraction,
                                    range = 0.2f..0.95f,
                                    onValueChange = { updateSlot(config, safeIdx, slot.copy(widthFraction = it)) { config = it } }
                                )
                                StudioSliderRow(
                                    label = "Freeform Height",
                                    valueText = "${(slot.heightFraction * 100).toInt()}%",
                                    value = slot.heightFraction,
                                    range = 0.2f..0.95f,
                                    onValueChange = { updateSlot(config, safeIdx, slot.copy(heightFraction = it)) { config = it } }
                                )
                            }
                        }
                    }

                    2 -> {
                        Text("Frame & Overlay", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            PhotoFrameStyle.entries.forEach { frame ->
                                FilterChip(
                                    selected = config.frameStyle == frame,
                                    onClick = { config = config.copy(frameStyle = frame) },
                                    label = { Text(frame.label) }
                                )
                            }
                        }
                        ColorSwatchPickerRow(
                            label = "Color Overlay Tint",
                            selectedHex = config.overlayHex,
                            onColorSelected = { config = config.copy(overlayHex = it) }
                        )
                        StudioSliderRow(
                            label = "Overlay Opacity",
                            valueText = "${(config.overlayAlpha * 100).toInt()}%",
                            value = config.overlayAlpha,
                            range = 0f..0.75f,
                            onValueChange = { config = config.copy(overlayAlpha = it) }
                        )
                        OutlinedTextField(
                            value = config.captionText,
                            onValueChange = { config = config.copy(captionText = it) },
                            label = { Text("Optional Frame Caption") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (config.captionText.isNotBlank()) {
                            TextStyleEditorPanel(
                                spec = config.captionStyle,
                                onUpdate = { config = config.copy(captionStyle = it) }
                            )
                        }
                    }

                    3 -> {
                        BackgroundEditorPanel(
                            spec = config.background,
                            onUpdate = { config = config.copy(background = it) },
                            onPickBackgroundImage = {
                                bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        BorderShadowEditorPanel(
                            spec = config.borderShadow,
                            onUpdate = { config = config.copy(borderShadow = it) }
                        )
                    }
                }
            }
        }
    }
}

private inline fun updateSlot(
    config: PhotoLayoutConfig,
    index: Int,
    newSlot: PhotoSlot,
    onResult: (PhotoLayoutConfig) -> Unit
) {
    val list = config.slots.toMutableList()
    list[index] = newSlot
    onResult(config.copy(slots = list))
}

private fun defaultPhotoLayoutConfig(): PhotoLayoutConfig {
    return PhotoLayoutConfig(
        arrangement = PhotoArrangement.GRID_FOUR,
        slots = resizeSlotsForArrangement(emptyList(), PhotoArrangement.GRID_FOUR)
    )
}

private fun resizeSlotsForArrangement(
    existing: List<PhotoSlot>,
    arrangement: PhotoArrangement
): List<PhotoSlot> {
    val count = arrangement.slotCount
    val samples = MediaStorageManager.bundledSampleOptions
    return List(count) { idx ->
        val prev = existing.getOrNull(idx)
        val col = idx % 2
        val row = idx / 2
        PhotoSlot(
            id = prev?.id ?: "slot_$idx",
            imagePath = prev?.imagePath ?: samples[idx % samples.size].first,
            offsetXFraction = prev?.offsetXFraction ?: 0f,
            offsetYFraction = prev?.offsetYFraction ?: 0f,
            scale = prev?.scale ?: 1f,
            rotationDeg = prev?.rotationDeg ?: 0f,
            cornerRadiusDp = prev?.cornerRadiusDp ?: 14f,
            xFraction = prev?.xFraction ?: (0.28f + col * 0.44f).coerceIn(0.15f, 0.85f),
            yFraction = prev?.yFraction ?: (0.28f + row * 0.3f).coerceIn(0.15f, 0.85f),
            widthFraction = prev?.widthFraction ?: 0.44f,
            heightFraction = prev?.heightFraction ?: 0.44f
        )
    }
}

@Composable
fun PhotoLayoutPreviewCanvas(
    config: PhotoLayoutConfig,
    selectedSlotIndex: Int,
    onSelectSlot: (Int) -> Unit,
    onDragFreeformSlot: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val frameExtraPad = when (config.frameStyle) {
        PhotoFrameStyle.POLAROID -> 10.dp
        PhotoFrameStyle.FILM -> 8.dp
        PhotoFrameStyle.SOFT_MATTE -> 14.dp
        PhotoFrameStyle.NONE -> 0.dp
    }
    val density = LocalDensity.current

    StudioBackgroundBox(
        background = config.background,
        borderShadow = config.borderShadow,
        modifier = modifier.aspectRatio(1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(frameExtraPad)
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (config.isFreeformSlots) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                        config.slots.forEachIndexed { idx, slot ->
                            val w = maxWidth * slot.widthFraction
                            val h = maxHeight * slot.heightFraction
                            val cx = widthPx * slot.xFraction
                            val cy = heightPx * slot.yFraction
                            val wp = widthPx * slot.widthFraction
                            val hp = heightPx * slot.heightFraction
                            PhotoSlotTile(
                                slot = slot,
                                isSelected = idx == selectedSlotIndex,
                                frameStyle = config.frameStyle,
                                onClick = { onSelectSlot(idx) },
                                modifier = Modifier
                                    .offset {
                                        IntOffset((cx - wp / 2f).roundToInt(), (cy - hp / 2f).roundToInt())
                                    }
                                    .size(w, h)
                                    .pointerInput(idx, widthPx, heightPx) {
                                        detectDragGestures(
                                            onDragStart = { onSelectSlot(idx) },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                onDragFreeformSlot(
                                                    idx,
                                                    (slot.xFraction + drag.x / widthPx).coerceIn(0f, 1f),
                                                    (slot.yFraction + drag.y / heightPx).coerceIn(0f, 1f)
                                                )
                                            }
                                        )
                                    }
                            )
                        }
                    }
                } else {
                    val spacing = config.borderShadow.spacingDp.dp
                    val cols = when (config.arrangement) {
                        PhotoArrangement.SINGLE -> 1
                        PhotoArrangement.SPLIT_TWO, PhotoArrangement.GRID_FOUR, PhotoArrangement.GRID_SIX -> 2
                        PhotoArrangement.GRID_NINE -> 3
                        PhotoArrangement.COLLAGE_CUSTOM -> 2
                    }
                    if (config.arrangement == PhotoArrangement.COLLAGE_CUSTOM && config.slots.size >= 5) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            Column(
                                modifier = Modifier.weight(1.2f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(spacing)
                            ) {
                                PhotoSlotTile(config.slots[0], selectedSlotIndex == 0, config.frameStyle, { onSelectSlot(0) }, Modifier.weight(1.4f).fillMaxWidth())
                                PhotoSlotTile(config.slots[1], selectedSlotIndex == 1, config.frameStyle, { onSelectSlot(1) }, Modifier.weight(1f).fillMaxWidth())
                            }
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(spacing)
                            ) {
                                PhotoSlotTile(config.slots[2], selectedSlotIndex == 2, config.frameStyle, { onSelectSlot(2) }, Modifier.weight(1f).fillMaxWidth())
                                PhotoSlotTile(config.slots[3], selectedSlotIndex == 3, config.frameStyle, { onSelectSlot(3) }, Modifier.weight(1f).fillMaxWidth())
                                PhotoSlotTile(config.slots[4], selectedSlotIndex == 4, config.frameStyle, { onSelectSlot(4) }, Modifier.weight(1f).fillMaxWidth())
                            }
                        }
                    } else {
                        val rows = config.slots.chunked(cols)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            rows.forEachIndexed { rIdx, rowSlots ->
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing)
                                ) {
                                    rowSlots.forEachIndexed { cIdx, slot ->
                                        val globalIdx = rIdx * cols + cIdx
                                        PhotoSlotTile(
                                            slot = slot,
                                            isSelected = globalIdx == selectedSlotIndex,
                                            frameStyle = config.frameStyle,
                                            onClick = { onSelectSlot(globalIdx) },
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Overlay tint
                if (config.overlayAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(config.borderShadow.cornerRadiusDp.dp))
                            .background(parseHexColor(config.overlayHex).copy(alpha = config.overlayAlpha))
                    )
                }
            }

            if (config.captionText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = config.captionText,
                    style = config.captionStyle.toComposeTextStyle(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PhotoSlotTile(
    slot: PhotoSlot,
    isSelected: Boolean,
    frameStyle: PhotoFrameStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(slot.cornerRadiusDp.dp)
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        frameStyle == PhotoFrameStyle.FILM -> Color(0xFF1A161F)
        frameStyle == PhotoFrameStyle.POLAROID -> Color.White
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.5.dp else if (frameStyle == PhotoFrameStyle.FILM || frameStyle == PhotoFrameStyle.POLAROID) 3.dp else 0.dp

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!slot.imagePath.isNullOrBlank()) {
            StudioImageView(
                sourcePath = slot.imagePath,
                contentDescription = "Photo slot",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = slot.scale
                        scaleY = slot.scale
                        rotationZ = slot.rotationDeg
                        translationX = slot.offsetXFraction * size.width
                        translationY = slot.offsetYFraction * size.height
                    }
            )
        } else {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add photo")
        }
    }
}
