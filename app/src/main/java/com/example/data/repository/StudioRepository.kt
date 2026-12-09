package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.MediaStorageManager
import com.example.data.model.SavedProject
import com.example.data.model.StudioType
import com.example.data.model.WidgetInstanceBinding
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class StudioRepository(
    private val context: Context,
    private val database: AppDatabase,
    val mediaStorage: MediaStorageManager
) {
    private val projectDao = database.projectDao()
    private val widgetBindingDao = database.widgetBindingDao()

    val allProjects: Flow<List<SavedProject>> = projectDao.observeAllProjects()
    val recentProjects: Flow<List<SavedProject>> = projectDao.observeRecentProjects(10)
    val widgetBindings: Flow<List<WidgetInstanceBinding>> = widgetBindingDao.observeAllBindings()

    fun observeByType(type: StudioType): Flow<List<SavedProject>> =
        projectDao.observeProjectsByType(type)

    suspend fun getProject(id: String): SavedProject? = projectDao.getProjectById(id)

    suspend fun getLatestByType(type: StudioType): SavedProject? = projectDao.getLatestByType(type)

    suspend fun saveProject(
        id: String? = null,
        type: StudioType,
        title: String,
        payloadJson: String,
        thumbnailPath: String? = null
    ): SavedProject {
        val now = System.currentTimeMillis()
        val existing = id?.let { projectDao.getProjectById(it) }
        val resolvedThumb = thumbnailPath ?: existing?.thumbnailPath
        val project = SavedProject(
            id = existing?.id ?: id ?: UUID.randomUUID().toString(),
            type = type,
            title = title.ifBlank { "${type.label} Design" },
            thumbnailPath = resolvedThumb,
            payloadJson = payloadJson,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        projectDao.upsertProject(project)
        return project
    }

    suspend fun duplicateProject(project: SavedProject): SavedProject {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            title = "${project.title} Copy",
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(copy)
        return copy
    }

    suspend fun renameProject(id: String, newTitle: String) {
        if (newTitle.isNotBlank()) {
            projectDao.renameProject(id, newTitle.trim(), System.currentTimeMillis())
        }
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteProjectById(id)
    }

    suspend fun bindAppWidget(appWidgetId: Int, projectId: String, widgetKind: String) {
        widgetBindingDao.upsertBinding(
            WidgetInstanceBinding(
                appWidgetId = appWidgetId,
                projectId = projectId,
                widgetKind = widgetKind,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getWidgetBinding(appWidgetId: Int): WidgetInstanceBinding? =
        widgetBindingDao.getBinding(appWidgetId)

    suspend fun removeWidgetBinding(appWidgetId: Int) {
        widgetBindingDao.deleteBinding(appWidgetId)
    }
}
