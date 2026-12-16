package com.grin.contactmanager.presentation.auth

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Checkbox
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.presentation.components.BlobBackground
import com.grin.contactmanager.presentation.components.BrandMark
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.AppTextField
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.LabeledDivider
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.components.OutlinedActionButton
import com.grin.contactmanager.presentation.components.PasswordField
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onNavigateToPhone: () -> Unit,
    sessionExpired: Boolean = false,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val enabled = !state.isLoading

    Box(Modifier.fillMaxSize()) {
        BlobBackground(bottom = false)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = Dimensions.SpaceLg),
        ) {
            Spacer(Modifier.height(36.dp))
            BrandMark()
            Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Dimensions.SpaceSm))

            if (sessionExpired) ErrorBanner(stringResource(R.string.session_expired))
            state.error?.let { ErrorBanner(stringResource(it.messageRes())) }

            AppTextField(
                value = state.identifier,
                onValueChange = viewModel::onIdentifierChange,
                label = stringResource(R.string.field_email_or_username),
                errorMessage = state.identifierError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                keyboardType = KeyboardType.Email,
                leadingIcon = Icons.Filled.Email,
            )
            PasswordField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.field_password),
                isVisible = state.isPasswordVisible,
                onToggleVisibility = viewModel::togglePasswordVisibility,
                errorMessage = state.passwordError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .toggleable(state.rememberMe, enabled = enabled, role = Role.Checkbox, onValueChange = viewModel::onRememberMeChange),
                ) {
                    Checkbox(checked = state.rememberMe, onCheckedChange = null, modifier = Modifier.padding(vertical = 12.dp))
                    Text(stringResource(R.string.login_remember), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onNavigateToForgotPassword, enabled = enabled) {
                    Text(stringResource(R.string.action_forgot_password))
                }
            }
            LoadingButton(text = stringResource(R.string.action_sign_in), onClick = viewModel::submit, isLoading = state.isLoading)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.login_no_account), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onNavigateToRegister, enabled = enabled) { Text(stringResource(R.string.action_register)) }
            }

            LabeledDivider(stringResource(R.string.login_or))
            OutlinedActionButton(
                text = stringResource(R.string.action_continue_google),
                icon = Icons.Outlined.AccountCircle,
                enabled = enabled,
                onClick = { viewModel.signInWithGoogle(context) },
            )
            OutlinedActionButton(text = stringResource(R.string.action_continue_phone), icon = Icons.Outlined.Phone, enabled = enabled, onClick = onNavigateToPhone)
            OutlinedActionButton(text = stringResource(R.string.action_continue_guest), icon = Icons.Outlined.Person, enabled = enabled, onClick = viewModel::continueAsGuest)
        }
    }
}
