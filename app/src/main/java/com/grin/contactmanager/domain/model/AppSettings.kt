package com.grin.contactmanager.domain.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val notificationsEnabled: Boolean = true,
    /** Email or username to prefill on the login screen; `null` when "Remember me" is off. */
    val rememberedIdentifier: String? = null,
)
