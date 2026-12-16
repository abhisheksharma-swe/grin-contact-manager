package com.grin.contactmanager.presentation.admin

import com.grin.contactmanager.presentation.components.statusBarScrim
import com.grin.contactmanager.presentation.contacts.formatDate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.InputChip
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import com.grin.contactmanager.presentation.theme.HeroStatusBar
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import com.grin.contactmanager.presentation.contacts.ContactActions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.AdminAction
import com.grin.contactmanager.domain.model.AdminStats
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSource
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.domain.model.UserProfile
import com.grin.contactmanager.presentation.auth.messageRes
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.components.GrinCard
import com.grin.contactmanager.presentation.components.IconBubble
import com.grin.contactmanager.presentation.components.MenuRow
import com.grin.contactmanager.presentation.components.MetricCard
import com.grin.contactmanager.presentation.components.SoftButton
import com.grin.contactmanager.presentation.components.WaveBackground
import com.grin.contactmanager.presentation.contacts.labelRes
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.presentation.theme.GrinColors

private fun ago(millis: Long): String =
    if (millis == 0L) "—" else DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()

@Composable
internal fun AdminPage(
    @StringRes title: Int,
    state: AdminUiState,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
    subtitle: Int? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimensions.ScreenPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp, bottom = 12.dp)) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                if (subtitle != null) {
                    Text(stringResource(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            action()
        }
        state.actionError?.let {
            ErrorBanner(stringResource(it.messageRes()))
            Spacer(Modifier.height(12.dp))
        }
        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> {
                ErrorBanner(stringResource(state.error.messageRes()))
                Text(
                    stringResource(R.string.admin_load_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                GrinButton(stringResource(R.string.action_retry), onRetry)
            }
            else -> content()
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Like [AdminPage], for long lists: rows are composed lazily instead of all at once. */
@Composable
internal fun AdminListPage(
    @StringRes title: Int,
    state: AdminUiState,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
    header: @Composable ColumnScope.() -> Unit,
    rows: LazyListScope.() -> Unit,
) {
    if (state.isLoading || state.error != null) {
        AdminPage(title, state, onRetry, onBack = onBack) {}
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = Dimensions.ScreenPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp, bottom = 12.dp)) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            }
            Text(stringResource(title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
        }
        header()
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), content = rows)
    }
}

@Composable
private fun SectionTitle(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
    )
}

