package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.StudioType

private data class StudioCatalogEntry(
    val type: StudioType,
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val tintBg: Color,
    val tintFg: Color
)

@Composable
fun StudioHubScreen(
    onLaunchStudio: (StudioType) -> Unit,
    modifier: Modifier = Modifier
) {
    val studios = listOf(
        StudioCatalogEntry(
            StudioType.PHOTO_LAYOUT,
            "Photo Studio",
            "1, 2, 4, 6, 9 grids & freeform collages with independent crop, zoom, rotation, frames & overlays.",
            "Editor",
            Icons.Default.PhotoLibrary,
            Color(0xFFFFE5EA), Color(0xFFB52B46)
        ),
        StudioCatalogEntry(
            StudioType.FREEFORM,
            "Freeform Canvas",
            "Unrestricted layer editor for photos, text, stickers & shapes with drag-drop, snap guides & undo/redo.",
            "Pro Canvas",
            Icons.Default.Layers,
            Color(0xFFECE8FF), Color(0xFF533AC9)
        ),
        StudioCatalogEntry(
            StudioType.WIDGET,
            "Widget Studio",
            "Small, medium & large native home-screen photo widgets with custom gradients, borders & shadows.",
            "Home Widget",
            Icons.Default.Widgets,
            Color(0xFFFFF1D6), Color(0xFFA46307)
        ),
        StudioCatalogEntry(
            StudioType.CLOCK,
            "Clock Studio",
            "Digital & analog home-screen clock widgets with 12h/24h live time, fonts, sizes & alignment.",
            "Home Widget",
            Icons.Default.AccessTime,
            Color(0xFFD9F3EE), Color(0xFF176B5F)
        ),
        StudioCatalogEntry(
            StudioType.CALENDAR,
            "Calendar Studio",
            "Monthly grids & minimal date widgets with custom week start day, today highlight & typography.",
            "Home Widget",
            Icons.Default.CalendarMonth,
            Color(0xFFE2EEFF), Color(0xFF215B9E)
        ),
        StudioCatalogEntry(
            StudioType.THEME,
            "Theme Builder",
            "Combine custom HEX palettes, multi-stop gradients, fonts, shapes, wallpapers & icon styles.",
            "Full Pack",
            Icons.Default.Palette,
            Color(0xFFFDE6F2), Color(0xFF9C2D67)
        ),
        StudioCatalogEntry(
            StudioType.ICON_PACK,
            "Icon Studio",
            "Upload custom icon art, shape & border it, organize collections & pin supported app shortcuts.",
            "Shortcuts",
            Icons.Default.Apps,
            Color(0xFFE7F5E9), Color(0xFF256D31)
        ),
        StudioCatalogEntry(
            StudioType.WALLPAPER,
            "Wallpaper Studio",
            "Transform photos with gradients, blur, stickers & text, then apply to your device wallpaper.",
            "Wallpaper",
            Icons.Default.Wallpaper,
            Color(0xFFFFEDE0), Color(0xFFA84C14)
        ),
        StudioCatalogEntry(
            StudioType.STICKER,
            "Sticker Studio",
            "Import transparent PNGs & JPGs, build personal sticker packs & place them in widgets/wallpapers.",
            "Packs",
            Icons.Default.AutoAwesome,
            Color(0xFFF3E8FF), Color(0xFF6B2CA8)
        )
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Creation Studios",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Build every element from scratch with zero preset restrictions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(studios, key = { it.type.name }) { studio ->
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchStudio(studio.type) }
                            .testTag("studio_card_${studio.type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(studio.tintBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = studio.icon,
                                        contentDescription = studio.title,
                                        tint = studio.tintFg,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Surface(
                                    color = studio.tintBg.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = studio.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studio.tintFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = studio.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = studio.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minLines = 3
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Open Studio",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
