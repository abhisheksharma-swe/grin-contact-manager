package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.AppSettings
import com.grin.contactmanager.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Device-local preferences. They belong to the installation, not the account. */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setRememberedIdentifier(identifier: String?)
}
