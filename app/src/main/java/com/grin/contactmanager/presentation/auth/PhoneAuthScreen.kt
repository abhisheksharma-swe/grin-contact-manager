package com.grin.contactmanager.presentation.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.components.AppTextField
import com.grin.contactmanager.presentation.components.BlobBackground
import com.grin.contactmanager.presentation.components.BrandMark
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.presentation.components.BackIconButton
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun PhoneAuthScreen(
    onBack: () -> Unit,
    viewModel: PhoneAuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val isCodeStep = state.step == PhoneStep.EnterCode

    Box(Modifier.fillMaxSize()) {
        BlobBackground(bottom = false)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceMd),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
        ) {
            Row(Modifier.fillMaxWidth()) { BackIconButton(onClick = onBack) }
            BrandMark()
            Text(
                stringResource(if (isCodeStep) R.string.phone_code_title else R.string.phone_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                if (isCodeStep) stringResource(R.string.phone_code_subtitle, state.phoneNumber.trim()) else stringResource(R.string.phone_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Dimensions.SpaceSm))

            state.error?.let { ErrorBanner(stringResource(it.messageRes())) }

            if (isCodeStep) {
                AppTextField(
                    value = state.code,
                    onValueChange = viewModel::onCodeChange,
                    label = stringResource(R.string.field_verification_code),
                    leadingIcon = Icons.Outlined.Sms,
                    errorMessage = state.codeError?.let { stringResource(it.messageRes()) },
                    enabled = !state.isLoading,
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                )
                LoadingButton(
                    text = stringResource(R.string.action_verify),
                    onClick = viewModel::verifyCode,
                    isLoading = state.isLoading,
                )
                TextButton(
                    onClick = { activity?.let(viewModel::resendCode) },
                    enabled = !state.isLoading && state.resendSecondsLeft == 0,
                ) {
                    Text(
                        if (state.resendSecondsLeft > 0) {
                            stringResource(R.string.action_resend_in, state.resendSecondsLeft)
                        } else {
                            stringResource(R.string.action_resend_code)
                        },
                    )
                }
                TextButton(onClick = viewModel::changeNumber, enabled = !state.isLoading) {
                    Text(stringResource(R.string.action_change_number))
                }
            } else {
                AppTextField(
                    value = state.phoneNumber,
                    onValueChange = viewModel::onPhoneChange,
                    label = stringResource(R.string.field_phone_example),
                    leadingIcon = Icons.Outlined.Phone,
                    errorMessage = state.phoneError?.let { stringResource(it.messageRes()) },
                    enabled = !state.isLoading,
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done,
                )
                LoadingButton(
                    text = stringResource(R.string.action_send_code),
                    onClick = { activity?.let(viewModel::sendCode) },
                    isLoading = state.isLoading,
                )
            }
        }
    }
}
