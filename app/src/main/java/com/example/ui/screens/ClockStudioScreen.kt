package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockDesignConfig
import com.example.data.model.ClockStyle
import com.example.data.model.StudioType
import com.example.data.model.TextAlignOption
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.BorderShadowEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.TextStyleEditorPanel
import com.example.ui.components.parseHexColor
import com.example.ui.components.toComposeTextStyle
import com.example.widget.PinWidgetResult
import com.example.widget.WidgetPinHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    default24Hour: Boolean,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Idol Clock") }
    var config by remember { mutableStateOf(ClockDesignConfig(is24Hour = default24Hour)) }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<ClockDesignConfig>()?.let {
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

    suspend fun saveAndSync(): String {
        val saved = repository.saveProject(
            id = currentProjectId,
            type = StudioType.CLOCK,
            title = title,
            payloadJson = config.toStudioJson(),
            thumbnailPath = config.background.imagePath
        )
        currentProjectId = saved.id
        WidgetPinHelper.syncProjectToPlacedWidgets(context, saved.id, StudioType.CLOCK)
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
                        when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.CLOCK)) {
                            PinWidgetResult.PromptLaunched ->
                                onMessage("Pin prompt opened for \"$title\"")
                            PinWidgetResult.LauncherUnsupported ->
                                onMessage("Saved! Long-press Home Screen -> Widgets -> My Idol Clock.")
                        }
                    }
                },
                onSave = {
                    scope.launch {
                        saveAndSync()
                        onMessage("Saved clock \"$title\"")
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
            // Live Ticking Clock Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                ClockWidgetPreview(
                    config = config,
                    nowMillis = nowMillis,
                    modifier = if (config.style == ClockStyle.ANALOG) {
                        Modifier.size(185.dp)
                    } else {
                        Modifier.width(290.dp).height(155.dp)
                    }
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Clock", "Typography", "Background", "Frame").forEachIndexed { idx, label ->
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
                        Text("Clock Style", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClockStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = config.style == style,
                                    onClick = { config = config.copy(style = style) },
                                    label = { Text(style.label) }
                                )
                            }
                        }

                        if (config.style == ClockStyle.DIGITAL) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("24-Hour Format", style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = config.is24Hour,
                                    onCheckedChange = { config = config.copy(is24Hour = it) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Seconds", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.showSeconds,
                                onCheckedChange = { config = config.copy(showSeconds = it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Date Line", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.showDate,
                                onCheckedChange = { config = config.copy(showDate = it) }
                            )
                        }

                        if (config.style == ClockStyle.ANALOG) {
                            ColorSwatchPickerRow(
                                label = "Second / Accent Hand Color",
                                selectedHex = config.handAccentHex,
                                onColorSelected = { config = config.copy(handAccentHex = it) }
                            )
                            ColorSwatchPickerRow(
                                label = "Dial & Main Hands Color",
                                selectedHex = config.dialRingHex,
                                onColorSelected = { config = config.copy(dialRingHex = it) }
                            )
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val savedId = saveAndSync()
                                    when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.CLOCK)) {
                                        PinWidgetResult.PromptLaunched ->
                                            onMessage("Pin prompt opened for \"$title\"")
                                        PinWidgetResult.LauncherUnsupported ->
                                            onMessage("Saved! Long-press Home Screen -> Widgets -> My Idol Clock.")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_clock_widget_button")
                        ) {
                            Icon(Icons.Default.AddToHomeScreen, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save & Add Clock Widget to Home")
                        }
                    }

                    1 -> {
                        TextStyleEditorPanel(
                            spec = config.textStyle,
                            onUpdate = { config = config.copy(textStyle = it) }
                        )
                        StudioSliderRow(
                            label = "Clock Scale",
                            valueText = "${String.format("%.2f", config.clockSizeScale)}x",
                            value = config.clockSizeScale,
                            range = 0.7f..1.4f,
                            onValueChange = { config = config.copy(clockSizeScale = it) }
                        )
                    }

                    2 -> {
                        BackgroundEditorPanel(
                            spec = config.background,
                            onUpdate = { config = config.copy(background = it) },
                            onPickBackgroundImage = {
                                bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }

                    3 -> {
                        BorderShadowEditorPanel(
                            spec = config.borderShadow,
                            onUpdate = { config = config.copy(borderShadow = it) },
                            showSpacing = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClockWidgetPreview(
    config: ClockDesignConfig,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    val dateStr = remember(nowMillis / 60000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    StudioBackgroundBox(
        background = config.background,
        borderShadow = config.borderShadow,
        modifier = modifier
    ) {
        when (config.style) {
            ClockStyle.DIGITAL -> {
                val pattern = buildString {
                    append(if (config.is24Hour) "HH:mm" else "h:mm")
                    if (config.showSeconds) append(":ss")
                    if (!config.is24Hour) append(" a")
                }
                val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMillis))
                val horizAlign = when (config.textStyle.alignment) {
                    TextAlignOption.START -> Alignment.Start
                    TextAlignOption.CENTER -> Alignment.CenterHorizontally
                    TextAlignOption.END -> Alignment.End
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = horizAlign
                ) {
                    Text(
                        text = timeStr,
                        style = config.textStyle.toComposeTextStyle().copy(
                            fontSize = (config.textStyle.sizeSp * config.clockSizeScale).sp
                        ),
                        maxLines = 1
                    )
                    if (config.showDate) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dateStr,
                            style = config.textStyle.toComposeTextStyle().copy(
                                fontSize = (config.textStyle.sizeSp * 0.44f * config.clockSizeScale).coerceAtLeast(11f).sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            ClockStyle.ANALOG -> {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
                val sec = cal.get(Calendar.SECOND)
                val min = cal.get(Calendar.MINUTE)
                val hr = cal.get(Calendar.HOUR)
                val dialColor = parseHexColor(config.dialRingHex)
                val accentColor = parseHexColor(config.handAccentHex)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(6.dp)
                    ) {
                        val radius = (minOf(size.width, size.height) / 2f) * config.clockSizeScale.coerceIn(0.75f, 1.05f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = dialColor.copy(alpha = 0.25f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 - 90.0) * (PI / 180.0)
                            val inner = radius * 0.84f
                            val outer = radius * 0.94f
                            drawLine(
                                color = dialColor,
                                start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                                end = Offset(center.x + (outer * cos(angle)).toFloat(), center.y + (outer * sin(angle)).toFloat()),
                                strokeWidth = if (i % 3 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        // Hour hand
                        val hrAngle = ((hr + min / 60.0) * 30.0 - 90.0) * (PI / 180.0)
                        drawLine(
                            color = dialColor,
                            start = center,
                            end = Offset(center.x + (radius * 0.5f * cos(hrAngle)).toFloat(), center.y + (radius * 0.5f * sin(hrAngle)).toFloat()),
                            strokeWidth = 4.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Minute hand
                        val minAngle = ((min + sec / 60.0) * 6.0 - 90.0) * (PI / 180.0)
                        drawLine(
                            color = dialColor,
                            start = center,
                            end = Offset(center.x + (radius * 0.72f * cos(minAngle)).toFloat(), center.y + (radius * 0.72f * sin(minAngle)).toFloat()),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        if (config.showSeconds) {
                            val secAngle = (sec * 6.0 - 90.0) * (PI / 180.0)
                            drawLine(
                                color = accentColor,
                                start = center,
                                end = Offset(center.x + (radius * 0.8f * cos(secAngle)).toFloat(), center.y + (radius * 0.8f * sin(secAngle)).toFloat()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = accentColor, radius = 4.dp.toPx(), center = center)
                    }
                    if (config.showDate) {
                        Text(
                            text = dateStr,
                            style = config.textStyle.toComposeTextStyle().copy(fontSize = 12.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
