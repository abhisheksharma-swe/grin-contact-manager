package com.grin.contactmanager.presentation.profile

import android.os.Build
import androidx.compose.runtime.remember
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.presentation.components.grinFieldColors
import com.grin.contactmanager.sync.PushNotifications
import java.text.DateFormat
import java.util.Date
import com.grin.contactmanager.R
import com.grin.contactmanager.presentation.auth.messageRes
import com.grin.contactmanager.presentation.components.AppTextField
import com.grin.contactmanager.presentation.components.BrandMark
import com.grin.contactmanager.presentation.components.ConfirmDialog
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.components.LoadingButton
import com.grin.contactmanager.presentation.components.MenuRow
import com.grin.contactmanager.presentation.settings.SettingsViewModel
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun ProfileScreen(
    onEditProfile: () -> Unit,
    onNotificationSettings: () -> Unit,
    onAppTheme: () -> Unit,
    onPermissions: () -> Unit,
    onAbout: () -> Unit,
    onHelp: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    if (confirmLogout) {
        ConfirmDialog(
            title = stringResource(R.string.logout_title),
            // A guest account cannot be signed back into, so logging out loses its contacts.
            message = stringResource(if (state.session?.isAnonymous == true) R.string.logout_guest_message else R.string.account_sign_out_message),
            confirmLabel = stringResource(R.string.action_logout),
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false },
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding, vertical = 16.dp),
    ) {
        IconBubble(Icons.Filled.Shield)
        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(stringResource(R.string.profile_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))

        ProfileCard(state.profile, isGuest = state.session?.isAnonymous == true)

        MenuSection(R.string.profile_section_account) {
            MenuRow(Icons.Outlined.Person, stringResource(R.string.profile_edit), onEditProfile)
            MenuRow(Icons.Outlined.Security, stringResource(R.string.permissions_title), onPermissions)
        }
        MenuSection(R.string.profile_section_preferences) {
            MenuRow(Icons.Outlined.Notifications, stringResource(R.string.notification_settings), onNotificationSettings)
            MenuRow(Icons.Outlined.Palette, stringResource(R.string.app_theme), onAppTheme)
        }
        MenuSection(R.string.profile_section_support) {
            MenuRow(Icons.Outlined.Info, stringResource(R.string.about_app), onAbout)
            MenuRow(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.help_support), onHelp)
        }
        Spacer(Modifier.height(20.dp))
        GrinCard(Modifier.fillMaxWidth()) {
            MenuRow(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.action_logout), { confirmLogout = true }, danger = true)
        }
    }
}

@Composable
private fun MenuSection(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
    GrinCard(Modifier.fillMaxWidth(), content = content)
}

