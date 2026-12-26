package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class UiLanguage(val code: String) {
    EN("en"),
    ID("id");

    companion object {
        fun fromCode(code: String?): UiLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UserPreferences(
    val uiLanguage: UiLanguage = UiLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val packManifestUrl: String = "",
)

private val Context.kamusDataStore by preferencesDataStore(name = "kamus_prefs")

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PACK_MANIFEST_URL = stringPreferencesKey("pack_manifest_url")
    }

    val preferencesFlow: Flow<UserPreferences> = context.kamusDataStore.data.map { prefs ->
        UserPreferences(
            uiLanguage = UiLanguage.fromCode(prefs[Keys.UI_LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            packManifestUrl = prefs[Keys.PACK_MANIFEST_URL].orEmpty(),
        )
    }

    suspend fun setUiLanguage(language: UiLanguage) {
        context.kamusDataStore.edit { it[Keys.UI_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kamusDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setPackManifestUrl(url: String) {
        context.kamusDataStore.edit { it[Keys.PACK_MANIFEST_URL] = url.trim() }
    }
}
