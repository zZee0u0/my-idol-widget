package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.data.model.FreeformDesignConfig
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.ShapeKind
import com.example.data.model.StickerItemConfig
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.BorderShadowEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.FreeformStageCanvas
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStyleEditorPanel
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun FreeformEditorScreen(
    projectId: String?,
    repository: StudioRepository,
    defaultShowGuides: Boolean,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Freeform Canvas") }
    var config by remember { mutableStateOf(FreeformDesignConfig()) }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var showGuides by remember { mutableStateOf(defaultShowGuides) }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    val undoStack = remember { mutableStateListOf<FreeformDesignConfig>() }
    val redoStack = remember { mutableStateListOf<FreeformDesignConfig>() }

    val savedStickers by repository.observeByType(StudioType.STICKER).collectAsState(initial = emptyList())

    fun commitChange(next: FreeformDesignConfig, pushUndo: Boolean = true) {
        if (pushUndo && next != config) {
            undoStack.add(config)
            if (undoStack.size > 30) undoStack.removeAt(0)
            redoStack.clear()
        }
        config = next
    }

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<FreeformDesignConfig>()?.let {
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
                val path = repository.mediaStorage.importImageFromUri(uri, preserveTransparency = true) ?: return@launch
                val nextZ = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                val newEl = FreeformElement(
                    kind = FreeformElementKind.PHOTO,
                    imagePath = path,
                    widthFraction = 0.42f,
                    heightFraction = 0.42f,
                    zIndex = nextZ
                )
                commitChange(config.copy(elements = config.elements + newEl))
                selectedElementId = newEl.id
            }
        }
    }

    val bgImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri) ?: return@launch
                commitChange(config.copy(background = config.background.copy(imagePath = path)))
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
                        val firstImage = config.elements.firstOrNull { !it.imagePath.isNullOrBlank() }?.imagePath
                            ?: config.background.imagePath
                        val thumb = firstImage?.let { repository.mediaStorage.createThumbnailFromPath(it) }
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.FREEFORM,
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
            // Canvas Controls Bar (Undo, Redo, Zoom, Guides)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    IconButton(
                        enabled = undoStack.isNotEmpty(),
                        onClick = {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            redoStack.add(config)
                            config = prev
                        },
                        modifier = Modifier.testTag("freeform_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        enabled = redoStack.isNotEmpty(),
                        onClick = {
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            undoStack.add(config)
                            config = next
                        },
                        modifier = Modifier.testTag("freeform_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { canvasZoom = (canvasZoom - 0.15f).coerceAtLeast(0.6f) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                    }
                    Text("${(canvasZoom * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = { canvasZoom = (canvasZoom + 0.15f).coerceAtMost(1.8f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                    }
                }
            }

            // Interactive Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val ratio = (config.canvasWidthRatio / config.canvasHeightRatio).coerceIn(0.45f, 2.2f)
                FreeformStageCanvas(
                    aspectRatio = ratio,
                    background = config.background,
                    borderShadow = config.borderShadow,
                    elements = config.elements,
                    selectedElementId = selectedElementId,
                    canvasZoom = canvasZoom,
                    showAlignmentGuides = showGuides,
                    onSelectElement = { selectedElementId = it },
                    onMoveElement = { id, nx, ny ->
                        val updated = config.elements.map { el ->
                            if (el.id == id) el.copy(xFraction = nx, yFraction = ny) else el
                        }
                        config = config.copy(elements = updated)
                    },
                    modifier = Modifier.height(225.dp)
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Add", "Layer", "Canvas", "Style").forEachIndexed { idx, label ->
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
                        Text("Add Elements", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Button(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("freeform_add_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photo")
                            }
                            Button(
                                onClick = {
                                    val nextZ = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                    val el = FreeformElement(
                                        kind = FreeformElementKind.TEXT,
                                        text = "New Text",
                                        widthFraction = 0.55f,
                                        heightFraction = 0.18f,
                                        zIndex = nextZ
                                    )
                                    commitChange(config.copy(elements = config.elements + el))
                                    selectedElementId = el.id
                                    activeTab = 1
                                },
                                modifier = Modifier.testTag("freeform_add_text_button")
                            ) {
                                Icon(Icons.Default.TextFields, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Text")
                            }
                            Button(
                                onClick = {
                                    val nextZ = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                    val el = FreeformElement(
                                        kind = FreeformElementKind.SHAPE,
                                        shapeKind = ShapeKind.STAR,
                                        widthFraction = 0.28f,
                                        heightFraction = 0.28f,
                                        zIndex = nextZ
                                    )
                                    commitChange(config.copy(elements = config.elements + el))
                                    selectedElementId = el.id
                                    activeTab = 1
                                },
                                modifier = Modifier.testTag("freeform_add_shape_button")
                            ) {
                                Icon(Icons.Default.Category, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shape")
                            }
                        }

                        Text("Quick Sample Photos", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediaStorageManager.bundledSampleOptions.forEach { (path, label) ->
                                OutlinedButton(onClick = {
                                    val nextZ = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                    val el = FreeformElement(
                                        kind = FreeformElementKind.PHOTO,
                                        imagePath = path,
                                        widthFraction = 0.42f,
                                        heightFraction = 0.42f,
                                        zIndex = nextZ
                                    )
                                    commitChange(config.copy(elements = config.elements + el))
                                    selectedElementId = el.id
                                }) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }

                        if (savedStickers.isNotEmpty()) {
                            Text("Your Sticker Collection", style = MaterialTheme.typography.labelLarge)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                savedStickers.forEach { stickerProject ->
                                    val stickerCfg = stickerProject.payloadJson.fromStudioJsonOrNull<StickerItemConfig>()
                                    OutlinedButton(onClick = {
                                        val nextZ = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                        val el = FreeformElement(
                                            kind = FreeformElementKind.STICKER,
                                            imagePath = stickerCfg?.imagePath,
                                            widthFraction = 0.28f,
                                            heightFraction = 0.28f,
                                            zIndex = nextZ
                                        )
                                        commitChange(config.copy(elements = config.elements + el))
                                        selectedElementId = el.id
                                    }) {
                                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stickerProject.title)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val selected = config.elements.firstOrNull { it.id == selectedElementId }
                        if (selected == null) {
                            Text(
                                "Tap an element on the canvas above to edit its position, scale, rotation, layer order, or duplicate/delete it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = {
                                    val updated = config.elements.map {
                                        if (it.id == selected.id) it.copy(zIndex = it.zIndex + 1) else it
                                    }
                                    commitChange(config.copy(elements = updated))
                                }) {
                                    Icon(Icons.Default.KeyboardArrowUp, null)
                                    Text("Forward")
                                }
                                OutlinedButton(onClick = {
                                    val updated = config.elements.map {
                                        if (it.id == selected.id) it.copy(zIndex = (it.zIndex - 1).coerceAtLeast(0)) else it
                                    }
                                    commitChange(config.copy(elements = updated))
                                }) {
                                    Icon(Icons.Default.KeyboardArrowDown, null)
                                    Text("Back")
                                }
                                OutlinedButton(onClick = {
                                    val copy = selected.copy(
                                        id = UUID.randomUUID().toString(),
                                        xFraction = (selected.xFraction + 0.06f).coerceAtMost(0.92f),
                                        yFraction = (selected.yFraction + 0.06f).coerceAtMost(0.92f),
                                        zIndex = (config.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                    )
                                    commitChange(config.copy(elements = config.elements + copy))
                                    selectedElementId = copy.id
                                }) {
                                    Icon(Icons.Default.ContentCopy, null)
                                }
                                OutlinedButton(onClick = {
                                    commitChange(config.copy(elements = config.elements.filterNot { it.id == selected.id }))
                                    selectedElementId = null
                                }) {
                                    Icon(Icons.Default.Delete, null)
                                }
                            }

                            if (selected.kind == FreeformElementKind.TEXT) {
                                OutlinedTextField(
                                    value = selected.text,
                                    onValueChange = { newText ->
                                        config = config.copy(elements = config.elements.map {
                                            if (it.id == selected.id) it.copy(text = newText) else it
                                        })
                                    },
                                    label = { Text("Text Content") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextStyleEditorPanel(
                                    spec = selected.textStyle,
                                    onUpdate = { newStyle ->
                                        config = config.copy(elements = config.elements.map {
                                            if (it.id == selected.id) it.copy(textStyle = newStyle) else it
                                        })
                                    }
                                )
                            }

                            if (selected.kind == FreeformElementKind.SHAPE) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    ShapeKind.entries.forEach { shapeKind ->
                                        FilterChip(
                                            selected = selected.shapeKind == shapeKind,
                                            onClick = {
                                                commitChange(config.copy(elements = config.elements.map {
                                                    if (it.id == selected.id) it.copy(shapeKind = shapeKind) else it
                                                }))
                                            },
                                            label = { Text(shapeKind.label) }
                                        )
                                    }
                                }
                                ColorSwatchPickerRow(
                                    label = "Shape Fill Color",
                                    selectedHex = selected.fillHex,
                                    onColorSelected = { hex ->
                                        commitChange(config.copy(elements = config.elements.map {
                                            if (it.id == selected.id) it.copy(fillHex = hex) else it
                                        }))
                                    }
                                )
                            }

                            StudioSliderRow(
                                label = "Scale",
                                valueText = "${String.format("%.2f", selected.scale)}x",
                                value = selected.scale,
                                range = 0.3f..2.5f,
                                onValueChange = { s ->
                                    config = config.copy(elements = config.elements.map {
                                        if (it.id == selected.id) it.copy(scale = s) else it
                                    })
                                }
                            )
                            StudioSliderRow(
                                label = "Rotation",
                                valueText = "${selected.rotationDeg.toInt()}°",
                                value = selected.rotationDeg,
                                range = -180f..180f,
                                onValueChange = { r ->
                                    config = config.copy(elements = config.elements.map {
                                        if (it.id == selected.id) it.copy(rotationDeg = r) else it
                                    })
                                }
                            )
                            StudioSliderRow(
                                label = "Opacity",
                                valueText = "${(selected.alpha * 100).toInt()}%",
                                value = selected.alpha,
                                range = 0.1f..1f,
                                onValueChange = { a ->
                                    config = config.copy(elements = config.elements.map {
                                        if (it.id == selected.id) it.copy(alpha = a) else it
                                    })
                                }
                            )
                            if (selected.kind == FreeformElementKind.PHOTO || selected.shapeKind == ShapeKind.ROUNDED_RECT) {
                                StudioSliderRow(
                                    label = "Corner Radius",
                                    valueText = "${selected.cornerRadiusDp.toInt()} dp",
                                    value = selected.cornerRadiusDp,
                                    range = 0f..48f,
                                    onValueChange = { cr ->
                                        config = config.copy(elements = config.elements.map {
                                            if (it.id == selected.id) it.copy(cornerRadiusDp = cr) else it
                                        })
                                    }
                                )
                            }
                        }
                    }

                    2 -> {
                        Text("Custom Canvas Dimensions", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                Triple("1:1 Square", 1f, 1f),
                                Triple("2:1 Wide", 2f, 1f),
                                Triple("3:4 Portrait", 3f, 4f),
                                Triple("9:16 Story", 9f, 16f),
                                Triple("16:9 Banner", 16f, 9f)
                            ).forEach { (label, w, h) ->
                                FilterChip(
                                    selected = config.canvasWidthRatio == w && config.canvasHeightRatio == h,
                                    onClick = { commitChange(config.copy(canvasWidthRatio = w, canvasHeightRatio = h)) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        StudioSliderRow(
                            label = "Custom Width Ratio",
                            valueText = String.format("%.1f", config.canvasWidthRatio),
                            value = config.canvasWidthRatio,
                            range = 1f..16f,
                            onValueChange = { config = config.copy(canvasWidthRatio = it) }
                        )
                        StudioSliderRow(
                            label = "Custom Height Ratio",
                            valueText = String.format("%.1f", config.canvasHeightRatio),
                            value = config.canvasHeightRatio,
                            range = 1f..16f,
                            onValueChange = { config = config.copy(canvasHeightRatio = it) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Snap Alignment Guides", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = showGuides, onCheckedChange = { showGuides = it })
                        }
                    }

                    3 -> {
                        BackgroundEditorPanel(
                            spec = config.background,
                            onUpdate = { commitChange(config.copy(background = it)) },
                            onPickBackgroundImage = {
                                bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        BorderShadowEditorPanel(
                            spec = config.borderShadow,
                            onUpdate = { commitChange(config.copy(borderShadow = it)) },
                            showSpacing = false
                        )
                    }
                }
            }
        }
    }
}