@Composable
private fun EmptyNote(@StringRes text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun MetricRow(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Max).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        first(Modifier.weight(1f).fillMaxHeight())
        second(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun AdminDashboardScreen(state: AdminUiState, onRetry: () -> Unit, onUsers: (UserFilter) -> Unit, onContacts: () -> Unit, onAnalytics: () -> Unit, onProfile: () -> Unit) {
    AdminPage(
        title = R.string.admin_dashboard_title,
        subtitle = R.string.admin_system_overview,
        state = state,
        onRetry = onRetry,
        action = {
            IconButton(onClick = onProfile, modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)) {
                Icon(Icons.Outlined.Person, contentDescription = stringResource(R.string.admin_profile_title), tint = MaterialTheme.colorScheme.primary)
            }
        },
    ) {
        val data = state.data
        val rate = AdminStats.successRate(data.syncEvents)
        val lastSync = data.syncEvents.filter { it.success }.maxOfOrNull { it.atMillis }
        val context = LocalContext.current
        GrinCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            InfoLine(Icons.Outlined.Security, stringResource(R.string.role_admin), stringResource(R.string.admin_current_role))
            InfoLine(
                Icons.Outlined.Sync,
                lastSync?.let { DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH) }
                    ?: stringResource(R.string.admin_never),
                stringResource(R.string.admin_last_sync_label),
            )
        }
        MetricRow(
            { MetricCard(Icons.Filled.Groups, data.users.size.toString(), stringResource(R.string.admin_stat_total), it, onClick = { onUsers(UserFilter.ALL) }) },
            { MetricCard(Icons.Filled.Contacts, data.contacts.size.toString(), stringResource(R.string.home_total_contacts), it, tint = GrinColors.success, onClick = onContacts) },
        )
        MetricRow(
            { MetricCard(Icons.Filled.Sync, rate?.let { r -> stringResource(R.string.percent, r) } ?: "—", stringResource(R.string.admin_stat_sync_success), it, tint = GrinColors.star, onClick = onAnalytics) },
            { MetricCard(Icons.Filled.AdminPanelSettings, data.users.count { u -> u.role == Role.ADMIN }.toString(), stringResource(R.string.admin_stat_admins), it, tint = MaterialTheme.colorScheme.error, onClick = { onUsers(UserFilter.ADMINS) }) },
        )

        SectionTitle(R.string.admin_sync_overview)
        GrinCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp)) {
                StatColumn(data.syncEvents.size.toString(), R.string.admin_sync_runs, Modifier.weight(1f))
                StatColumn(data.syncEvents.count { it.success }.toString(), R.string.admin_sync_succeeded, Modifier.weight(1f))
                StatColumn(data.syncEvents.count { !it.success }.toString(), R.string.admin_sync_failed, Modifier.weight(1f))
            }
        }

        SectionTitle(R.string.admin_recent_registrations)
        val newest = data.users.sortedByDescending { it.createdAtMillis ?: 0L }.take(4)
        if (newest.isEmpty()) EmptyNote(R.string.admin_no_activity)
        newest.forEach {
            ActivityRow(Icons.Filled.PersonAdd, stringResource(R.string.admin_activity_registered), "${it.displayName} · ${ago(it.createdAtMillis ?: 0L)}", inset = 0.dp)
        }

        SectionTitle(R.string.admin_recent_contacts)
        val recentContacts = data.contacts.sortedByDescending { it.updatedAtMillis }.take(4)
        if (recentContacts.isEmpty()) EmptyNote(R.string.admin_no_activity)
        recentContacts.forEach { contact ->
            val owner = data.users.firstOrNull { it.uid == contact.ownerId }?.displayName
            ActivityRow(Icons.Filled.Contacts, contact.name, listOfNotNull(owner, ago(contact.updatedAtMillis)).joinToString(" · "), inset = 0.dp)
        }
    }
}

/** Log entries written before a guest had a display name stored the uid instead. */
private fun AdminUiState.nameFor(stored: String): String =
    data.users.firstOrNull { it.uid == stored }?.displayName ?: stored

private fun AdminAction.presentation(): Pair<ImageVector, Int> = when (this) {
    AdminAction.MADE_ADMIN -> Icons.Outlined.Security to R.string.admin_log_made_admin
    AdminAction.MADE_USER -> Icons.Outlined.Person to R.string.admin_log_made_user
    AdminAction.DISABLED -> Icons.Outlined.Block to R.string.admin_log_disabled
    AdminAction.ENABLED -> Icons.Outlined.CheckCircle to R.string.admin_log_enabled
}

