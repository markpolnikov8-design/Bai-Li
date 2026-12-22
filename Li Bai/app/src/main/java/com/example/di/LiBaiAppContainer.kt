package com.example.di

import android.content.Context
import com.example.audio.ChineseSpeechManager
import com.example.data.local.LiBaiDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.LiBaiRepository

class LiBaiAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: LiBaiDatabase by lazy {
        LiBaiDatabase.getInstance(appContext)
    }

    val repository: LiBaiRepository by lazy {
        LiBaiRepository(appContext, database, database.liBaiDao())
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val speechManager: ChineseSpeechManager by lazy {
        ChineseSpeechManager(appContext)
    }
}