@Composable
private fun ProfileCard(profile: UserProfile?, isGuest: Boolean) {
    val name = when {
        isGuest -> profile?.name?.ifBlank { null } ?: stringResource(R.string.dashboard_guest)
        else -> profile?.displayName.orEmpty()
    }
    GrinCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ContactAvatar(name, size = 72.dp)
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    (profile?.email ?: profile?.phoneNumber)?.takeIf { it != name }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Text(
                            stringResource(if (isGuest) R.string.account_type_guest else R.string.role_user),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            if (profile != null) {
                val work = listOf(profile.jobTitle, profile.company).filter { it.isNotBlank() }.joinToString(" · ")
                val details = listOf(
                    Icons.Outlined.WorkOutline to work,
                    Icons.Outlined.Phone to profile.contactPhone,
                    Icons.Outlined.LocationOn to profile.city,
                ).filter { it.second.isNotBlank() }
                if (details.isNotEmpty() || profile.bio.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 14.dp))
                    if (profile.bio.isNotBlank()) {
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = if (details.isEmpty()) 0.dp else 10.dp))
                    }
                    details.forEach { (icon, value) -> InfoLine(icon, value) }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun SubScreen(title: Int, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(60.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.height(12.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit, viewModel: ProfileViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }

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

    val enabled = !state.isSaving && state.profile != null

    @Composable
    fun Field(
        field: ProfileField,
        label: Int,
        icon: ImageVector,
        keyboardType: KeyboardType = KeyboardType.Text,
        error: String? = null,
        imeAction: ImeAction = ImeAction.Next,
    ) {
        FieldLabel(label, required = field == ProfileField.NAME)
        AppTextField(
            value = state.value(field),
            onValueChange = { viewModel.onFieldChange(field, it) },
            label = stringResource(label),
            leadingIcon = icon,
            errorMessage = error,
            enabled = enabled,
            keyboardType = keyboardType,
            imeAction = imeAction,
        )
    }

    SubScreen(R.string.profile_edit, leave) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val guest = stringResource(R.string.dashboard_guest)
            ContactAvatar(state.value(ProfileField.NAME).ifBlank { if (state.session?.isAnonymous == true) guest else state.profile?.displayName.orEmpty() }, size = 104.dp)
        }

        SectionTitle(R.string.profile_section_personal)
        Field(ProfileField.NAME, R.string.field_name, Icons.Outlined.Person, error = state.nameError?.let { stringResource(it.messageRes()) })
        Field(ProfileField.PHONE, R.string.field_phone, Icons.Outlined.Phone, KeyboardType.Phone, error = state.phoneError?.let { stringResource(it.messageRes()) })
        Field(ProfileField.CITY, R.string.field_city, Icons.Outlined.LocationOn)
        FieldLabel(R.string.field_bio)
        OutlinedTextField(
            value = state.value(ProfileField.BIO),
            onValueChange = { viewModel.onFieldChange(ProfileField.BIO, it) },
            placeholder = { Text(stringResource(R.string.field_bio_hint)) },
            enabled = enabled,
            minLines = 3,
            maxLines = 5,
            shape = MaterialTheme.shapes.medium,
            colors = grinFieldColors(),
            supportingText = {
                Text(
                    "${state.value(ProfileField.BIO).length}/${ProfileField.BIO.maxLength}",
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        SectionTitle(R.string.profile_section_work)
        Field(ProfileField.JOB_TITLE, R.string.field_job_title, Icons.Outlined.WorkOutline)
        Field(ProfileField.COMPANY, R.string.field_company, Icons.Outlined.Apartment, imeAction = ImeAction.Done)

        state.profile?.let { profile ->
            SectionTitle(R.string.profile_section_signin)
            GrinCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    profile.email?.let { ReadOnlyLine(Icons.Outlined.Email, R.string.field_email, it) }
                    profile.phoneNumber?.let { ReadOnlyLine(Icons.Outlined.Phone, R.string.profile_signin_phone, it) }
                    profile.username?.let { ReadOnlyLine(Icons.Outlined.AlternateEmail, R.string.field_username, it) }
                    ReadOnlyLine(Icons.Outlined.VerifiedUser, R.string.profile_signin_method, stringResource(signInMethodRes(profile.authProvider)))
                    profile.createdAtMillis?.let {
                        ReadOnlyLine(Icons.Outlined.CalendarToday, R.string.profile_member_since, DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)))
                    }
                }
            }
            Text(
                stringResource(R.string.profile_signin_locked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }

        state.error?.let {
            Spacer(Modifier.height(16.dp))
            ErrorBanner(stringResource(it.messageRes()))
        }
        Spacer(Modifier.height(24.dp))
        LoadingButton(stringResource(R.string.action_save_changes), onClick = viewModel::save, isLoading = state.isSaving)
    }
}

private fun signInMethodRes(provider: String): Int = when (provider) {
    "password" -> R.string.signin_method_password
    "google.com" -> R.string.signin_method_google
    "phone" -> R.string.signin_method_phone
    else -> R.string.signin_method_guest
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun FieldLabel(label: Int, required: Boolean = false) {
    Text(
        stringResource(label) + if (required) " *" else "",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp),
    )
}

@Composable
private fun ReadOnlyLine(icon: ImageVector, label: Int, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun NotificationSettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var systemEnabled by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        // Re-read on resume: the user may be coming back from system settings.
        systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    SubScreen(R.string.notification_settings, onBack) {
        if (!systemEnabled) {
            ErrorBanner(stringResource(R.string.notifications_blocked))
            Spacer(Modifier.height(12.dp))
        }
        var testBlocked by rememberSaveable { mutableStateOf(false) }
        GrinCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.notifications_show), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.notifications_show_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.notificationsEnabled, onCheckedChange = viewModel::setNotificationsEnabled)
            }
            Divider()
            MenuRow(Icons.Outlined.Settings, stringResource(R.string.notifications_system), {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                }
                context.startActivity(intent)
            })
            val testTitle = stringResource(R.string.notifications_test_title)
            val testBody = stringResource(R.string.notifications_test_body)
            MenuRow(Icons.Outlined.Notifications, stringResource(R.string.notifications_test), {
                testBlocked = !settings.notificationsEnabled || !PushNotifications.show(context, testTitle, testBody)
            })
        }
        if (testBlocked) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(stringResource(R.string.notifications_test_blocked))
        }
    }
}

@Composable
fun AppSettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SubScreen(R.string.app_theme, onBack) {
        Text(
            stringResource(R.string.theme_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        ThemePicker(selected = settings.themeMode, onSelect = viewModel::setThemeMode)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    SubScreen(R.string.about_app, onBack) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
            BrandMark(size = 96.dp)
            Text(stringResource(R.string.splash_title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 16.dp))
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 20.dp))
        }
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    SubScreen(R.string.help_support, onBack) {
        listOf(
            R.string.help_add_q to R.string.help_add_a,
            R.string.help_import_q to R.string.help_import_a,
            R.string.help_sync_q to R.string.help_sync_a,
            R.string.help_password_q to R.string.help_password_a,
        ).forEach { (question, answer) ->
            GrinCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(question), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(answer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
