package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SavedProject
import com.example.data.model.StudioType
import com.example.ui.components.StudioImageView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudioShortcut(
    val type: StudioType,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentBg: Color,
    val accentTint: Color,
    val testTag: String
)

@Composable
fun HomeScreen(
    recentProjects: List<SavedProject>,
    widgetCount: Int,
    onOpenStudio: (StudioType, String?) -> Unit,
    onViewCollection: () -> Unit,
    onExploreAllStudios: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcuts = listOf(
        StudioShortcut(StudioType.PHOTO_LAYOUT, "Photo Studio", "Collages & grids", Icons.Default.PhotoLibrary, Color(0xFFFFE5EA), Color(0xFFB52B46), "shortcut_photo"),
        StudioShortcut(StudioType.FREEFORM, "Freeform", "Open layer canvas", Icons.Default.Layers, Color(0xFFECE8FF), Color(0xFF533AC9), "shortcut_freeform"),
        StudioShortcut(StudioType.WIDGET, "Widget Studio", "Home screen tiles", Icons.Default.Widgets, Color(0xFFFFF1D6), Color(0xFFA46307), "shortcut_widget"),
        StudioShortcut(StudioType.CLOCK, "Clock Studio", "Analog & digital", Icons.Default.AccessTime, Color(0xFFD9F3EE), Color(0xFF176B5F), "shortcut_clock"),
        StudioShortcut(StudioType.CALENDAR, "Calendar", "Monthly & minimal", Icons.Default.CalendarMonth, Color(0xFFE2EEFF), Color(0xFF215B9E), "shortcut_calendar"),
        StudioShortcut(StudioType.THEME, "Theme Builder", "Full custom look", Icons.Default.Palette, Color(0xFFFDE6F2), Color(0xFF9C2D67), "shortcut_theme"),
        StudioShortcut(StudioType.ICON_PACK, "Icon Studio", "App shortcut icons", Icons.Default.Apps, Color(0xFFE7F5E9), Color(0xFF256D31), "shortcut_icon"),
        StudioShortcut(StudioType.WALLPAPER, "Wallpaper", "Overlays & blur", Icons.Default.Wallpaper, Color(0xFFFFEDE0), Color(0xFFA84C14), "shortcut_wallpaper"),
        StudioShortcut(StudioType.STICKER, "Stickers", "PNG cutouts & packs", Icons.Default.AutoAwesome, Color(0xFFF3E8FF), Color(0xFF6B2CA8), "shortcut_sticker")
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                // Welcome Hero Card
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_hero_1796781166730),
                            contentDescription = "My Idol Widget studio showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x661F172C),
                                            Color(0xCC1F172C)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "CREATIVE STUDIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "$widgetCount Active Home Widgets",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "My Idol Widget",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Design unrestricted widgets, clocks, calendars, collages & home-screen themes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onOpenStudio(StudioType.WIDGET, null) },
                                        modifier = Modifier.testTag("hero_create_widget_button")
                                    ) {
                                        Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("New Widget")
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenStudio(StudioType.FREEFORM, null) },
                                        modifier = Modifier.testTag("hero_freeform_button")
                                    ) {
                                        Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Freeform")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Quick Actions Strip
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionPill(
                            title = "Photo Grid",
                            icon = Icons.Default.PhotoLibrary,
                            onClick = { onOpenStudio(StudioType.PHOTO_LAYOUT, null) },
                            modifier = Modifier.weight(1f).testTag("quick_photo")
                        )
                        QuickActionPill(
                            title = "Live Clock",
                            icon = Icons.Default.AccessTime,
                            onClick = { onOpenStudio(StudioType.CLOCK, null) },
                            modifier = Modifier.weight(1f).testTag("quick_clock")
                        )
                        QuickActionPill(
                            title = "Theme",
                            icon = Icons.Default.Palette,
                            onClick = { onOpenStudio(StudioType.THEME, null) },
                            modifier = Modifier.weight(1f).testTag("quick_theme")
                        )
                    }
                }
            }

            item {
                // Studio Shortcuts
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Design Studios",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(onClick = onExploreAllStudios) {
                            Text("All Studios")
                        }
                    }

                    shortcuts.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenStudio(item.type, null) }
                                        .testTag(item.testTag)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(item.accentBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.title,
                                                tint = item.accentTint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Projects",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(
                        onClick = onViewCollection,
                        modifier = Modifier.testTag("view_collection_button")
                    ) {
                        Text("My Collection")
                    }
                }
            }

            if (recentProjects.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_collection_1796781167747),
                                contentDescription = "No saved projects yet",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Your studio canvas is ready",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Create a widget, collage, clock, or theme from scratch—saved locally for instant reuse.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentProjects, key = { it.id }) { project ->
                            RecentProjectCard(
                                project = project,
                                onClick = { onOpenStudio(project.type, project.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
        modifier = modifier
            .height(54.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentProjectCard(
    project: SavedProject,
    onClick: () -> Unit
) {
    val dateLabel = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(168.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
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
                    Icon(
                        imageVector = Icons.Default.Collections,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = project.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
