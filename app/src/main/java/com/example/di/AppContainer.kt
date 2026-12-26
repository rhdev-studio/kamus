package com.example.di

import android.content.Context
import com.example.ai.OnlineTranslator
import com.example.data.db.DictReadOnlyDatabase
import com.example.data.db.UserDataDatabase
import com.example.data.pack.DictionaryPackManager
import com.example.data.prefs.UserPreferencesStore
import com.example.data.repo.DictionaryRepository
import com.example.data.repo.UserDataRepository
import com.example.tts.OfflineTtsManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val dictDatabase: DictReadOnlyDatabase by lazy {
        DictReadOnlyDatabase.create(appContext)
    }

    private val userDataDatabase: UserDataDatabase by lazy {
        UserDataDatabase.create(appContext)
    }

    val dictionaryRepository: DictionaryRepository by lazy {
        DictionaryRepository(dictDatabase.dictDao())
    }

    val userDataRepository: UserDataRepository by lazy {
        UserDataRepository(userDataDatabase.userDataDao())
    }

    val preferencesStore: UserPreferencesStore by lazy {
        UserPreferencesStore(appContext)
    }

    val ttsManager: OfflineTtsManager by lazy {
        OfflineTtsManager(appContext)
    }

    val onlineTranslator: OnlineTranslator by lazy {
        OnlineTranslator()
    }

    val packManager: DictionaryPackManager by lazy {
        DictionaryPackManager(appContext, dictionaryRepository)
    }
}
