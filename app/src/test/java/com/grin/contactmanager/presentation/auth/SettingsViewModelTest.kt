package com.grin.contactmanager.presentation.auth

import com.grin.contactmanager.presentation.dashboard.FakePushTokenRepository
import com.grin.contactmanager.presentation.settings.SettingsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val pushTokens = FakePushTokenRepository()

    @Test fun `changing the notification switch updates the push token`() = runTest {
        SettingsViewModel(settings, pushTokens).setNotificationsEnabled(false)
        assertFalse(settings.settings.first().notificationsEnabled)
        assertEquals(1, pushTokens.registrations)
    }
}
