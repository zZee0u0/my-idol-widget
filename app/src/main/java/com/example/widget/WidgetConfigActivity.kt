package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.IdolWidgetApplication
import com.example.data.local.MediaStorageManager
import com.example.data.model.CalendarDesignConfig
import com.example.data.model.ClockDesignConfig
import com.example.data.model.SavedProject
import com.example.data.model.StudioType
import com.example.data.model.WidgetDesignConfig
import com.example.data.model.toStudioJson
import com.example.ui.components.ColorSwatchPickerRow
import com.example.ui.components.StudioImageView
import com.example.ui.theme.MyIdolWidgetTheme
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val providerClassName = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)?.provider?.className.orEmpty()

        val targetType = when {
            providerClassName.contains("Clock") -> StudioType.CLOCK
            providerClassName.contains("Calendar") -> StudioType.CALENDAR
            else -> StudioType.WIDGET
        }

        val app = application as IdolWidgetApplication

        setContent {
            val settings by app.settingsDataStore.settingsFlow.collectAsState(
                initial = com.example.data.local.AppSettingsState()
            )
            MyIdolWidgetTheme(
                themeMode = settings.themeMode,
                useDynamicColor = settings.useDynamicColor
            ) {
                WidgetConfigureScreen(
                    appWidgetId = appWidgetId,
                    targetType = targetType,
                    app = app,
                    onConfigured = {
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, resultValue)
                        finish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigureScreen(
    appWidgetId: Int,
    targetType: StudioType,
    app: IdolWidgetApplication,
    onConfigured: () -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val savedDesigns by app.repository.observeByType(targetType).collectAsState(initial = emptyList())
    var quickTitle by remember { mutableStateOf("My ${targetType.label}") }
    var quickColorHex by remember { mutableStateOf("#FFE5EA") }

    suspend fun bindAndFinish(project: SavedProject) {
        val kind = when (targetType) {
            StudioType.CLOCK -> WidgetPinHelper.KIND_CLOCK
            StudioType.CALENDAR -> WidgetPinHelper.KIND_CALENDAR
            else -> WidgetPinHelper.KIND_WIDGET
        }
        app.repository.bindAppWidget(appWidgetId, project.id, kind)
        val manager = GlanceAppWidgetManager(app)
        val glanceId = manager.getGlanceIdBy(appWidgetId)
        val glanceWidget = when (targetType) {
            StudioType.CLOCK -> IdolClockGlanceWidget()
            StudioType.CALENDAR -> IdolCalendarGlanceWidget()
            else -> IdolCustomGlanceWidget()
        }
        updateAppWidgetState(app, glanceId) { prefs ->
            prefs[WidgetKeys.KEY_PROJECT_ID] = project.id
            prefs[WidgetKeys.KEY_REVISION] = (prefs[WidgetKeys.KEY_REVISION] ?: 0) + 1
        }
        glanceWidget.update(app, glanceId)
        onConfigured()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Configure ${targetType.label}") },
                navigationIcon = {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Quick Create & Place", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = quickTitle,
                            onValueChange = { quickTitle = it },
                            label = { Text("Widget Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ColorSwatchPickerRow(
                            label = "Quick Tint Color",
                            selectedHex = quickColorHex,
                            onColorSelected = { quickColorHex = it }
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val json = when (targetType) {
                                        StudioType.CLOCK -> ClockDesignConfig(
                                            background = com.example.data.model.BackgroundSpec(solidHex = quickColorHex)
                                        ).toStudioJson()
                                        StudioType.CALENDAR -> CalendarDesignConfig(
                                            background = com.example.data.model.BackgroundSpec(solidHex = quickColorHex)
                                        ).toStudioJson()
                                        else -> WidgetDesignConfig(
                                            titleText = quickTitle,
                                            photoPaths = listOf(MediaStorageManager.SAMPLE_SUNSET),
                                            background = com.example.data.model.BackgroundSpec(solidHex = quickColorHex)
                                        ).toStudioJson()
                                    }
                                    val created = app.repository.saveProject(
                                        type = targetType,
                                        title = quickTitle,
                                        payloadJson = json
                                    )
                                    bindAndFinish(created)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create & Place Widget")
                        }
                    }
                }
            }

            if (savedDesigns.isNotEmpty()) {
                item {
                    Text(
                        text = "Or Select Saved ${targetType.label} Design",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(savedDesigns, key = { it.id }) { project ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch { bindAndFinish(project) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!project.thumbnailPath.isNullOrBlank()) {
                                    StudioImageView(
                                        sourcePath = project.thumbnailPath,
                                        contentDescription = project.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Widgets, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.title, style = MaterialTheme.typography.titleMedium)
                                Text(project.type.label, style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Select",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
