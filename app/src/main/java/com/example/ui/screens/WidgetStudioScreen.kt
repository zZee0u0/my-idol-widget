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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaStorageManager
import com.example.data.model.CustomThemeConfig
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.ShapeKind
import com.example.data.model.StickerItemConfig
import com.example.data.model.StudioType
import com.example.data.model.WidgetDesignConfig
import com.example.data.model.WidgetSizeClass
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.BorderShadowEditorPanel
import com.example.ui.components.FreeformElementContent
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStyleEditorPanel
import com.example.ui.components.toComposeTextStyle
import com.example.widget.PinWidgetResult
import com.example.widget.WidgetPinHelper
import kotlinx.coroutines.launch

@Composable
fun WidgetStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Idol Photo Widget") }
    var config by remember {
        mutableStateOf(
            WidgetDesignConfig(
                photoPaths = listOf(MediaStorageManager.SAMPLE_SUNSET)
            )
        )
    }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    val savedThemes by repository.observeByType(StudioType.THEME).collectAsState(initial = emptyList())
    val savedStickers by repository.observeByType(StudioType.STICKER).collectAsState(initial = emptyList())

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<WidgetDesignConfig>()?.let {
                    config = it
                }
            }
        }
    }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val paths = uris.mapNotNull { repository.mediaStorage.importImageFromUri(it) }
                if (paths.isNotEmpty()) {
                    config = config.copy(photoPaths = paths)
                }
            }
        }
    }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = repository.mediaStorage.importImageFromUri(uri) ?: return@launch
                config = config.copy(background = config.background.copy(imagePath = path))
            }
        }
    }

    suspend fun saveAndSync(): String {
        val firstPhoto = config.photoPaths.firstOrNull() ?: config.background.imagePath
        val thumb = firstPhoto?.let { repository.mediaStorage.createThumbnailFromPath(it) }
        val saved = repository.saveProject(
            id = currentProjectId,
            type = StudioType.WIDGET,
            title = title,
            payloadJson = config.toStudioJson(),
            thumbnailPath = thumb
        )
        currentProjectId = saved.id
        WidgetPinHelper.syncProjectToPlacedWidgets(context, saved.id, StudioType.WIDGET)
        return saved.id
    }

    Scaffold(
        topBar = {
            StudioEditorTopBar(
                title = title,
                onTitleChange = { title = it },
                onBack = onBack,
                extraActionLabel = "Pin",
                onExtraAction = {
                    scope.launch {
                        val savedId = saveAndSync()
                        when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.WIDGET)) {
                            PinWidgetResult.PromptLaunched ->
                                onMessage("Saved & sent pin prompt for \"$title\"!")
                            PinWidgetResult.LauncherUnsupported ->
                                onMessage("Saved! Long-press Home Screen -> Widgets -> My Idol Widget to place it.")
                        }
                    }
                },
                onSave = {
                    scope.launch {
                        saveAndSync()
                        onMessage("Saved widget \"$title\"")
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
            // Realistic Widget Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                WidgetLivePreviewCard(
                    config = config,
                    modifier = when (config.sizeClass) {
                        WidgetSizeClass.SMALL -> Modifier.size(165.dp)
                        WidgetSizeClass.MEDIUM -> Modifier.width(290.dp).height(145.dp)
                        WidgetSizeClass.LARGE -> Modifier.size(205.dp)
                    }
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Widget", "Photos", "Text & Deco", "Style").forEachIndexed { idx, label ->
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
                        Text("Widget Size Class", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            WidgetSizeClass.entries.forEach { size ->
                                FilterChip(
                                    selected = config.sizeClass == size,
                                    onClick = { config = config.copy(sizeClass = size) },
                                    label = { Text(size.label) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val savedId = saveAndSync()
                                    when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.WIDGET)) {
                                        PinWidgetResult.PromptLaunched ->
                                            onMessage("Pin prompt opened for \"$title\"")
                                        PinWidgetResult.LauncherUnsupported ->
                                            onMessage("Saved! Long-press your home screen -> Widgets -> My Idol Widget.")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_widget_button")
                        ) {
                            Icon(Icons.Default.AddToHomeScreen, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save & Add to Home Screen")
                        }

                        if (savedThemes.isNotEmpty()) {
                            Text("Apply Saved Custom Theme", style = MaterialTheme.typography.labelLarge)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                savedThemes.forEach { themeProject ->
                                    val themeCfg = themeProject.payloadJson.fromStudioJsonOrNull<CustomThemeConfig>()
                                    FilterChip(
                                        selected = config.themeId == themeProject.id,
                                        onClick = {
                                            if (themeCfg != null) {
                                                config = config.copy(
                                                    themeId = themeProject.id,
                                                    background = themeCfg.background,
                                                    borderShadow = config.borderShadow.copy(
                                                        cornerRadiusDp = themeCfg.widgetCornerRadiusDp,
                                                        borderWidthDp = themeCfg.widgetBorderWidthDp,
                                                        borderHex = themeCfg.widgetBorderHex,
                                                        shadowDp = themeCfg.widgetShadowDp,
                                                        spacingDp = themeCfg.widgetSpacingDp
                                                    ),
                                                    textStyle = config.textStyle.copy(
                                                        fontKey = themeCfg.fontKey,
                                                        colorHex = themeCfg.textHex
                                                    )
                                                )
                                            }
                                        },
                                        label = { Text(themeProject.title) }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Text("Widget Photos (${config.photoPaths.size})", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    multiPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("widget_pick_photos_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick 1-4 Photos")
                            }
                            OutlinedButton(onClick = {
                                config = config.copy(
                                    photoPaths = listOf(
                                        MediaStorageManager.SAMPLE_SUNSET,
                                        MediaStorageManager.SAMPLE_BOTANICAL
                                    )
                                )
                            }) {
                                Text("Dual Sample")
                            }
                            if (config.photoPaths.isNotEmpty()) {
                                OutlinedButton(onClick = { config = config.copy(photoPaths = emptyList()) }) {
                                    Icon(Icons.Default.Delete, null)
                                }
                            }
                        }

                        StudioSliderRow(
                            label = "Image Zoom / Crop",
                            valueText = "${String.format("%.2f", config.imageZoom)}x",
                            value = config.imageZoom,
                            range = 0.8f..2.5f,
                            onValueChange = { config = config.copy(imageZoom = it) }
                        )
                        StudioSliderRow(
                            label = "Image Pan X",
                            valueText = "${(config.imageOffsetX * 100).toInt()}%",
                            value = config.imageOffsetX,
                            range = -0.5f..0.5f,
                            onValueChange = { config = config.copy(imageOffsetX = it) }
                        )
                        StudioSliderRow(
                            label = "Image Pan Y",
                            valueText = "${(config.imageOffsetY * 100).toInt()}%",
                            value = config.imageOffsetY,
                            range = -0.5f..0.5f,
                            onValueChange = { config = config.copy(imageOffsetY = it) }
                        )
                    }

                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Text Overlay", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.showTextOverlay,
                                onCheckedChange = { config = config.copy(showTextOverlay = it) }
                            )
                        }
                        if (config.showTextOverlay) {
                            OutlinedTextField(
                                value = config.titleText,
                                onValueChange = { config = config.copy(titleText = it) },
                                label = { Text("Headline Text") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = config.subtitleText,
                                onValueChange = { config = config.copy(subtitleText = it) },
                                label = { Text("Subtitle") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextStyleEditorPanel(
                                spec = config.textStyle,
                                onUpdate = { config = config.copy(textStyle = it) }
                            )
                        }

                        Text("Decorative Badges & Stickers", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            OutlinedButton(onClick = {
                                val deco = FreeformElement(
                                    kind = FreeformElementKind.SHAPE,
                                    shapeKind = ShapeKind.STAR,
                                    fillHex = "#FFD166",
                                    xFraction = 0.85f,
                                    yFraction = 0.2f,
                                    widthFraction = 0.2f,
                                    heightFraction = 0.2f
                                )
                                config = config.copy(decorativeElements = config.decorativeElements + deco)
                            }) {
                                Text("+ Sparkle")
                            }
                            OutlinedButton(onClick = {
                                val deco = FreeformElement(
                                    kind = FreeformElementKind.SHAPE,
                                    shapeKind = ShapeKind.HEART,
                                    fillHex = "#FF6B8B",
                                    xFraction = 0.16f,
                                    yFraction = 0.2f,
                                    widthFraction = 0.2f,
                                    heightFraction = 0.2f
                                )
                                config = config.copy(decorativeElements = config.decorativeElements + deco)
                            }) {
                                Text("+ Heart")
                            }
                            savedStickers.forEach { sticker ->
                                val cfg = sticker.payloadJson.fromStudioJsonOrNull<StickerItemConfig>()
                                OutlinedButton(onClick = {
                                    val deco = FreeformElement(
                                        kind = FreeformElementKind.STICKER,
                                        imagePath = cfg?.imagePath,
                                        xFraction = 0.8f,
                                        yFraction = 0.22f,
                                        widthFraction = 0.24f,
                                        heightFraction = 0.24f
                                    )
                                    config = config.copy(decorativeElements = config.decorativeElements + deco)
                                }) {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(sticker.title)
                                }
                            }
                            if (config.decorativeElements.isNotEmpty()) {
                                OutlinedButton(onClick = { config = config.copy(decorativeElements = emptyList()) }) {
                                    Text("Clear Deco")
                                }
                            }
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

@Composable
fun WidgetLivePreviewCard(
    config: WidgetDesignConfig,
    modifier: Modifier = Modifier
) {
    StudioBackgroundBox(
        background = config.background,
        borderShadow = config.borderShadow,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val photos = config.photoPaths
            if (photos.size == 1) {
                StudioImageView(
                    sourcePath = photos[0],
                    contentDescription = config.titleText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape((config.borderShadow.cornerRadiusDp - 6f).coerceAtLeast(8f).dp))
                        .graphicsLayer {
                            scaleX = config.imageZoom
                            scaleY = config.imageZoom
                            translationX = config.imageOffsetX * size.width
                            translationY = config.imageOffsetY * size.height
                        }
                )
            } else if (photos.size > 1) {
                val spacing = config.borderShadow.spacingDp.dp
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    photos.take(3).forEach { path ->
                        StudioImageView(
                            sourcePath = path,
                            contentDescription = config.titleText,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            if (config.showTextOverlay && (config.titleText.isNotBlank() || config.subtitleText.isNotBlank())) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                        .padding(10.dp)
                ) {
                    Column {
                        if (config.titleText.isNotBlank()) {
                            Text(
                                text = config.titleText,
                                style = config.textStyle.toComposeTextStyle(),
                                maxLines = 1
                            )
                        }
                        if (config.subtitleText.isNotBlank()) {
                            Text(
                                text = config.subtitleText,
                                style = config.textStyle.toComposeTextStyle().copy(
                                    fontSize = (config.textStyle.sizeSp * 0.68f).coerceAtLeast(10f).let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) }
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            config.decorativeElements.forEach { deco ->
                FreeformElementContent(
                    element = deco,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(34.dp)
                )
            }
        }
    }
}
