package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockStyle
import com.example.data.model.CustomThemeConfig
import com.example.data.model.IconShapeOption
import com.example.data.model.StudioType
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.parseHexColor
import com.example.ui.theme.StudioFont
import kotlinx.coroutines.launch

@Composable
fun ThemeBuilderScreen(
    projectId: String?,
    repository: StudioRepository,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("My Custom Theme") }
    var config by remember { mutableStateOf(CustomThemeConfig()) }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    val wallpapers by repository.observeByType(StudioType.WALLPAPER).collectAsState(initial = emptyList())

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<CustomThemeConfig>()?.let {
                    config = it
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

    Scaffold(
        topBar = {
            StudioEditorTopBar(
                title = title,
                onTitleChange = { title = it },
                onBack = onBack,
                onSave = {
                    scope.launch {
                        val saved = repository.saveProject(
                            id = currentProjectId,
                            type = StudioType.THEME,
                            title = title,
                            payloadJson = config.toStudioJson(),
                            thumbnailPath = config.background.imagePath
                        )
                        currentProjectId = saved.id
                        onMessage("Saved theme \"$title\"")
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
            // Live Home-Screen Theme Mockup Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                ThemeHomeScreenPreview(
                    config = config,
                    modifier = Modifier.fillMaxSize()
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Backdrop", "Widgets", "Fonts & Icons", "Manage").forEachIndexed { idx, label ->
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
                        BackgroundEditorPanel(
                            spec = config.background,
                            onUpdate = { config = config.copy(background = it) },
                            onPickBackgroundImage = {
                                bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        if (wallpapers.isNotEmpty()) {
                            Text("Link Saved Wallpaper", style = MaterialTheme.typography.labelLarge)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                wallpapers.forEach { wp ->
                                    FilterChip(
                                        selected = config.wallpaperProjectId == wp.id,
                                        onClick = { config = config.copy(wallpaperProjectId = wp.id) },
                                        label = { Text(wp.title) }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Text("Widget Geometry & Borders", style = MaterialTheme.typography.titleMedium)
                        StudioSliderRow(
                            label = "Widget Corner Radius",
                            valueText = "${config.widgetCornerRadiusDp.toInt()} dp",
                            value = config.widgetCornerRadiusDp,
                            range = 0f..40f,
                            onValueChange = { config = config.copy(widgetCornerRadiusDp = it) }
                        )
                        StudioSliderRow(
                            label = "Widget Border Width",
                            valueText = "${String.format("%.1f", config.widgetBorderWidthDp)} dp",
                            value = config.widgetBorderWidthDp,
                            range = 0f..8f,
                            onValueChange = { config = config.copy(widgetBorderWidthDp = it) }
                        )
                        ColorSwatchPickerRow(
                            label = "Widget Border Color",
                            selectedHex = config.widgetBorderHex,
                            onColorSelected = { config = config.copy(widgetBorderHex = it) }
                        )
                        StudioSliderRow(
                            label = "Widget Shadow",
                            valueText = "${config.widgetShadowDp.toInt()} dp",
                            value = config.widgetShadowDp,
                            range = 0f..20f,
                            onValueChange = { config = config.copy(widgetShadowDp = it) }
                        )
                        StudioSliderRow(
                            label = "Layout Spacing",
                            valueText = "${config.widgetSpacingDp.toInt()} dp",
                            value = config.widgetSpacingDp,
                            range = 4f..22f,
                            onValueChange = { config = config.copy(widgetSpacingDp = it) }
                        )
                    }

                    2 -> {
                        Text("Theme Typography", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            StudioFont.entries.forEach { font ->
                                FilterChip(
                                    selected = config.fontKey == font.key,
                                    onClick = { config = config.copy(fontKey = font.key) },
                                    label = { Text(font.displayName, fontFamily = font.family) }
                                )
                            }
                        }
                        ColorSwatchPickerRow(
                            label = "Accent Color",
                            selectedHex = config.accentHex,
                            onColorSelected = { config = config.copy(accentHex = it) }
                        )
                        ColorSwatchPickerRow(
                            label = "Primary Text Color",
                            selectedHex = config.textHex,
                            onColorSelected = { config = config.copy(textHex = it) }
                        )
                        Text("Icon Shape Style", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconShapeOption.entries.forEach { shape ->
                                FilterChip(
                                    selected = config.iconShape == shape,
                                    onClick = { config = config.copy(iconShape = shape) },
                                    label = { Text(shape.label) }
                                )
                            }
                        }
                        StudioSliderRow(
                            label = "Icon Corner Radius",
                            valueText = "${config.iconCornerRadiusDp.toInt()} dp",
                            value = config.iconCornerRadiusDp,
                            range = 0f..28f,
                            onValueChange = { config = config.copy(iconCornerRadiusDp = it) }
                        )
                        Text("Clock Style Hint", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClockStyle.entries.forEach { cs ->
                                FilterChip(
                                    selected = config.clockStyle == cs,
                                    onClick = { config = config.copy(clockStyle = cs) },
                                    label = { Text(cs.label) }
                                )
                            }
                        }
                    }

                    3 -> {
                        Text("Arrangement & Theme Actions", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = config.layoutArrangementNote,
                            onValueChange = { config = config.copy(layoutArrangementNote = it) },
                            label = { Text("Home-Screen Arrangement Note") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val saved = repository.saveProject(
                                            id = currentProjectId,
                                            type = StudioType.THEME,
                                            title = title,
                                            payloadJson = config.toStudioJson()
                                        )
                                        val copy = repository.duplicateProject(saved)
                                        currentProjectId = copy.id
                                        title = copy.title
                                        onMessage("Duplicated as \"${copy.title}\"")
                                    }
                                },
                                modifier = Modifier.testTag("duplicate_theme_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Duplicate Theme")
                            }
                            if (currentProjectId != null) {
                                OutlinedButton(onClick = {
                                    val idToDelete = currentProjectId ?: return@OutlinedButton
                                    scope.launch {
                                        repository.deleteProject(idToDelete)
                                        onMessage("Deleted theme")
                                        onBack()
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeHomeScreenPreview(
    config: CustomThemeConfig,
    modifier: Modifier = Modifier
) {
    val fontFamily = StudioFont.fromKey(config.fontKey).family
    val accent = parseHexColor(config.accentHex)
    val ink = parseHexColor(config.textHex)
    val border = parseHexColor(config.widgetBorderHex, Color.White)
    val widgetShape = RoundedCornerShape(config.widgetCornerRadiusDp.dp)
    val iconShape = when (config.iconShape) {
        IconShapeOption.CIRCLE -> CircleShape
        IconShapeOption.SQUIRCLE -> RoundedCornerShape(22.dp)
        IconShapeOption.HEXAGON -> RoundedCornerShape(12.dp)
        IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(config.iconCornerRadiusDp.dp)
    }

    StudioBackgroundBox(
        background = config.background,
        borderShadow = com.example.data.model.BorderShadowSpec(cornerRadiusDp = 24f, paddingDp = 14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(config.widgetSpacingDp.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(config.widgetSpacingDp.dp)
            ) {
                // Sample themed Clock widget tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .shadow(config.widgetShadowDp.dp, widgetShape)
                        .clip(widgetShape)
                        .background(Color.White.copy(alpha = 0.72f))
                        .then(
                            if (config.widgetBorderWidthDp > 0f) {
                                Modifier.border(config.widgetBorderWidthDp.dp, border, widgetShape)
                            } else Modifier
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (config.clockStyle == ClockStyle.DIGITAL) "09:41" else "12:00",
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = ink
                        )
                        Text(
                            text = "WED • DEC 9",
                            fontFamily = fontFamily,
                            fontSize = 10.sp,
                            color = accent
                        )
                    }
                }
                // Sample themed Photo/Mood widget tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .shadow(config.widgetShadowDp.dp, widgetShape)
                        .clip(widgetShape)
                        .background(accent.copy(alpha = 0.25f))
                        .then(
                            if (config.widgetBorderWidthDp > 0f) {
                                Modifier.border(config.widgetBorderWidthDp.dp, border, widgetShape)
                            } else Modifier
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "Widget Theme",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = ink
                    )
                }
            }

            // Sample themed App Icon row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Icons.Default.Star to "Stars",
                    Icons.Default.Favorite to "Mood",
                    Icons.Default.MusicNote to "Music",
                    Icons.Default.Apps to "Apps"
                ).forEach { (icon, label) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow((config.widgetShadowDp * 0.5f).dp, iconShape)
                                .clip(iconShape)
                                .background(accent.copy(alpha = 0.85f))
                                .then(
                                    if (config.widgetBorderWidthDp > 0f) {
                                        Modifier.border(config.widgetBorderWidthDp.dp, border, iconShape)
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(label, fontFamily = fontFamily, fontSize = 10.sp, color = ink)
                    }
                }
            }
        }
    }
}
