package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.presentation.components.ConfirmDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.grin.contactmanager.presentation.profile.openAppSettings
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.components.IconBubble
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun DeviceContactsScreen(onBack: () -> Unit, viewModel: DeviceContactsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onPermissionResult(granted)
    }

    // Checked on every resume, because the permission can be granted in system settings.
    LifecycleResumeEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            viewModel.onPermissionResult(true)
        }
        onPauseOrDispose { }
    }

    var confirmStop by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = state.isImporting) { confirmStop = true }
    if (confirmStop && state.isImporting) {
        ConfirmDialog(
            title = stringResource(R.string.device_stop_title),
            message = stringResource(R.string.device_stop_message),
            confirmLabel = stringResource(R.string.device_stop_action),
            onConfirm = {
                confirmStop = false
                onBack()
            },
            onDismiss = { confirmStop = false },
        )
    }

    val result = state.result
    val resultText = result?.let {
        stringResource(R.string.device_import_result, it.added, it.skippedDuplicates, it.failed)
    }
    LaunchedEffect(resultText) {
        resultText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resultShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.safeDrawingPadding(),
        bottomBar = {
            if (state.access == DeviceAccess.GRANTED && state.selected.isNotEmpty()) {
                GrinButton(
                    text = pluralStringResource(R.plurals.device_import_action, state.selected.size, state.selected.size),
                    onClick = viewModel::importSelected,
                    enabled = !state.isImporting,
                    icon = Icons.Outlined.FileDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimensions.ScreenPadding)
                        .height(50.dp),
                )
            }
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceSm),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimensions.ScreenPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(60.dp)) {
                IconButton(onClick = { if (state.isImporting) confirmStop = true else onBack() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.device_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
            if (state.isImporting) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            when (state.access) {
                DeviceAccess.NEEDS_CONSENT -> Rationale(
                    body = stringResource(R.string.device_rationale),
                    action = stringResource(R.string.device_allow),
                    onAction = { launcher.launch(Manifest.permission.READ_CONTACTS) },
                )
                DeviceAccess.DENIED -> Rationale(
                    body = stringResource(R.string.device_denied),
                    action = stringResource(R.string.device_open_settings),
                    onAction = { context.openAppSettings() },
                    secondaryAction = stringResource(R.string.device_try_again),
                    onSecondary = { launcher.launch(Manifest.permission.READ_CONTACTS) },
                )
                DeviceAccess.GRANTED -> Granted(state, viewModel)
            }
        }
    }
}

@Composable
private fun Granted(state: DeviceContactsUiState, viewModel: DeviceContactsViewModel) {
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.loadFailed -> {
            ErrorBanner(stringResource(R.string.device_load_failed))
            TextButton(onClick = viewModel::load) { Text(stringResource(R.string.action_retry)) }
        }
        state.items.isEmpty() -> EmptyState(stringResource(R.string.device_empty_title), stringResource(R.string.device_empty_body))
        else -> {
            Text(stringResource(R.string.device_privacy_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.device_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear))
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = Color.Transparent,
                    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpaceSm)) {
                DeviceFilter.entries.forEach { option ->
                    val label = when (option) {
                        DeviceFilter.ALL -> R.string.filter_all
                        DeviceFilter.NOT_ADDED -> R.string.device_filter_not_added
                        DeviceFilter.ADDED -> R.string.device_already_added
                    }
                    FilterChip(
                        selected = option == state.filter,
                        onClick = { viewModel.onFilterChange(option) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(R.plurals.device_selected, state.selected.size, state.selected.size),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = viewModel::selectAllVisible) { Text(stringResource(R.string.device_select_all)) }
                TextButton(onClick = viewModel::clearSelection, enabled = state.selected.isNotEmpty()) {
                    Text(stringResource(R.string.action_clear))
                }
            }
            LazyColumn {
                items(state.visibleItems, key = { it.key }) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpaceMd),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !item.alreadyAdded) { viewModel.toggle(item) }
                            .padding(vertical = Dimensions.SpaceXs),
                    ) {
                        ContactAvatar(item.contact.name)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.contact.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                item.contact.phoneNumber,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.alreadyAdded) {
                            Text(stringResource(R.string.device_already_added), style = MaterialTheme.typography.labelSmall)
                        } else {
                            Checkbox(checked = item.key in state.selected, onCheckedChange = { viewModel.toggle(item) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Rationale(
    body: String,
    action: String,
    onAction: () -> Unit,
    secondaryAction: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceMd, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpaceLg),
    ) {
        IconBubble(Icons.Outlined.Contacts, size = 112.dp)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        GrinButton(action, onAction, Modifier.fillMaxWidth().height(50.dp))
        if (secondaryAction != null && onSecondary != null) TextButton(onClick = onSecondary) { Text(secondaryAction) }
    }
}
