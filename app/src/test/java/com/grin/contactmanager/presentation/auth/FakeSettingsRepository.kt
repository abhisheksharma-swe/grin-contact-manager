package com.grin.contactmanager.presentation.auth

import com.grin.contactmanager.domain.model.AppSettings
import com.grin.contactmanager.domain.model.ThemeMode
import com.grin.contactmanager.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setNotificationsEnabled(enabled: Boolean) = state.update { it.copy(notificationsEnabled = enabled) }
    override suspend fun setRememberedIdentifier(identifier: String?) = state.update { it.copy(rememberedIdentifier = identifier) }
}
