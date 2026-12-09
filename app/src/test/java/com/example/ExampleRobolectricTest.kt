package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MediaStorageManager
import com.example.data.model.ClockDesignConfig
import com.example.data.model.StudioType
import com.example.data.model.WidgetDesignConfig
import com.example.data.model.fromStudioJsonOrNull
import com.example.data.model.toStudioJson
import com.example.data.repository.StudioRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches My Idol Widget`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("My Idol Widget", appName)
    }

    @Test
    fun `repository saves duplicates renames deletes and binds widgets`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = StudioRepository(context, db, MediaStorageManager(context))

        val saved = repo.saveProject(
            type = StudioType.WIDGET,
            title = "Sunrise Card",
            payloadJson = WidgetDesignConfig(titleText = "Sunrise").toStudioJson()
        )
        val clock = repo.saveProject(
            type = StudioType.CLOCK,
            title = "Mono Clock",
            payloadJson = ClockDesignConfig(is24Hour = true).toStudioJson()
        )

        repo.bindAppWidget(appWidgetId = 42, projectId = saved.id, widgetKind = "WIDGET")
        val binding = repo.getWidgetBinding(42)
        assertNotNull(binding)
        assertEquals(saved.id, binding?.projectId)

        val copy = repo.duplicateProject(clock)
        assertEquals("Mono Clock Copy", copy.title)

        repo.renameProject(saved.id, "Sunset Card")
        val reloaded = repo.getProject(saved.id)
        assertEquals("Sunset Card", reloaded?.title)
        assertEquals("Sunrise", reloaded?.payloadJson?.fromStudioJsonOrNull<WidgetDesignConfig>()?.titleText)

        repo.deleteProject(copy.id)
        assertNull(repo.getProject(copy.id))
        assertEquals(2, repo.allProjects.first().size)
        db.close()
    }
}
