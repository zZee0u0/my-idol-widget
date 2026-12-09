package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.SavedProject
import com.example.data.model.StudioType
import com.example.data.model.WidgetInstanceBinding
import kotlinx.coroutines.flow.Flow

class StudioTypeConverters {
    @TypeConverter
    fun fromStudioType(type: StudioType): String = type.name

    @TypeConverter
    fun toStudioType(value: String): StudioType =
        StudioType.entries.firstOrNull { it.name == value } ?: StudioType.WIDGET
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<SavedProject>>

    @Query("SELECT * FROM projects WHERE type = :type ORDER BY updatedAt DESC")
    fun observeProjectsByType(type: StudioType): Flow<List<SavedProject>>

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecentProjects(limit: Int): Flow<List<SavedProject>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): SavedProject?

    @Query("SELECT * FROM projects WHERE type = :type ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestByType(type: StudioType): SavedProject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: SavedProject)

    @Query("UPDATE projects SET title = :newTitle, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: String, newTitle: String, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("DELETE FROM projects")
    suspend fun clearAllProjects()
}

@Dao
interface WidgetBindingDao {
    @Query("SELECT * FROM widget_bindings WHERE appWidgetId = :appWidgetId LIMIT 1")
    suspend fun getBinding(appWidgetId: Int): WidgetInstanceBinding?

    @Query("SELECT * FROM widget_bindings")
    fun observeAllBindings(): Flow<List<WidgetInstanceBinding>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBinding(binding: WidgetInstanceBinding)

    @Query("DELETE FROM widget_bindings WHERE appWidgetId = :appWidgetId")
    suspend fun deleteBinding(appWidgetId: Int)
}

@Database(
    entities = [SavedProject::class, WidgetInstanceBinding::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(StudioTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun widgetBindingDao(): WidgetBindingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "my_idol_widget.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
