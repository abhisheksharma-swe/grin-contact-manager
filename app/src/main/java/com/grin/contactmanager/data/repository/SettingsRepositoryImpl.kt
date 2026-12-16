package com.grin.contactmanager.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.grin.contactmanager.domain.model.AppSettings
import com.grin.contactmanager.domain.model.ThemeMode
import com.grin.contactmanager.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {
    private val theme = stringPreferencesKey("theme_mode")
    private val notifications = booleanPreferencesKey("notifications_enabled")
    private val remembered = stringPreferencesKey("remembered_identifier")

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == p[theme] } ?: ThemeMode.LIGHT,
            notificationsEnabled = p[notifications] ?: true,
            rememberedIdentifier = p[remembered],
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[theme] = mode.name }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[notifications] = enabled }
    }

    override suspend fun setRememberedIdentifier(identifier: String?) {
        context.settingsDataStore.edit { if (identifier == null) it.remove(remembered) else it[remembered] = identifier }
    }
}
