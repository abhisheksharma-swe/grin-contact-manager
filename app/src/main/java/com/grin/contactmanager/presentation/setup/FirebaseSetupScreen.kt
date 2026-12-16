package com.grin.contactmanager.presentation.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.theme.Dimensions

/** Shown instead of the app when it was built without google-services.json. */
@Composable
fun FirebaseSetupScreen() {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceMd, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpaceLg),
    ) {
        IconBubble(Icons.Outlined.Settings, size = 112.dp)
        Text(
            stringResource(R.string.firebase_setup_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.firebase_setup_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.firebase_setup_steps, LocalContext.current.packageName),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
