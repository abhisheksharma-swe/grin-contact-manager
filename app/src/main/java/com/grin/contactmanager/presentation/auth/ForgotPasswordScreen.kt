package com.grin.contactmanager.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.presentation.components.BrandMark
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import com.grin.contactmanager.presentation.components.BackIconButton
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.components.SuccessBanner
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceMd),
        modifier = Modifier
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding, vertical = Dimensions.SpaceSm),
    ) {
        BackIconButton(onClick = onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BrandMark()
            Text(stringResource(R.string.forgot_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.forgot_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(Dimensions.SpaceSm))

        state.error?.let { ErrorBanner(stringResource(it.messageRes())) }
        if (state.isSent) SuccessBanner(stringResource(R.string.forgot_sent))

        AppTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = stringResource(R.string.field_email),
            leadingIcon = Icons.Filled.Email,
            errorMessage = state.emailError?.let { stringResource(it.messageRes()) },
            enabled = !state.isLoading,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
        )
        LoadingButton(
            text = stringResource(R.string.action_send_reset_link),
            onClick = viewModel::submit,
            isLoading = state.isLoading,
        )
    }
}
