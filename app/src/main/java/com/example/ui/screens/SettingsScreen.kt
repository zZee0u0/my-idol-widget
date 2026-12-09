package com.example.ui.screens

import android.os.Build
import android.text.format.Formatter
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsState
import com.example.data.local.StorageStats
import com.example.data.model.AppThemeMode
import com.example.data.model.WeekStartDay

@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    storageStats: StorageStats,
    activeWidgetBindingsCount: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onDefault24hChange: (Boolean) -> Unit,
    onDefaultWeekStartChange: (WeekStartDay) -> Unit,
    onAlignmentGuidesChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onRefreshStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Customize studio appearance, widget defaults, and local storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                SettingsSectionCard(
                    title = "Appearance",
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    Text("App Theme Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material You Dynamic Colors", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Match app chrome to your wallpaper palette",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.useDynamicColor,
                                onCheckedChange = onDynamicColorChange,
                                modifier = Modifier.testTag("dynamic_color_switch")
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = "Studio Defaults",
                    icon = { Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default 24-Hour Clock", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Applied to new Clock Studio projects",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.default24HourClock,
                            onCheckedChange = onDefault24hChange
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Freeform Alignment Guides", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Snap and display center guides while dragging layers",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.showAlignmentGuides,
                            onCheckedChange = onAlignmentGuidesChange
                        )
                    }
                    HorizontalDivider()
                    Text("Default Calendar Week Start", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeekStartDay.entries.forEach { day ->
                            FilterChip(
                                selected = settings.defaultWeekStart == day,
                                onClick = { onDefaultWeekStartChange(day) },
                                label = { Text(day.label) }
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = "Storage Management",
                    icon = { Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    StorageRow("Imported Media", Formatter.formatShortFileSize(context, storageStats.mediaBytes))
                    StorageRow("Compressed Thumbnails", Formatter.formatShortFileSize(context, storageStats.thumbnailBytes))
                    StorageRow("Temporary Cache", Formatter.formatShortFileSize(context, storageStats.cacheBytes))
                    StorageRow("Total App Media & Cache", Formatter.formatShortFileSize(context, storageStats.totalBytes))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onClearCache,
                            modifier = Modifier.testTag("clear_cache_button")
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null)
                            Text("  Clear Cache")
                        }
                        OutlinedButton(onClick = onRefreshStorage) {
                            Text("Refresh")
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = "Privacy & Permissions",
                    icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    Text(
                        "All designs, photos, stickers, custom icons, and widget layouts are stored 100% locally on your device using Room and private app storage. No account, cloud upload, or tracking is required.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Media imports use the zero-permission Android Photo Picker. Wallpaper application uses standard SET_WALLPAPER.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "About My Idol Widget",
                    icon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                ) {
                    Text("Version 1.0 • Native Jetpack Glance & Compose Studio", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Active home-screen widget instances configured: $activeWidgetBindingsCount",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Supports native Android home-screen Photo Widgets, Live Clocks, and Calendars via Jetpack Glance, plus custom launcher pinned app shortcuts (where supported by your launcher).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icon()
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

@Composable
private fun StorageRow(label: String, sizeText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(sizeText, style = MaterialTheme.typography.labelLarge)
    }
}
