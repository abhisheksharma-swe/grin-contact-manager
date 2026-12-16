package com.grin.contactmanager.presentation.sync

import com.grin.contactmanager.presentation.components.ConfirmDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.SyncStep
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.components.SoftButton
import com.grin.contactmanager.presentation.contacts.messageRes
import com.grin.contactmanager.presentation.dashboard.SyncEventRow
import com.grin.contactmanager.presentation.dashboard.relativeTime
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.presentation.theme.GrinColors

@Composable
fun SyncScreen(viewModel: SyncViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.phase != SyncPhase.Overview) { viewModel.reset() }
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.setUploadDeviceContacts(true)
    }
    var confirmUpload by rememberSaveable { mutableStateOf(false) }
    if (confirmUpload) {
        ConfirmDialog(
            title = stringResource(R.string.sync_upload_confirm_title),
            message = stringResource(R.string.sync_upload_confirm_message),
            confirmLabel = stringResource(R.string.sync_upload_confirm_action),
            onConfirm = {
                confirmUpload = false
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                if (granted) viewModel.setUploadDeviceContacts(true) else permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            },
            onDismiss = { confirmUpload = false },
            destructive = false,
        )
    }
    SyncContent(
        state,
        onStart = viewModel::start,
        onReset = viewModel::reset,
        onUploadChange = { enabled ->
            if (enabled) confirmUpload = true else viewModel.setUploadDeviceContacts(false)
        },
    )
}

@Composable
fun SyncContent(state: SyncUiState, onStart: () -> Unit, onReset: () -> Unit, onUploadChange: (Boolean) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding, vertical = 20.dp),
    ) {
        when (val phase = state.phase) {
            SyncPhase.Overview -> Overview(state, onStart, onUploadChange)
            is SyncPhase.Running -> Running(phase.step, onReset)
            is SyncPhase.Completed -> Result(
                icon = Icons.Filled.CheckCircle,
                tint = GrinColors.success,
                title = stringResource(R.string.sync_completed_title),
                body = pluralStringResource(R.plurals.sync_success, phase.count, phase.count),
            ) { GrinButton(stringResource(R.string.action_done), onReset, Modifier.fillMaxWidth().height(50.dp)) }
            is SyncPhase.Failed -> Result(
                icon = Icons.Filled.Error,
                tint = MaterialTheme.colorScheme.error,
                title = stringResource(R.string.sync_failed_title),
                body = stringResource(phase.error.messageRes()),
            ) {
                GrinButton(stringResource(R.string.action_retry), onStart, Modifier.fillMaxWidth().height(50.dp))
                Spacer(Modifier.height(10.dp))
                SoftButton(stringResource(R.string.action_cancel), onReset, Modifier.fillMaxWidth().height(50.dp))
            }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun Overview(state: SyncUiState, onStart: () -> Unit, onUploadChange: (Boolean) -> Unit) {
    Spacer(Modifier.height(16.dp))
    IconBubble(Icons.Filled.Sync, size = 96.dp)
    Spacer(Modifier.height(20.dp))
    Title(stringResource(R.string.sync_overview_title), stringResource(R.string.sync_overview_body))
    Spacer(Modifier.height(24.dp))
    GrinCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.home_last_sync), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(state.lastSyncMillis?.let { relativeTime(it) } ?: stringResource(R.string.home_never), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.sync_auto_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
    GrinCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.sync_upload_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.sync_upload_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.uploadDeviceContacts, onCheckedChange = onUploadChange)
        }
    }
    Spacer(Modifier.height(16.dp))
    GrinButton(stringResource(R.string.sync_contacts), onStart, Modifier.fillMaxWidth().height(50.dp), icon = Icons.Filled.Sync)
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(stringResource(R.string.home_recent_activity), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        if (state.events.isEmpty()) {
            Text(stringResource(R.string.sync_history_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
        state.events.forEach { SyncEventRow(it) }
    }
}

@Composable
private fun Running(step: SyncStep, onCancel: () -> Unit) {
    // Progress reflects completed stages of the real sync, not a timer.
    val target = (step.ordinal + 1f) / (SyncStep.entries.size + 1)
    val progress by animateFloatAsState(target, animationSpec = tween(durationMillis = 450), label = "syncProgress")
    Spacer(Modifier.height(24.dp))
    Title(stringResource(R.string.sync_running_title), stringResource(R.string.sync_running_body))
    Spacer(Modifier.height(32.dp))
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progress },
            strokeWidth = 8.dp,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(180.dp),
        )
        Text(stringResource(R.string.percent, (progress * 100).toInt()), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
    }
    Spacer(Modifier.height(32.dp))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        listOf(R.string.sync_step_connecting, R.string.sync_step_uploading, R.string.sync_step_downloading, R.string.sync_step_saving).forEachIndexed { index, label ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val done = index < step.ordinal
                Icon(
                    if (done) Icons.Filled.CheckCircle else if (index == step.ordinal) Icons.Filled.Sync else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (done) GrinColors.success else MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Spacer(Modifier.height(48.dp))
    SoftButton(stringResource(R.string.action_cancel), onCancel, Modifier.fillMaxWidth().height(50.dp))
}

@Composable
private fun Result(icon: ImageVector, tint: Color, title: String, body: String, actions: @Composable () -> Unit) {
    Spacer(Modifier.height(72.dp))
    IconBubble(icon, tint = tint, size = 120.dp)
    Spacer(Modifier.height(24.dp))
    Title(title, body)
    Spacer(Modifier.height(48.dp))
    actions()
}