@Composable
private fun StatColumn(value: String, @StringRes label: Int, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActivityRow(icon: ImageVector, title: String, detail: String, inset: Dp = 14.dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 10.dp),
    ) {
        IconBubble(icon)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, @StringRes hint: Int) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(stringResource(hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear)) }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun <T> Chips(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option), maxLines = 1) },
                shape = MaterialTheme.shapes.medium,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun Chip(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Surface(color = color.copy(alpha = 0.12f), contentColor = color, shape = MaterialTheme.shapes.small) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

enum class UserFilter {
    ALL, USERS, ADMINS, DISABLED;

    fun matches(user: UserProfile): Boolean = when (this) {
        ALL -> true
        USERS -> user.role == Role.USER
        ADMINS -> user.role == Role.ADMIN
        DISABLED -> user.disabled
    }

    @StringRes
    fun labelRes(): Int = when (this) {
        ALL -> R.string.admin_filter_all
        USERS -> R.string.admin_filter_users
        ADMINS -> R.string.admin_filter_admins
        DISABLED -> R.string.admin_filter_disabled
    }
}

@Composable
fun UserManagementScreen(
    state: AdminUiState,
    filter: UserFilter,
    onFilterChange: (UserFilter) -> Unit,
    onRetry: () -> Unit,
    onOpenUser: (UserProfile) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    val searched = remember(state.data.users, term) {
        state.data.users
            .filter { user -> term.isEmpty() || listOfNotNull(user.name, user.email, user.username, user.phoneNumber).any { it.contains(term, ignoreCase = true) } }
            .sortedBy { it.displayName.lowercase() }
    }
    val visible = searched.filter(filter::matches)
    val contactCounts = remember(state.data.contacts) { state.data.contacts.groupingBy { it.ownerId }.eachCount() }
    AdminListPage(
        R.string.admin_users_title, state, onRetry,
        header = {
            SearchField(query, { query = it }, R.string.admin_search_users)
            Chips(
                UserFilter.entries, filter,
                label = { option -> stringResource(option.labelRes(), searched.count(option::matches)) },
                onSelect = onFilterChange,
            )
        },
    ) {
        if (visible.isEmpty()) item { EmptyNote(R.string.users_empty) }
        items(visible, key = { it.uid }) { user ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUser(user) }
                    .padding(vertical = 10.dp),
            ) {
                ContactAvatar(user.displayName, size = 46.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(user.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    (user.email ?: user.phoneNumber)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val count = contactCounts[user.uid] ?: 0
                    Text(pluralStringResource(R.plurals.contact_count, count, count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                when {
                    user.disabled -> Chip(stringResource(R.string.admin_status_disabled), MaterialTheme.colorScheme.error)
                    else -> Chip(stringResource(user.role.labelRes()))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun UserDetailsScreen(
    state: AdminUiState,
    uid: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onViewContacts: (UserProfile) -> Unit,
    onRoleChange: (UserProfile, Role) -> Unit,
    onDisabledChange: (UserProfile, Boolean) -> Unit,
) {
    AdminPage(R.string.admin_user_details_title, state, onRetry, onBack = onBack) {
        val user = state.data.users.firstOrNull { it.uid == uid }
        if (user == null) {
            EmptyNote(R.string.users_empty)
            return@AdminPage
        }
        val context = LocalContext.current
        val phone = user.phoneNumber ?: user.contactPhone.ifBlank { null }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            ContactAvatar(
                user.displayName,
                size = 116.dp,
                modifier = Modifier
                    .shadow(14.dp, CircleShape, ambientColor = GrinColors.heroStart.copy(alpha = 0.18f), spotColor = GrinColors.heroStart.copy(alpha = 0.28f))
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .border(4.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape),
            )
            Text(user.displayName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            Chip(stringResource(user.role.labelRes()))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 22.dp)) {
            ActionTile(Icons.Filled.Call, R.string.contact_call, phone != null, Modifier.weight(1f)) { phone?.let { ContactActions.call(context, it) } }
            ActionTile(Icons.AutoMirrored.Filled.Chat, R.string.contact_message, phone != null, Modifier.weight(1f)) { phone?.let { ContactActions.message(context, it) } }
            ActionTile(Icons.Filled.Email, R.string.field_email, user.email != null, Modifier.weight(1f)) { user.email?.let { ContactActions.email(context, it) } }
        }
        GrinCard(Modifier.fillMaxWidth().padding(top = 18.dp)) {
            Column(Modifier.padding(vertical = 6.dp)) {
                DetailLine(Icons.Outlined.Phone, stringResource(R.string.field_phone), phone ?: stringResource(R.string.admin_not_provided))
                DetailLine(Icons.Outlined.Email, stringResource(R.string.field_email), user.email ?: stringResource(R.string.admin_not_provided))
                user.username?.let { DetailLine(Icons.Outlined.AlternateEmail, stringResource(R.string.field_username), it) }
                DetailLine(Icons.Outlined.CalendarToday, stringResource(R.string.admin_joined_on), formatDate(user.createdAtMillis))
                DetailLine(
                    if (user.disabled) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                    stringResource(R.string.admin_account_status),
                    stringResource(if (user.disabled) R.string.admin_status_disabled else R.string.admin_status_active),
                    tint = if (user.disabled) MaterialTheme.colorScheme.error else GrinColors.success,
                )
            }
        }
        val contacts = state.data.contacts.filter { it.ownerId == user.uid }
        val events = state.data.syncEvents.filter { it.ownerId == user.uid }
        GrinCard(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Row(Modifier.padding(vertical = 16.dp, horizontal = 8.dp)) {
                StatColumn(contacts.size.toString(), R.string.admin_managed_contacts, Modifier.weight(1f))
                StatColumn(contacts.count { it.source == ContactSource.DEVICE }.toString(), R.string.admin_imported, Modifier.weight(1f))
                StatColumn(events.size.toString(), R.string.admin_sync_runs, Modifier.weight(1f))
            }
        }
        Text(
            stringResource(R.string.admin_last_sync, events.maxOfOrNull { it.atMillis }?.let(::ago) ?: stringResource(R.string.admin_never)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        Spacer(Modifier.height(20.dp))
        val buttonModifier = Modifier.fillMaxWidth().height(52.dp)
        if (contacts.isNotEmpty()) {
            GrinButton(stringResource(R.string.admin_view_contacts), { onViewContacts(user) }, buttonModifier, icon = Icons.Outlined.Contacts)
            Spacer(Modifier.height(12.dp))
        }
        if (user.uid == state.currentUid) {
            Text(stringResource(R.string.admin_own_account_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        } else {
            val promote = user.role != Role.ADMIN
            SoftButton(
                text = stringResource(if (promote) R.string.users_make_admin else R.string.users_make_user),
                onClick = { onRoleChange(user, if (promote) Role.ADMIN else Role.USER) },
                icon = Icons.Outlined.Security,
                enabled = !state.isUpdating && !(promote && user.disabled),
                modifier = buttonModifier,
            )
            if (promote && user.disabled) {
                Text(stringResource(R.string.admin_enable_first), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(12.dp))
            SoftButton(
                text = stringResource(if (user.disabled) R.string.admin_enable_account else R.string.admin_disable_account),
                onClick = { onDisabledChange(user, !user.disabled) },
                icon = if (user.disabled) Icons.Outlined.CheckCircle else Icons.Outlined.Block,
                danger = !user.disabled,
                enabled = !state.isUpdating,
                modifier = buttonModifier,
            )
        }
    }
}

@Composable
private fun ActionTile(icon: ImageVector, @StringRes label: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    GrinCard(modifier.alpha(if (enabled) 1f else 0.45f), onClick = if (enabled) onClick else null) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun DetailLine(icon: ImageVector, label: String, value: String, tint: Color = MaterialTheme.colorScheme.primary) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        IconBubble(icon, tint = tint, size = 38.dp)
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, primary: String, secondary: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(primary, style = MaterialTheme.typography.bodyLarge)
            Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AnalyticsScreen(state: AdminUiState, onRetry: () -> Unit, onOpenUser: (UserProfile) -> Unit) {
    var days by rememberSaveable { mutableIntStateOf(7) }
    AdminPage(R.string.admin_analytics_title, state, onRetry) {
        Chips(listOf(7, 30, 90), days, label = { stringResource(R.string.admin_days, it) }, onSelect = { days = it })
        val data = state.data
        val now = remember(data, days) { System.currentTimeMillis() }
        val userTimes = data.users.map { it.createdAtMillis ?: 0L }
        val contactTimes = data.contacts.map { it.createdAtMillis }
        ChartCard(R.string.admin_user_growth, AdminStats.cumulative(userTimes, days, now), now - days * DateUtils.DAY_IN_MILLIS, MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        ChartCard(R.string.admin_contact_growth, AdminStats.cumulative(contactTimes, days, now), now - days * DateUtils.DAY_IN_MILLIS, GrinColors.success)
        SectionTitle(R.string.admin_sync_stats)
        val events = data.syncEvents.filter { it.atMillis > now - days * DateUtils.DAY_IN_MILLIS }
        val rate = AdminStats.successRate(events)
        MetricRow(
            { MetricCard(Icons.Filled.PersonAdd, AdminStats.countSince(userTimes, days, now).toString(), stringResource(R.string.admin_new_users), it) },
            { MetricCard(Icons.AutoMirrored.Outlined.TrendingUp, AdminStats.countSince(contactTimes, days, now).toString(), stringResource(R.string.admin_new_contacts), it, tint = GrinColors.success) },
        )
        MetricRow(
            { MetricCard(Icons.Filled.Sync, events.size.toString(), stringResource(R.string.admin_sync_runs), it, tint = GrinColors.star) },
            { MetricCard(Icons.Outlined.CheckCircle, rate?.let { r -> stringResource(R.string.percent, r) } ?: "—", stringResource(R.string.admin_stat_sync_success), it, tint = GrinColors.success) },
        )
        SectionTitle(R.string.admin_top_users)
        val counts = data.contacts.groupingBy { it.ownerId }.eachCount()
        val top = data.users.filter { (counts[it.uid] ?: 0) > 0 }.sortedByDescending { counts[it.uid] }.take(5)
        if (top.isEmpty()) EmptyNote(R.string.admin_no_data)
        top.forEach { user ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onOpenUser(user) }.padding(vertical = 8.dp)) {
                ContactAvatar(user.displayName, size = 40.dp)
                Text(user.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Chip((counts[user.uid] ?: 0).toString())
            }
        }
    }
}

@Composable
private fun ChartCard(@StringRes title: Int, values: List<Int>, startMillis: Long, color: Color) {
    GrinCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text((values.lastOrNull() ?: 0).toString(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
            }
            val max = values.maxOrNull() ?: 0
            if (max == 0) {
                EmptyNote(R.string.admin_no_data)
            } else {
                Canvas(Modifier.fillMaxWidth().height(120.dp).padding(top = 12.dp, bottom = 4.dp)) {
                    val points = values.mapIndexed { i, v ->
                        Offset(size.width * i / (values.size - 1).coerceAtLeast(1), size.height - size.height * v / max)
                    }
                    val line = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val fill = Path().apply {
                        addPath(line)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.02f))))
                    drawPath(line, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    points.forEach { drawCircle(color, radius = 3.5.dp.toPx(), center = it) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val context = LocalContext.current
                    Text(DateUtils.formatDateTime(context, startMillis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_ABBREV_MONTH), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.admin_today), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ContactManagementScreen(
    state: AdminUiState,
    ownerId: String?,
    onClearOwner: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpen: (Contact) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ContactFilter.ALL) }
    val owners = remember(state.data.users) { state.data.users.associateBy { it.uid } }
    val term = query.trim()
    val visible = remember(state.data.contacts, owners, term, filter, ownerId) {
        state.data.contacts.filter { contact ->
            (ownerId == null || contact.ownerId == ownerId) && filter.matches(contact) &&
                (term.isEmpty() || listOfNotNull(contact.name, contact.phoneNumber, contact.email, owners[contact.ownerId]?.displayName).any { it.contains(term, ignoreCase = true) })
        }.sortedBy { it.name.lowercase() }
    }
    AdminListPage(
        R.string.admin_contacts_title, state, onRetry, onBack = onBack,
        header = {
            SearchField(query, { query = it }, R.string.contacts_search_hint)
            Chips(ContactFilter.entries, filter, label = { stringResource(it.labelRes()) }, onSelect = { filter = it })
            if (ownerId != null) {
                InputChip(
                    selected = true,
                    onClick = onClearOwner,
                    label = { Text(stringResource(R.string.admin_owned_by, owners[ownerId]?.displayName ?: ownerId), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear), modifier = Modifier.size(18.dp)) },
                )
            }
            Text(
                stringResource(R.string.admin_contact_count, visible.size, state.data.contacts.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        },
    ) {
        if (visible.isEmpty()) item { EmptyNote(R.string.contacts_no_results_title) }
        // Two users can save the same number, so the key needs the owner as well.
        items(visible, key = { it.ownerId + "/" + it.id }) { contact ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(contact) }
                    .padding(vertical = 10.dp),
            ) {
                ContactAvatar(contact.name, size = 46.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(contact.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(contact.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    owners[contact.ownerId]?.let {
                        Text(stringResource(R.string.admin_owned_by, it.displayName), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun AdminContactDetailsScreen(state: AdminUiState, ownerId: String, contactId: String, onRetry: () -> Unit, onBack: () -> Unit) {
    AdminPage(R.string.contact_details_section, state, onRetry, onBack = onBack) {
        val contact = state.data.contacts.firstOrNull { it.ownerId == ownerId && it.id == contactId }
        if (contact == null) {
            EmptyNote(R.string.contact_error_not_found)
            return@AdminPage
        }
        val owner = state.data.users.firstOrNull { it.uid == ownerId }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            ContactAvatar(contact.name, size = 104.dp)
            Text(contact.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        }
        SectionTitle(R.string.admin_contact_info)
        GrinCard(Modifier.fillMaxWidth()) {
            InfoLine(Icons.Outlined.Phone, contact.phoneNumber, stringResource(R.string.field_phone))
            InfoLine(Icons.Outlined.Email, contact.email ?: stringResource(R.string.contact_no_email), stringResource(R.string.field_email))
            InfoLine(Icons.Outlined.Source, stringResource(if (contact.source == ContactSource.DEVICE) R.string.contact_source_device else R.string.contact_source_manual), stringResource(R.string.field_source))
            InfoLine(Icons.Outlined.CalendarToday, formatDate(contact.createdAtMillis), stringResource(R.string.contact_added_on))
        }
        SectionTitle(R.string.admin_owner)
        GrinCard(Modifier.fillMaxWidth()) {
            InfoLine(Icons.Outlined.Person, owner?.displayName ?: "—", owner?.email ?: owner?.phoneNumber ?: ownerId)
        }
        Text(stringResource(R.string.admin_contacts_read_only), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
fun AdminSettingsScreen(
    onProfile: () -> Unit,
    onContacts: () -> Unit,
    onNotifications: () -> Unit,
    onActivity: () -> Unit,
    onInfo: (AdminInfo) -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit,
) {
    AdminPage(R.string.admin_settings_title, AdminUiState(isLoading = false), onRetry = {}) {
        GrinCard(Modifier.fillMaxWidth()) {
            MenuRow(Icons.Outlined.Person, stringResource(R.string.admin_profile_title), onProfile)
            MenuRow(Icons.Outlined.Contacts, stringResource(R.string.admin_contacts_title), onContacts)
            MenuRow(Icons.Outlined.Notifications, stringResource(R.string.notification_settings), onNotifications)
            MenuRow(Icons.Outlined.History, stringResource(R.string.admin_activity_log), onActivity)
        }
        SectionTitle(R.string.admin_system_section)
        GrinCard(Modifier.fillMaxWidth()) {
            AdminInfo.entries.forEach { info -> MenuRow(info.icon, stringResource(info.title), { onInfo(info) }) }
            MenuRow(Icons.Outlined.Info, stringResource(R.string.about_app), onAbout)
        }
        Spacer(Modifier.height(20.dp))
        SoftButton(
            text = stringResource(R.string.action_sign_out),
            onClick = onSignOut,
            icon = Icons.AutoMirrored.Outlined.Logout,
            danger = true,
            modifier = Modifier.fillMaxWidth().height(50.dp),
        )
    }
}

enum class AdminInfo(val icon: ImageVector, @StringRes val title: Int, @StringRes val body: Int) {
    SECURITY(Icons.Outlined.Security, R.string.admin_info_security, R.string.admin_info_security_body),
    SYNC(Icons.Outlined.Sync, R.string.admin_info_sync, R.string.admin_info_sync_body),
    PUSH(Icons.Outlined.Notifications, R.string.admin_info_push, R.string.admin_info_push_body),
    DATABASE(Icons.Outlined.Storage, R.string.admin_info_database, R.string.admin_info_database_body),
    BACKUP(Icons.Outlined.Backup, R.string.admin_info_backup, R.string.admin_info_backup_body),
}

@Composable
fun AdminInfoScreen(info: AdminInfo, state: AdminUiState, onBack: () -> Unit) {
    // Static descriptions plus, for the database, the live result of the admin queries.
    AdminPage(info.title, AdminUiState(isLoading = false), onRetry = {}, onBack = onBack) {
        if (info == AdminInfo.DATABASE) {
            GrinCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                val status = when {
                    state.isLoading -> R.string.admin_db_checking
                    state.error != null -> R.string.admin_db_error
                    else -> R.string.admin_db_ok
                }
                InfoLine(Icons.Outlined.Storage, stringResource(status), stringResource(R.string.admin_db_status))
            }
        }
        GrinCard(Modifier.fillMaxWidth()) {
            Text(stringResource(info.body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
fun AdminProfileScreen(
    state: AdminUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNotifications: () -> Unit,
    onActivity: () -> Unit,
    onAbout: () -> Unit,
) {
    val scroll = rememberScrollState()
    val heroLimit = with(LocalDensity.current) { 120.dp.toPx() }
    val overHero by remember { derivedStateOf { scroll.value < heroLimit } }
    HeroStatusBar(overHero)
    Box(Modifier.fillMaxSize().statusBarScrim(scroll, overHero).verticalScroll(scroll)) {
        WaveBackground(Modifier.fillMaxWidth().height(200.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.statusBarsPadding().padding(horizontal = Dimensions.ScreenPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Color.White)
                }
                Text(stringResource(R.string.admin_profile_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
            Spacer(Modifier.height(56.dp))
            val me = state.me
            val name = me?.displayName ?: stringResource(R.string.role_admin)
            ContactAvatar(
                name,
                size = 112.dp,
                modifier = Modifier
                    .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                    .background(MaterialTheme.colorScheme.background, CircleShape),
            )
            Text(name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 12.dp))
            me?.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(8.dp))
            Chip(stringResource(R.string.role_admin))
            Spacer(Modifier.height(18.dp))
            MetricRow(
                { MetricCard(Icons.Filled.Groups, state.data.users.size.toString(), stringResource(R.string.admin_managed_users), it) },
                { MetricCard(Icons.Filled.Contacts, state.data.contacts.size.toString(), stringResource(R.string.admin_managed_contacts), it) },
            )
            GrinCard(Modifier.fillMaxWidth()) {
                MenuRow(Icons.Outlined.Person, stringResource(R.string.profile_edit), onEdit)
                MenuRow(Icons.Outlined.Notifications, stringResource(R.string.notification_settings), onNotifications)
                MenuRow(Icons.Outlined.History, stringResource(R.string.admin_activity_log), onActivity)
                MenuRow(Icons.Outlined.Info, stringResource(R.string.about_app), onAbout)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private enum class LogFilter(@StringRes val label: Int, val actions: Set<AdminAction>) {
    ALL(R.string.filter_all, AdminAction.entries.toSet()),
    ROLES(R.string.admin_log_filter_roles, setOf(AdminAction.MADE_ADMIN, AdminAction.MADE_USER)),
    ACCOUNTS(R.string.admin_log_filter_accounts, setOf(AdminAction.DISABLED, AdminAction.ENABLED)),
}

@Composable
fun ActivityLogScreen(state: AdminUiState, onRetry: () -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(LogFilter.ALL) }
    val term = query.trim()
    val visible = state.data.logs.filter { log ->
        log.action in filter.actions &&
            (term.isEmpty() || listOf(state.nameFor(log.actorName), state.nameFor(log.targetName)).any { it.contains(term, ignoreCase = true) })
    }
    AdminListPage(
        R.string.admin_activity_log, state, onRetry, onBack = onBack,
        header = {
            SearchField(query, { query = it }, R.string.admin_log_search)
            Chips(LogFilter.entries, filter, label = { stringResource(it.label) }, onSelect = { filter = it })
        },
    ) {
        if (visible.isEmpty()) {
            item { EmptyNote(if (state.data.logs.isEmpty()) R.string.admin_log_empty else R.string.admin_log_no_results) }
        }
        items(visible) { log ->
            val (icon, text) = log.action.presentation()
            GrinCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                ActivityRow(icon, stringResource(text, state.nameFor(log.actorName), state.nameFor(log.targetName)), ago(log.atMillis))
            }
        }
    }
}
