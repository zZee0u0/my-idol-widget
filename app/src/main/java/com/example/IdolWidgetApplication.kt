package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.repository.StudioRepository

class IdolWidgetApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val mediaStorage: MediaStorageManager by lazy { MediaStorageManager(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val repository: StudioRepository by lazy {
        StudioRepository(this, database, mediaStorage)
    }
}
