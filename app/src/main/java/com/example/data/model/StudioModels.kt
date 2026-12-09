package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

val StudioJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class StudioType(val label: String) {
    PHOTO_LAYOUT("Photo Layout"),
    FREEFORM("Freeform"),
    WIDGET("Widget"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    ICON_PACK("Custom Icon"),
    WALLPAPER("Wallpaper"),
    STICKER("Sticker"),
    THEME("Custom Theme")
}

@Serializable
enum class BackgroundMode {
    SOLID,
    GRADIENT,
    IMAGE
}

@Serializable
data class BackgroundSpec(
    val mode: BackgroundMode = BackgroundMode.SOLID,
    val solidHex: String = "#FFF7EE",
    val gradientStops: List<String> = listOf("#FFE0E6", "#FFE8C8", "#D9F3EE"),
    val gradientAngleDeg: Float = 135f,
    val opacity: Float = 1f,
    val blurRadiusDp: Float = 0f,
    val imagePath: String? = null
)

@Serializable
data class BorderShadowSpec(
    val cornerRadiusDp: Float = 22f,
    val borderWidthDp: Float = 0f,
    val borderHex: String = "#FFFFFF",
    val shadowDp: Float = 6f,
    val paddingDp: Float = 12f,
    val spacingDp: Float = 8f
)

@Serializable
enum class TextAlignOption {
    START, CENTER, END
}

@Serializable
data class TextStyleSpec(
    val fontKey: String = "outfit",
    val colorHex: String = "#1F172C",
    val sizeSp: Float = 18f,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val letterSpacingSp: Float = 0f
)

@Serializable
enum class PhotoArrangement(val label: String, val slotCount: Int) {
    SINGLE("1 Photo", 1),
    SPLIT_TWO("2 Split", 2),
    GRID_FOUR("4 Grid", 4),
    GRID_SIX("6 Grid", 6),
    GRID_NINE("9 Grid", 9),
    COLLAGE_CUSTOM("Collage", 5)
}

@Serializable
data class PhotoSlot(
    val id: String = UUID.randomUUID().toString(),
    val imagePath: String? = null,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val cornerRadiusDp: Float = 14f,
    val xFraction: Float = 0f,
    val yFraction: Float = 0f,
    val widthFraction: Float = 1f,
    val heightFraction: Float = 1f
)

@Serializable
enum class PhotoFrameStyle(val label: String) {
    NONE("Clean"),
    POLAROID("Polaroid"),
    FILM("Film Strip"),
    SOFT_MATTE("Matte Frame")
}

@Serializable
data class PhotoLayoutConfig(
    val arrangement: PhotoArrangement = PhotoArrangement.GRID_FOUR,
    val isFreeformSlots: Boolean = false,
    val slots: List<PhotoSlot> = emptyList(),
    val background: BackgroundSpec = BackgroundSpec(solidHex = "#FAF7F2"),
    val borderShadow: BorderShadowSpec = BorderShadowSpec(cornerRadiusDp = 24f, spacingDp = 8f, paddingDp = 12f),
    val overlayHex: String = "#FFFFFF",
    val overlayAlpha: Float = 0f,
    val frameStyle: PhotoFrameStyle = PhotoFrameStyle.NONE,
    val captionText: String = "",
    val captionStyle: TextStyleSpec = TextStyleSpec(sizeSp = 15f)
)

@Serializable
enum class FreeformElementKind {
    PHOTO, TEXT, STICKER, SHAPE
}

@Serializable
enum class ShapeKind(val label: String) {
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    PILL("Pill"),
    STAR("Sparkle"),
    HEART("Heart")
}

@Serializable
data class FreeformElement(
    val id: String = UUID.randomUUID().toString(),
    val kind: FreeformElementKind,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val widthFraction: Float = 0.35f,
    val heightFraction: Float = 0.35f,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f,
    val alpha: Float = 1f,
    val zIndex: Int = 0,
    val imagePath: String? = null,
    val text: String = "My Idol",
    val textStyle: TextStyleSpec = TextStyleSpec(),
    val shapeKind: ShapeKind = ShapeKind.ROUNDED_RECT,
    val fillHex: String = "#E85D75",
    val strokeHex: String = "#FFFFFF",
    val strokeWidthDp: Float = 0f,
    val cornerRadiusDp: Float = 16f
)

@Serializable
data class FreeformDesignConfig(
    val canvasWidthRatio: Float = 1f,
    val canvasHeightRatio: Float = 1f,
    val background: BackgroundSpec = BackgroundSpec(
        mode = BackgroundMode.GRADIENT,
        gradientStops = listOf("#FFF3EA", "#FFE4EE")
    ),
    val borderShadow: BorderShadowSpec = BorderShadowSpec(cornerRadiusDp = 24f),
    val elements: List<FreeformElement> = emptyList()
)

@Serializable
enum class WidgetSizeClass(val label: String, val aspectRatio: Float, val gridDesc: String) {
    SMALL("Small (2x2)", 1f, "2 x 2"),
    MEDIUM("Medium (4x2)", 2.0f, "4 x 2"),
    LARGE("Large (4x4)", 1f, "4 x 4")
}

@Serializable
data class WidgetDesignConfig(
    val sizeClass: WidgetSizeClass = WidgetSizeClass.SMALL,
    val photoPaths: List<String> = emptyList(),
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val imageZoom: Float = 1f,
    val titleText: String = "Daily Mood",
    val subtitleText: String = "Tap to customize",
    val showTextOverlay: Boolean = true,
    val textStyle: TextStyleSpec = TextStyleSpec(colorHex = "#FFFFFF", sizeSp = 18f),
    val background: BackgroundSpec = BackgroundSpec(
        mode = BackgroundMode.GRADIENT,
        gradientStops = listOf("#E85D75", "#E69F3E")
    ),
    val borderShadow: BorderShadowSpec = BorderShadowSpec(cornerRadiusDp = 24f, paddingDp = 10f),
    val decorativeElements: List<FreeformElement> = emptyList(),
    val themeId: String? = null
)

@Serializable
enum class ClockStyle(val label: String) {
    DIGITAL("Digital"),
    ANALOG("Analog")
}

@Serializable
data class ClockDesignConfig(
    val style: ClockStyle = ClockStyle.DIGITAL,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val clockSizeScale: Float = 1f,
    val textStyle: TextStyleSpec = TextStyleSpec(fontKey = "jetbrains_mono", colorHex = "#1F172C", sizeSp = 34f),
    val handAccentHex: String = "#E85D75",
    val dialRingHex: String = "#1F172C",
    val background: BackgroundSpec = BackgroundSpec(
        mode = BackgroundMode.GRADIENT,
        gradientStops = listOf("#FFF6EC", "#FFE5EA")
    ),
    val borderShadow: BorderShadowSpec = BorderShadowSpec(cornerRadiusDp = 24f, paddingDp = 14f)
)

@Serializable
enum class CalendarLayoutMode(val label: String) {
    MONTHLY_GRID("Monthly Grid"),
    MINIMAL_DATE("Minimal Date"),
    SPLIT_PHOTO_DATE("Photo + Date")
}

@Serializable
enum class WeekStartDay(val label: String, val javaDayOfWeekValue: Int) {
    SUNDAY("Sunday", 7),
    MONDAY("Monday", 1),
    SATURDAY("Saturday", 6)
}

@Serializable
data class CalendarDesignConfig(
    val layoutMode: CalendarLayoutMode = CalendarLayoutMode.MONTHLY_GRID,
    val weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    val highlightHex: String = "#E85D75",
    val highlightTextHex: String = "#FFFFFF",
    val textStyle: TextStyleSpec = TextStyleSpec(fontKey = "outfit", colorHex = "#1F172C", sizeSp = 13f),
    val background: BackgroundSpec = BackgroundSpec(solidHex = "#FFFFFF"),
    val borderShadow: BorderShadowSpec = BorderShadowSpec(cornerRadiusDp = 24f, paddingDp = 14f, spacingDp = 6f),
    val showMonthHeader: Boolean = true,
    val photoPath: String? = null
)

@Serializable
enum class IconShapeOption(val label: String) {
    ROUNDED_SQUARE("Rounded"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    HEXAGON("Hexagon")
}

@Serializable
data class CustomIconConfig(
    val label: String = "My App",
    val imagePath: String? = null,
    val shape: IconShapeOption = IconShapeOption.ROUNDED_SQUARE,
    val cornerRadiusDp: Float = 20f,
    val backgroundHex: String = "#FFE5EA",
    val borderWidthDp: Float = 0f,
    val borderHex: String = "#E85D75",
    val imageScale: Float = 0.85f,
    val collectionName: String = "General",
    val targetPackageName: String? = null,
    val targetActivityName: String? = null
)

@Serializable
data class WallpaperDesignConfig(
    val baseImagePath: String? = null,
    val imageScale: Float = 1f,
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val imageRotationDeg: Float = 0f,
    val background: BackgroundSpec = BackgroundSpec(
        mode = BackgroundMode.GRADIENT,
        gradientStops = listOf("#F9DDE4", "#FFF2DF", "#DDF3EE")
    ),
    val overlayGradientHexes: List<String> = listOf("#000000", "#000000"),
    val overlayAlpha: Float = 0f,
    val blurRadiusDp: Float = 0f,
    val elements: List<FreeformElement> = emptyList()
)

@Serializable
data class StickerItemConfig(
    val imagePath: String? = null,
    val collectionName: String = "Personal",
    val defaultScale: Float = 1f,
    val tintHex: String? = null,
    val isTransparentPng: Boolean = true
)

@Serializable
data class CustomThemeConfig(
    val background: BackgroundSpec = BackgroundSpec(
        mode = BackgroundMode.GRADIENT,
        gradientStops = listOf("#FFE6EE", "#FFF5E1")
    ),
    val widgetCornerRadiusDp: Float = 24f,
    val widgetBorderWidthDp: Float = 1.5f,
    val widgetBorderHex: String = "#FFFFFF",
    val widgetShadowDp: Float = 8f,
    val widgetSpacingDp: Float = 10f,
    val fontKey: String = "outfit",
    val accentHex: String = "#E85D75",
    val textHex: String = "#1F172C",
    val iconShape: IconShapeOption = IconShapeOption.ROUNDED_SQUARE,
    val iconCornerRadiusDp: Float = 18f,
    val wallpaperProjectId: String? = null,
    val stickerCollectionName: String = "Personal",
    val clockStyle: ClockStyle = ClockStyle.DIGITAL,
    val layoutArrangementNote: String = "2x2 Photo + 4x2 Clock + 4 Custom Icons"
)

@Entity(tableName = "projects")
data class SavedProject(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val type: StudioType,
    val title: String,
    val thumbnailPath: String? = null,
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "widget_bindings")
data class WidgetInstanceBinding(
    @PrimaryKey val appWidgetId: Int,
    val projectId: String,
    val widgetKind: String,
    val updatedAt: Long = System.currentTimeMillis()
)

inline fun <reified T> T.toStudioJson(): String = StudioJson.encodeToString(this)

inline fun <reified T> String.fromStudioJsonOrNull(): T? = runCatching {
    StudioJson.decodeFromString<T>(this)
}.getOrNull()
