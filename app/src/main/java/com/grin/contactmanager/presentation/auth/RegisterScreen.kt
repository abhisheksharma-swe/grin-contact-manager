package com.grin.contactmanager.presentation.auth

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.AppTextField
import com.grin.contactmanager.presentation.components.BackIconButton
import com.grin.contactmanager.presentation.components.BlobBackground
import com.grin.contactmanager.presentation.components.BrandMark
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.LabeledDivider
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.components.OutlinedActionButton
import com.grin.contactmanager.presentation.components.PasswordField
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.utils.InputValidator

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToPhone: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val enabled = !state.isLoading

    Box(Modifier.fillMaxSize()) {
        BlobBackground(bottom = false)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp)
                .padding(bottom = Dimensions.SpaceLg),
        ) {
            Row(Modifier.fillMaxWidth()) {
                BackIconButton(onClick = onNavigateToLogin)
            }
            BrandMark()
            Text(stringResource(R.string.register_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.register_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))

            state.error?.let { ErrorBanner(stringResource(it.messageRes())) }

            AppTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.field_name),
                leadingIcon = Icons.Filled.Person,
                errorMessage = state.nameError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
            )
            AppTextField(
                value = state.username,
                onValueChange = viewModel::onUsernameChange,
                label = stringResource(R.string.field_username),
                leadingIcon = Icons.Filled.AlternateEmail,
                errorMessage = state.usernameError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
            )
            AppTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.field_email),
                leadingIcon = Icons.Filled.Email,
                errorMessage = state.emailError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                keyboardType = KeyboardType.Email,
            )
            PasswordField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.field_password),
                isVisible = state.isPasswordVisible,
                onToggleVisibility = viewModel::togglePasswordVisibility,
                errorMessage = state.passwordError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
                imeAction = ImeAction.Next,
            )
            PasswordField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                label = stringResource(R.string.field_confirm_password),
                isVisible = state.isPasswordVisible,
                onToggleVisibility = viewModel::togglePasswordVisibility,
                errorMessage = state.confirmPasswordError?.let { stringResource(it.messageRes()) },
                enabled = enabled,
            )
            Column(Modifier.fillMaxWidth().padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val password = state.password
                Requirement(R.string.password_rule_length, password.length >= InputValidator.MIN_PASSWORD_LENGTH)
                Requirement(R.string.password_rule_letter, password.any(Char::isLetter))
                Requirement(R.string.password_rule_digit, password.any(Char::isDigit))
            }
            Spacer(Modifier.height(4.dp))
            LoadingButton(text = stringResource(R.string.action_create_account), onClick = viewModel::submit, isLoading = state.isLoading)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.register_have_account), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onNavigateToLogin, enabled = enabled) { Text(stringResource(R.string.action_sign_in)) }
            }

            LabeledDivider(stringResource(R.string.login_or))
            OutlinedActionButton(
                text = stringResource(R.string.action_continue_google),
                icon = Icons.Outlined.AccountCircle,
                enabled = enabled,
                onClick = { viewModel.signInWithGoogle(context) },
            )
            OutlinedActionButton(text = stringResource(R.string.action_continue_phone), icon = Icons.Outlined.Phone, enabled = enabled, onClick = onNavigateToPhone)
        }
    }
}

@Composable
private fun Requirement(label: Int, met: Boolean) {
    val color = if (met) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(if (met) Icons.Outlined.CheckCircle else Icons.Outlined.Circle, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = color)
    }
}
