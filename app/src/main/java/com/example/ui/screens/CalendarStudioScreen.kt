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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MediaStorageManager
import com.example.data.model.CalendarDesignConfig
import com.example.data.model.CalendarLayoutMode
import com.example.data.model.StudioType
import com.example.data.model.WeekStartDay
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import com.example.ui.components.BackgroundEditorPanel
import com.example.ui.components.BorderShadowEditorPanel
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioBackgroundBox
import com.example.ui.components.StudioEditorTopBar
import com.example.ui.components.StudioImageView
import com.example.ui.components.TextStyleEditorPanel
import com.example.ui.components.parseHexColor
import com.example.ui.components.toComposeTextStyle
import com.example.widget.PinWidgetResult
import com.example.widget.WidgetPinHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarStudioScreen(
    projectId: String?,
    repository: StudioRepository,
    defaultWeekStart: WeekStartDay,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Idol Calendar") }
    var config by remember {
        mutableStateOf(
            CalendarDesignConfig(
                weekStartDay = defaultWeekStart,
                photoPath = MediaStorageManager.SAMPLE_BOTANICAL
            )
        )
    }
    var activeTab by remember { mutableIntStateOf(0) }
    var currentProjectId by remember { mutableStateOf(projectId) }

    LaunchedEffect(projectId) {
        if (projectId != null) {
            repository.getProject(projectId)?.let { project ->
                title = project.title
                project.payloadJson.fromStudioJsonOrNull<CalendarDesignConfig>()?.let {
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
                config = config.copy(photoPath = path)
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
        val thumb = config.photoPath ?: config.background.imagePath
        val saved = repository.saveProject(
            id = currentProjectId,
            type = StudioType.CALENDAR,
            title = title,
            payloadJson = config.toStudioJson(),
            thumbnailPath = thumb
        )
        currentProjectId = saved.id
        WidgetPinHelper.syncProjectToPlacedWidgets(context, saved.id, StudioType.CALENDAR)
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
                        when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.CALENDAR)) {
                            PinWidgetResult.PromptLaunched ->
                                onMessage("Pin prompt opened for \"$title\"")
                            PinWidgetResult.LauncherUnsupported ->
                                onMessage("Saved! Long-press Home Screen -> Widgets -> My Idol Calendar.")
                        }
                    }
                },
                onSave = {
                    scope.launch {
                        saveAndSync()
                        onMessage("Saved calendar \"$title\"")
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(245.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                CalendarWidgetPreview(
                    config = config,
                    modifier = if (config.layoutMode == CalendarLayoutMode.MINIMAL_DATE) {
                        Modifier.size(175.dp)
                    } else {
                        Modifier.width(295.dp).height(210.dp)
                    }
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                listOf("Calendar", "Colors", "Background", "Frame").forEachIndexed { idx, label ->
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
                        Text("Calendar Layout", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            CalendarLayoutMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.layoutMode == mode,
                                    onClick = { config = config.copy(layoutMode = mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        Text("Week Start Day", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeekStartDay.entries.forEach { day ->
                                FilterChip(
                                    selected = config.weekStartDay == day,
                                    onClick = { config = config.copy(weekStartDay = day) },
                                    label = { Text(day.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Month Header", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.showMonthHeader,
                                onCheckedChange = { config = config.copy(showMonthHeader = it) }
                            )
                        }

                        if (config.layoutMode == CalendarLayoutMode.SPLIT_PHOTO_DATE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Default.AddPhotoAlternate, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pick Side Photo")
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val savedId = saveAndSync()
                                    when (WidgetPinHelper.requestPinWidget(context, savedId, StudioType.CALENDAR)) {
                                        PinWidgetResult.PromptLaunched ->
                                            onMessage("Pin prompt opened for \"$title\"")
                                        PinWidgetResult.LauncherUnsupported ->
                                            onMessage("Saved! Long-press Home Screen -> Widgets -> My Idol Calendar.")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_calendar_widget_button")
                        ) {
                            Icon(Icons.Default.AddToHomeScreen, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save & Add Calendar Widget to Home")
                        }
                    }

                    1 -> {
                        ColorSwatchPickerRow(
                            label = "Today Highlight Badge Color",
                            selectedHex = config.highlightHex,
                            onColorSelected = { config = config.copy(highlightHex = it) }
                        )
                        ColorSwatchPickerRow(
                            label = "Today Highlight Text Color",
                            selectedHex = config.highlightTextHex,
                            onColorSelected = { config = config.copy(highlightTextHex = it) }
                        )
                        TextStyleEditorPanel(
                            spec = config.textStyle,
                            onUpdate = { config = config.copy(textStyle = it) },
                            showAlignment = false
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
                            onUpdate = { config = config.copy(borderShadow = it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarWidgetPreview(
    config: CalendarDesignConfig,
    modifier: Modifier = Modifier
) {
    val now = remember { Calendar.getInstance() }
    val todayDay = now.get(Calendar.DAY_OF_MONTH)
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time) }
    val dayOfWeekTitle = remember { SimpleDateFormat("EEEE", Locale.getDefault()).format(now.time) }
    val monthShort = remember { SimpleDateFormat("MMM", Locale.getDefault()).format(now.time).uppercase() }

    val baseTextStyle = config.textStyle.toComposeTextStyle()
    val highlightColor = parseHexColor(config.highlightHex)
    val highlightTextColor = parseHexColor(config.highlightTextHex)

    StudioBackgroundBox(
        background = config.background,
        borderShadow = config.borderShadow,
        modifier = modifier
    ) {
        when (config.layoutMode) {
            CalendarLayoutMode.MINIMAL_DATE -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = monthShort,
                        style = baseTextStyle.copy(
                            color = highlightColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = todayDay.toString(),
                        style = baseTextStyle.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = dayOfWeekTitle,
                        style = baseTextStyle.copy(fontSize = 13.sp)
                    )
                }
            }

            CalendarLayoutMode.SPLIT_PHOTO_DATE -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!config.photoPath.isNullOrBlank()) {
                        StudioImageView(
                            sourcePath = config.photoPath,
                            contentDescription = "Calendar photo",
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Box(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                        MonthlyGridBody(config, now, todayDay, monthTitle, baseTextStyle, highlightColor, highlightTextColor)
                    }
                }
            }

            CalendarLayoutMode.MONTHLY_GRID -> {
                MonthlyGridBody(config, now, todayDay, monthTitle, baseTextStyle, highlightColor, highlightTextColor)
            }
        }
    }
}

@Composable
private fun MonthlyGridBody(
    config: CalendarDesignConfig,
    now: Calendar,
    todayDay: Int,
    monthTitle: String,
    baseTextStyle: androidx.compose.ui.text.TextStyle,
    highlightColor: androidx.compose.ui.graphics.Color,
    highlightTextColor: androidx.compose.ui.graphics.Color
) {
    val cells = remember(now.get(Calendar.MONTH), now.get(Calendar.YEAR), config.weekStartDay) {
        buildMonthCalendarGrid(now, config.weekStartDay)
    }
    val headers = remember(config.weekStartDay) { weekdayHeaders(config.weekStartDay) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy((config.borderShadow.spacingDp * 0.4f).dp)
    ) {
        if (config.showMonthHeader) {
            Text(
                text = monthTitle,
                style = baseTextStyle.copy(
                    fontSize = (config.textStyle.sizeSp * 1.15f).sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { h ->
                Text(
                    text = h,
                    style = baseTextStyle.copy(
                        fontSize = (config.textStyle.sizeSp * 0.78f).coerceAtLeast(9f).sp,
                        color = highlightColor,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                week.forEach { dayNum ->
                    val isToday = dayNum == todayDay
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNum != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .then(
                                        if (isToday) Modifier.clip(CircleShape).background(highlightColor)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = baseTextStyle.copy(
                                        fontSize = (config.textStyle.sizeSp * 0.85f).coerceAtLeast(9f).sp,
                                        color = if (isToday) highlightTextColor else baseTextStyle.color,
                                        fontWeight = if (isToday) FontWeight.Bold else baseTextStyle.fontWeight
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun weekdayHeaders(startDay: WeekStartDay): List<String> {
    val all = listOf("S", "M", "T", "W", "T", "F", "S")
    val offset = when (startDay) {
        WeekStartDay.SUNDAY -> 0
        WeekStartDay.MONDAY -> 1
        WeekStartDay.SATURDAY -> 6
    }
    return List(7) { i -> all[(i + offset) % 7] }
}

fun buildMonthCalendarGrid(now: Calendar, startDay: WeekStartDay): List<Int?> {
    val cal = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
    val startCalConst = when (startDay) {
        WeekStartDay.SUNDAY -> Calendar.SUNDAY
        WeekStartDay.MONDAY -> Calendar.MONDAY
        WeekStartDay.SATURDAY -> Calendar.SATURDAY
    }
    val leadingBlanks = (firstDayOfWeek - startCalConst + 7) % 7
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val result = MutableList<Int?>(leadingBlanks) { null }
    for (d in 1..daysInMonth) result.add(d)
    while (result.size % 7 != 0) result.add(null)
    return result
}
