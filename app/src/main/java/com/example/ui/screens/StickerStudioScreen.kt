package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.data.model.BackgroundMode
import com.example.data.model.BackgroundSpec
import com.example.data.model.BorderShadowSpec
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.StickerItemConfig
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.FreeformStageCanvas
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.StudioSliderRow
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun StickerStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Idol Sticker") }
    var stickerConfig by remember {
        mutableStateOf(StickerItemConfig(imagePath = MediaStorageManager.SAMPLE_SUNSET))
    }
    var boardElements by remember {
        mutableStateOf(
            listOf(
                FreeformElement(
                    kind = FreeformElementKind.STICKER,
                    imagePath = MediaStorageManager.SAMPLE_SUNSET,
                    widthFraction = 0.38f,
                    heightFraction = 0.38f
                )
            )
        )
    }
    var selectedId by remember { mutableStateOf<String?>(boardElements.firstOrNull()?.id) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    val savedStickers by repository.observeByType(StudioType.STICKER).collectAsState(initial = emptyList())

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<StickerItemConfig>()?.let { cfg ->
                    stickerConfig = cfg
                    boardElements = listOf(
                        FreeformElement(
                            kind = FreeformElementKind.STICKER,
                            imagePath = cfg.imagePath,
                            scale = cfg.defaultScale,
                            widthFraction = 0.4f,
                            heightFraction = 0.4f
                        )
                    )
                    selectedId = boardElements.firstOrNull()?.id
                }
            }
        }
    }

    val stickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri, preserveTransparency = true) ?: return@launch
                stickerConfig = stickerConfig.copy(imagePath = path, isTransparentPng = true)
                val nextZ = (boardElements.maxOfOrNull { it.zIndex } ?: 0) + 1
                val newEl = FreeformElement(
                    kind = FreeformElementKind.STICKER,
                    imagePath = path,
                    widthFraction = 0.38f,
                    heightFraction = 0.38f,
                    zIndex = nextZ
                )
                boardElements = boardElements + newEl
                selectedId = newEl.id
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
                        val activePath = boardElements.firstOrNull { it.id == selectedId }?.imagePath
                            ?: stickerConfig.imagePath
                        val toSave = stickerConfig.copy(imagePath = activePath)
                        val thumb = activePath?.let { repository.mediaStorage.createThumbnailFromPath(it) }
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.STICKER,
                            title = title,
                            payloadJson = toSave.toStudioJson(),
                            thumbnailPath = thumb
                        )
                        currentProjectId = saved.id
                        onMessage("Saved sticker \"$title\" to collection \"${toSave.collectionName}\"")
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
            // Interactive Sticker Sandbox Board (move, layer, resize, rotate, duplicate)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                FreeformStageCanvas(
                    aspectRatio = 1.4f,
                    background = BackgroundSpec(mode = BackgroundMode.SOLID, solidHex = "#FFFFFF"),
                    borderShadow = BorderShadowSpec(cornerRadiusDp = 22f, paddingDp = 8f),
                    elements = boardElements,
                    selectedElementId = selectedId,
                    onSelectElement = { selectedId = it },
                    onMoveElement = { id, nx, ny ->
                        boardElements = boardElements.map {
                            if (it.id == id) it.copy(xFraction = nx, yFraction = ny) else it
                        }
                    },
                    modifier = Modifier.height(205.dp)
                )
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
                            stickerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("sticker_import_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import PNG / JPG Sticker")
                    }
                }

                OutlinedTextField(
                    value = stickerConfig.collectionName,
                    onValueChange = { stickerConfig = stickerConfig.copy(collectionName = it) },
                    label = { Text("Sticker Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val selected = boardElements.firstOrNull { it.id == selectedId }
                if (selected != null) {
                    Text("Selected Sticker Controls", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            boardElements = boardElements.map {
                                if (it.id == selected.id) it.copy(zIndex = it.zIndex + 1) else it
                            }
                        }) {
                            Icon(Icons.Default.KeyboardArrowUp, null)
                            Text("Front")
                        }
                        OutlinedButton(onClick = {
                            boardElements = boardElements.map {
                                if (it.id == selected.id) it.copy(zIndex = (it.zIndex - 1).coerceAtLeast(0)) else it
                            }
                        }) {
                            Icon(Icons.Default.KeyboardArrowDown, null)
                            Text("Back")
                        }
                        OutlinedButton(onClick = {
                            val copy = selected.copy(
                                id = UUID.randomUUID().toString(),
                                xFraction = (selected.xFraction + 0.08f).coerceAtMost(0.9f),
                                yFraction = (selected.yFraction + 0.08f).coerceAtMost(0.9f),
                                zIndex = (boardElements.maxOfOrNull { it.zIndex } ?: 0) + 1
                            )
                            boardElements = boardElements + copy
                            selectedId = copy.id
                        }) {
                            Icon(Icons.Default.ContentCopy, null)
                        }
                        OutlinedButton(onClick = {
                            boardElements = boardElements.filterNot { it.id == selected.id }
                            selectedId = boardElements.firstOrNull()?.id
                        }) {
                            Icon(Icons.Default.Delete, null)
                        }
                    }
                    StudioSliderRow(
                        label = "Sticker Size",
                        valueText = "${String.format("%.2f", selected.scale)}x",
                        value = selected.scale,
                        range = 0.4f..2.2f,
                        onValueChange = { s ->
                            stickerConfig = stickerConfig.copy(defaultScale = s)
                            boardElements = boardElements.map {
                                if (it.id == selected.id) it.copy(scale = s) else it
                            }
                        }
                    )
                    StudioSliderRow(
                        label = "Sticker Rotation",
                        valueText = "${selected.rotationDeg.toInt()}°",
                        value = selected.rotationDeg,
                        range = -180f..180f,
                        onValueChange = { r ->
                            boardElements = boardElements.map {
                                if (it.id == selected.id) it.copy(rotationDeg = r) else it
                            }
                        }
                    )
                }

                Text(
                    "Saved Sticker Library (${savedStickers.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                if (savedStickers.isEmpty()) {
                    Text(
                        "Save stickers here to reuse them across Freeform, Widget, and Wallpaper studios.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedStickers, key = { it.id }) { item ->
                            val cfg = item.payloadJson.fromStudioJsonOrNull<StickerItemConfig>()
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .size(96.dp)
                                    .clickable {
                                        val nextZ = (boardElements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                        val newEl = FreeformElement(
                                            kind = FreeformElementKind.STICKER,
                                            imagePath = cfg?.imagePath,
                                            scale = cfg?.defaultScale ?: 1f,
                                            widthFraction = 0.35f,
                                            heightFraction = 0.35f,
                                            zIndex = nextZ
                                        )
                                        boardElements = boardElements + newEl
                                        selectedId = newEl.id
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        if (!cfg?.imagePath.isNullOrBlank()) {
                                            StudioImageView(
                                                sourcePath = cfg?.imagePath,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Default.AutoAwesome, null)
                                        }
                                    }
                                    Text(item.title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
