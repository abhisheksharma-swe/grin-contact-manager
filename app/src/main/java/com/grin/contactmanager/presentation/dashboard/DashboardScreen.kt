package com.grin.contactmanager.presentation.dashboard

import com.grin.contactmanager.presentation.components.statusBarScrim
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.theme.HeroStatusBar
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.presentation.admin.labelRes
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.MetricCard
import com.grin.contactmanager.presentation.components.WaveBackground
import com.grin.contactmanager.presentation.contacts.messageRes
import com.grin.contactmanager.presentation.profile.ProfileViewModel
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.presentation.theme.GrinColors

@Composable
fun DashboardScreen(
    role: Role,
    onAddContact: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenContact: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenDeviceContacts: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile by profileViewModel.state.collectAsStateWithLifecycle()
    val firstName = profile.firstName

    NotificationPermissionRequest()
    val scroll = rememberScrollState()
    val heroLimit = with(LocalDensity.current) { 120.dp.toPx() }
    val overHero by remember { derivedStateOf { scroll.value < heroLimit } }
    HeroStatusBar(overHero)

    Box(
        Modifier
            .fillMaxSize()
            .statusBarScrim(scroll, overHero)
            .verticalScroll(scroll),
    ) {
        WaveBackground(Modifier.fillMaxWidth().height(230.dp))
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = Dimensions.ScreenPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 18.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (firstName != null) stringResource(R.string.home_hello_name, firstName) else stringResource(R.string.home_hello),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                    Text(
                        stringResource(R.string.home_current_role, stringResource(role.labelRes())),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                ) {
                    Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.notification_settings), tint = Color.White)
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    icon = Icons.Filled.Groups,
                    top = state.total.toString(),
                    bottom = stringResource(R.string.home_total_contacts),
                    onClick = onOpenContacts,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                MetricCard(
                    icon = Icons.Filled.Sync,
                    top = stringResource(R.string.home_last_sync),
                    bottom = state.lastSyncMillis?.let { dateAndTime(it) } ?: stringResource(R.string.home_never),
                    emphasizeTop = false,
                    onClick = onOpenSync,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            Spacer(Modifier.height(14.dp))
            SyncStatusCard(state, onSync = viewModel::syncNow)
            state.error?.let {
                Spacer(Modifier.height(10.dp))
                ErrorBanner(stringResource(it.messageRes()))
            }
            if (state.isOffline) {
                Text(stringResource(R.string.dashboard_offline), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }

            SectionTitle(stringResource(R.string.home_quick_actions))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Filled.AddCircle, stringResource(R.string.contact_add), onAddContact, Modifier.weight(1f))
                QuickAction(Icons.Filled.Favorite, stringResource(R.string.favorites_title), onOpenFavorites, Modifier.weight(1f))
                QuickAction(Icons.Outlined.Schedule, stringResource(R.string.home_recent), onOpenRecent, Modifier.weight(1f))
                QuickAction(Icons.Filled.FileDownload, stringResource(R.string.home_import), onOpenDeviceContacts, Modifier.weight(1f))
            }

            if (state.recent.isNotEmpty()) {
                SectionTitle(stringResource(R.string.home_recently_added))
                GrinCard(Modifier.fillMaxWidth()) {
                    state.recent.forEachIndexed { index, contact ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        RecentContactRow(contact) { onOpenContact(contact.id) }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    stringResource(R.string.home_recent_activity),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenSync) { Text(stringResource(R.string.home_view_all)) }
            }
            if (state.events.isEmpty()) {
                Text(stringResource(R.string.sync_history_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.events.take(3).forEach { SyncEventRow(it) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RecentContactRow(contact: Contact, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        ContactAvatar(contact.name, size = 40.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(contact.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(contact.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
    )
}

@Composable
private fun SyncStatusCard(state: DashboardUiState, onSync: () -> Unit) {
    val (icon, tint, label) = when {
        state.syncFailed -> Triple(Icons.Filled.Error, MaterialTheme.colorScheme.error, R.string.sync_status_failed)
        state.isSyncing -> Triple(Icons.Filled.Sync, MaterialTheme.colorScheme.primary, R.string.sync_status_running)
        state.lastSyncMillis == null -> Triple(Icons.Filled.Sync, MaterialTheme.colorScheme.onSurfaceVariant, R.string.sync_status_never)
        else -> Triple(Icons.Filled.CheckCircle, GrinColors.success, R.string.sync_status_ok)
    }
    GrinCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sync_status), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = tint)
            }
            GrinButton(stringResource(R.string.sync_now), onSync, enabled = !state.isSyncing)
        }
        if (state.isSyncing) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GrinCard(modifier, onClick = onClick) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
fun SyncEventRow(event: SyncEvent, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Icon(
            if (event.success) Icons.Filled.CheckCircle else Icons.Filled.Error,
            contentDescription = null,
            tint = if (event.success) GrinColors.success else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(28.dp),
        )
        Column {
            Text(stringResource(if (event.success) R.string.sync_event_ok else R.string.sync_event_failed), style = MaterialTheme.typography.bodyMedium)
            Text(relativeTime(event.atMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun dateAndTime(millis: Long): String = DateUtils.formatDateTime(
    LocalContext.current,
    millis,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
)

@Composable
fun relativeTime(millis: Long): String {
    val context = LocalContext.current
    return if (DateUtils.isToday(millis)) {
        stringResource(R.string.time_today, DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_TIME))
    } else {
        DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
    }
}

@Composable
private fun NotificationPermissionRequest() {
    // Android 13+ needs a runtime grant before notifications show. Asked once; declining is fine.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (asked) return@LaunchedEffect
        asked = true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
