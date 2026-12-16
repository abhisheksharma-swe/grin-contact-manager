package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.presentation.components.statusBarScrim
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import com.grin.contactmanager.presentation.theme.HeroStatusBar
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.SoftButton
import com.grin.contactmanager.presentation.components.WaveBackground
import com.grin.contactmanager.presentation.theme.Dimensions

@Composable
fun ContactDetailScreen(
    onBack: () -> Unit,
    onEdit: (Contact) -> Unit,
    viewModel: ContactDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val contact = state.contact
    val context = LocalContext.current
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    val scroll = rememberScrollState()
    val heroLimit = with(LocalDensity.current) { 120.dp.toPx() }
    val overHero by remember { derivedStateOf { scroll.value < heroLimit } }
    HeroStatusBar(overHero)

    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onBack() }
    if (state.showDeleteConfirmation) {
        DeleteContactDialog(contact?.name.orEmpty(), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarScrim(scroll, overHero)
            .verticalScroll(scroll),
    ) {
        WaveBackground(Modifier.fillMaxWidth().height(200.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = Dimensions.ScreenPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (contact != null) {
                    IconButton(onClick = { onEdit(contact) }, enabled = !state.isDeleting) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.contact_edit), tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, enabled = !state.isDeleting) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.contact_more), tint = Color.White)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.contact_edit)) }, onClick = { menuOpen = false; onEdit(contact) })
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.contact_delete), color = MaterialTheme.colorScheme.error) },
                                onClick = { menuOpen = false; viewModel.requestDelete() },
                            )
                        }
                    }
                }
            }

            when {
                state.isLoading -> {
                    Spacer(Modifier.height(200.dp))
                    CircularProgressIndicator()
                }
                state.isNotFound || contact == null -> {
                    Spacer(Modifier.height(160.dp))
                    ErrorBanner(stringResource(state.error?.messageRes() ?: R.string.contact_error_not_found))
                }
                else -> {
                    Spacer(Modifier.height(64.dp))
                    ContactAvatar(
                        contact.name,
                        size = 112.dp,
                        modifier = Modifier
                            .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .background(MaterialTheme.colorScheme.background, CircleShape),
                    )
                    Text(
                        contact.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        stringResource(if (contact.source == ContactSource.DEVICE) R.string.contact_source_device else R.string.contact_source_manual),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 20.dp),
                    ) {
                        ActionTile(Icons.Filled.Call, stringResource(R.string.contact_call), Modifier.weight(1f)) {
                            ContactActions.call(context, contact.phoneNumber)
                        }
                        ActionTile(Icons.Filled.Sms, stringResource(R.string.contact_message), Modifier.weight(1f)) {
                            ContactActions.message(context, contact.phoneNumber)
                        }
                        ActionTile(Icons.Filled.Email, stringResource(R.string.field_email), Modifier.weight(1f), enabled = contact.email != null) {
                            contact.email?.let { ContactActions.email(context, it) }
                        }
                    }

                    Text(
                        stringResource(R.string.contact_details_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp, bottom = 10.dp),
                    )
                    GrinCard(Modifier.fillMaxWidth()) {
                        DetailRow(Icons.Outlined.Phone, contact.phoneNumber, stringResource(R.string.field_phone), onCopy = { copyToClipboard(context, contact.phoneNumber) })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailRow(Icons.Outlined.Email, contact.email ?: stringResource(R.string.contact_no_email), stringResource(R.string.field_email), onCopy = contact.email?.let { email -> { copyToClipboard(context, email) } })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailRow(Icons.Outlined.CalendarToday, stringResource(R.string.contact_added_on), formatDate(contact.createdAtMillis))
                    }

                    state.error?.let {
                        Spacer(Modifier.height(12.dp))
                        ErrorBanner(stringResource(it.messageRes()))
                    }
                    Spacer(Modifier.height(20.dp))
                    SoftButton(
                        text = stringResource(if (contact.favorite) R.string.favorite_remove else R.string.favorite_add),
                        onClick = viewModel::toggleFavorite,
                        icon = if (contact.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        enabled = !state.isDeleting,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    SoftButton(
                        text = stringResource(R.string.contact_delete_action),
                        onClick = viewModel::requestDelete,
                        icon = Icons.Filled.Delete,
                        danger = true,
                        enabled = !state.isDeleting,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    GrinCard(modifier, onClick = if (enabled) onClick else null) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, primary: String, secondary: String, onCopy: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onCopy != null) Modifier.clickable(onClick = onCopy) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(primary, style = MaterialTheme.typography.bodyLarge)
            Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onCopy != null) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.action_copy), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

private fun copyToClipboard(context: Context, value: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(null, value))
    // Android 13 and later show their own confirmation.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
}

@Composable
internal fun formatDate(millis: Long?): String {
    if (millis == null || millis == 0L) return "—"
    return DateUtils.formatDateTime(
        LocalContext.current,
        millis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_ABBREV_MONTH,
    )
}
