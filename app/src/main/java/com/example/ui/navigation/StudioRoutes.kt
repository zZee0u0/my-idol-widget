package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeTabRoute

@Serializable
object StudioTabRoute

@Serializable
object CollectionTabRoute

@Serializable
object SettingsTabRoute

@Serializable
data class PhotoStudioRoute(val projectId: String? = null)

@Serializable
data class FreeformEditorRoute(val projectId: String? = null)

@Serializable
data class WidgetStudioRoute(val projectId: String? = null)

@Serializable
data class ClockStudioRoute(val projectId: String? = null)

@Serializable
data class CalendarStudioRoute(val projectId: String? = null)

@Serializable
data class IconStudioRoute(val projectId: String? = null)

@Serializable
data class WallpaperStudioRoute(val projectId: String? = null)

@Serializable
data class StickerStudioRoute(val projectId: String? = null)

@Serializable
data class ThemeBuilderRoute(val projectId: String? = null)
