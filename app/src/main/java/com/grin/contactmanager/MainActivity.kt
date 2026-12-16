package com.grin.contactmanager

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.domain.model.AppSettings
import com.grin.contactmanager.domain.model.ThemeMode
import com.grin.contactmanager.domain.repository.SettingsRepository
import com.google.firebase.FirebaseApp
import com.grin.contactmanager.presentation.navigation.AppNavHost
import com.grin.contactmanager.presentation.setup.FirebaseSetupScreen
import com.grin.contactmanager.presentation.theme.GrinTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // False in a build made without google-services.json. Nothing Firebase-backed may be created then.
        val firebaseConfigured = FirebaseApp.getApps(this).isNotEmpty()
        setContent {
            // Saved so a recreated activity starts in the user's theme instead of flashing the default
            // while DataStore is read again.
            var lastThemeMode by rememberSaveable { mutableStateOf(AppSettings().themeMode) }
            val themeMode by remember { settingsRepository.settings.map { it.themeMode } }
                .collectAsStateWithLifecycle(lastThemeMode)
            SideEffect { lastThemeMode = themeMode }
            val dark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            GrinTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // In landscape the navigation bar and the camera cutout are on the sides.
                    // These insets are zero in portrait.
                    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                        if (firebaseConfigured) AppNavHost() else FirebaseSetupScreen()
                    }
                }
            }
        }
    }
}
