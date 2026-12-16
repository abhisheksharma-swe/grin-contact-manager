package com.grin.contactmanager.presentation.contacts

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import com.grin.contactmanager.presentation.components.ConfirmDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.presentation.auth.messageRes
import com.grin.contactmanager.presentation.components.AppTextField
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.components.grinFieldColors
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun ContactFormScreen(
    onBack: () -> Unit,
    onSaved: (idChanged: Boolean) -> Unit,
    viewModel: ContactFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) { if (state.isSaved) onSaved(state.idChanged) }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.hasUnsavedChanges) confirmDiscard = true else onBack() }
    BackHandler(enabled = state.hasUnsavedChanges) { confirmDiscard = true }
    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_title),
            message = stringResource(R.string.discard_message),
            confirmLabel = stringResource(R.string.action_discard),
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            onDismiss = { confirmDiscard = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(60.dp)) {
            IconButton(onClick = leave) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(if (state.isEditing) R.string.contact_edit_title else R.string.contact_add_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        state.error?.takeUnless { it == ContactError.Duplicate }?.let { ErrorBanner(stringResource(it.messageRes())) }

        if (state.isLoading) {
            Box(Modifier.fillMaxWidth().padding(Dimensions.SpaceXl), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp), contentAlignment = Alignment.Center) {
            if (state.name.isBlank()) {
                IconBubble(Icons.Outlined.Person, size = 112.dp)
            } else {
                ContactAvatar(state.name, size = 112.dp)
            }
        }

        val enabled = !state.isSaving
        FieldLabel(R.string.field_name, required = true)
        AppTextField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            label = stringResource(R.string.field_name_hint),
            leadingIcon = Icons.Outlined.Person,
            errorMessage = state.nameError?.let { stringResource(it.messageRes()) },
            enabled = enabled,
        )
        FieldLabel(R.string.field_phone, required = true)
        AppTextField(
            value = state.phoneNumber,
            onValueChange = viewModel::onPhoneChange,
            label = stringResource(R.string.field_phone_hint),
            leadingIcon = Icons.Outlined.Phone,
            errorMessage = state.phoneError?.let { stringResource(it.contactPhoneMessageRes()) }
                ?: if (state.error == ContactError.Duplicate) stringResource(R.string.contact_error_duplicate) else null,
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
        )
        FieldLabel(R.string.contact_email_optional, required = false)
        AppTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = stringResource(R.string.field_email_hint),
            leadingIcon = Icons.Outlined.Email,
            errorMessage = state.emailError?.let { stringResource(it.messageRes()) },
            enabled = enabled,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
        )
        // A contact's source is fixed once it exists (the security rules enforce this).
        if (!state.isEditing) {
            FieldLabel(R.string.field_source, required = false)
            SourceDropdown(state.source, enabled, viewModel::onSourceChange)
        }
        Spacer(Modifier.height(28.dp))
        LoadingButton(
            text = stringResource(if (state.isEditing) R.string.action_save_changes else R.string.action_save_contact),
            onClick = viewModel::save,
            isLoading = state.isSaving,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FieldLabel(label: Int, required: Boolean) {
    Row(Modifier.padding(top = 14.dp, bottom = 6.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        if (required) Text(" *", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceDropdown(selected: ContactSource, enabled: Boolean, onSelect: (ContactSource) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    fun label(source: ContactSource) = if (source == ContactSource.DEVICE) R.string.filter_device else R.string.filter_manual
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(
            value = stringResource(label(selected)),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = MaterialTheme.shapes.medium,
            colors = grinFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ContactSource.entries.forEach { source ->
                DropdownMenuItem(
                    text = { Text(stringResource(label(source))) },
                    onClick = {
                        onSelect(source)
                        expanded = false
                    },
                )
            }
        }
    }
}
