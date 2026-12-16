package com.grin.contactmanager.presentation.dashboard

import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.BlobBackground
import com.grin.contactmanager.presentation.components.BrandMark

@Composable
fun SplashScreen(onSignOut: () -> Unit) {
    var takingTooLong by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(12_000)
        takingTooLong = true
    }
    Box(Modifier.fillMaxSize()) {
        BlobBackground(bottom = true)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center).padding(bottom = 96.dp),
        ) {
            BrandMark(size = 92.dp)
            Text(stringResource(R.string.splash_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 28.dp))
            Text(stringResource(R.string.splash_tagline), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
        if (takingTooLong) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(start = 32.dp, end = 32.dp, bottom = 8.dp),
            ) {
                Text(stringResource(R.string.splash_slow), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                TextButton(onClick = onSignOut) { Text(stringResource(R.string.action_sign_out)) }
            }
        }
        CircularProgressIndicator(
            strokeWidth = 3.dp,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 96.dp).size(28.dp),
        )
    }
}
