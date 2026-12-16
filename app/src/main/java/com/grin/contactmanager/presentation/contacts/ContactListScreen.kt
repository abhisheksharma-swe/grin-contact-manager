package com.grin.contactmanager.presentation.contacts

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.ui.graphics.vector.ImageVector
import com.grin.contactmanager.presentation.components.IconBubble
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSort
import com.grin.contactmanager.presentation.components.ConfirmDialog
import com.grin.contactmanager.presentation.components.ContactAvatar
import com.grin.contactmanager.presentation.components.ErrorBanner
import com.grin.contactmanager.presentation.components.GrinButton
import com.grin.contactmanager.presentation.dashboard.relativeTime
import com.grin.contactmanager.presentation.theme.Dimensions
import com.grin.contactmanager.presentation.theme.GrinColors

enum class ContactScope { ALL, FAVORITES, RECENT }

private const val RECENT_WINDOW_MILLIS = 30L * 24 * 60 * 60 * 1000

fun List<Contact>.inScope(scope: ContactScope, now: Long): List<Contact> = when (scope) {
    ContactScope.ALL -> this
    ContactScope.FAVORITES -> filter { it.favorite }
    ContactScope.RECENT -> filter { now - it.createdAtMillis <= RECENT_WINDOW_MILLIS }.sortedByDescending { it.createdAtMillis }
}

/** Heading a contact is listed under when sorted by name. Anything not starting with a letter goes under "#". */
fun sectionOf(name: String): String {
    val first = name.trim().firstOrNull() ?: return "#"
    return if (first.isLetter()) first.uppercase() else "#"
}

/**
 * The Contacts tab (with All / Favorites / Recent tabs), and, when [fixedScope] is set, the
 * standalone Favorites or Recent Contacts screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    onAddContact: () -> Unit,
    onImportFromPhone: () -> Unit,
    onOpenContact: (Contact) -> Unit,
    onEditContact: (Contact) -> Unit,
    fixedScope: ContactScope? = null,
    onBack: (() -> Unit)? = null,
    viewModel: ContactListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedScope by rememberSaveable { mutableStateOf(ContactScope.ALL) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val scope = fixedScope ?: selectedScope
    val now = remember(state.allContacts) { System.currentTimeMillis() }
    val contactsByScope = remember(state.visibleContacts, now) {
        ContactScope.entries.associateWith { state.visibleContacts.inScope(it, now) }
    }
    val visible = contactsByScope.getValue(scope)
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    val messageText = when (val message = state.message) {
        is ContactMessage.Failed -> stringResource(message.error.messageRes())
        is ContactMessage.Deleted -> stringResource(R.string.contact_deleted, message.name)
        null -> null
    }
    LaunchedEffect(state.message) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            viewModel.messageShown()
        }
    }

    state.pendingDelete?.let { contact ->
        DeleteContactDialog(contact.name, onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            FilterSheet(state.filter, state.sort, viewModel::onFilterChange, viewModel::onSortChange) { showFilters = false }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (fixedScope == null) {
                FloatingActionButton(
                    onClick = onAddContact,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.contact_add)) }
            }
        },
        modifier = Modifier.statusBarsPadding(),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(60.dp)
                    .padding(start = if (onBack != null) 8.dp else Dimensions.ScreenPadding, end = 12.dp),
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back)) }
                }
                Text(
                    stringResource(
                        when (fixedScope) {
                            ContactScope.FAVORITES -> R.string.favorites_title
                            ContactScope.RECENT -> R.string.recent_title
                            else -> R.string.contacts_title
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                if (fixedScope == null) {
                    IconButton(onClick = onImportFromPhone) {
                        Icon(Icons.Filled.FileDownload, contentDescription = stringResource(R.string.device_open), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = Dimensions.ScreenPadding),
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = {
                        Text(
                            stringResource(
                                when (fixedScope) {
                                    ContactScope.FAVORITES -> R.string.favorites_search_hint
                                    ContactScope.RECENT -> R.string.recent_search_hint
                                    else -> R.string.contacts_search_hint
                                },
                            ),
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear))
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
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showFilters = true }) {
                    BadgedBox(badge = { if (state.filter != ContactFilter.ALL || state.sort != ContactSort.NAME) Badge() }) {
                        Icon(Icons.Filled.FilterList, contentDescription = stringResource(R.string.filter_title), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (fixedScope == null) {
                TabRow(
                    selectedTabIndex = selectedScope.ordinal,
                    containerColor = MaterialTheme.colorScheme.background,
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    ContactScope.entries.forEach { tab ->
                        val label = when (tab) {
                            ContactScope.ALL -> R.string.tab_all
                            ContactScope.FAVORITES -> R.string.tab_favorites
                            ContactScope.RECENT -> R.string.tab_recent
                        }
                        Tab(
                            selected = tab == selectedScope,
                            onClick = { selectedScope = tab },
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(stringResource(label, contactsByScope.getValue(tab).size), maxLines = 1) },
                        )
                    }
                }
            }

            if (state.hasActiveSearch && !state.isLoading) {
                Text(
                    pluralStringResource(R.plurals.search_results, visible.size, visible.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimensions.ScreenPadding, vertical = 10.dp),
                )
            }
            state.error?.let { error ->
                Column(Modifier.padding(Dimensions.ScreenPadding)) {
                    ErrorBanner(stringResource(error.messageRes()))
                    TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.action_retry)) }
                }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.error != null -> Unit
                visible.isEmpty() -> when {
                    state.hasActiveSearch -> EmptyState(stringResource(R.string.contacts_no_results_title), stringResource(R.string.contacts_no_results_body))
                    scope == ContactScope.FAVORITES -> EmptyState(stringResource(R.string.favorites_empty_title), stringResource(R.string.favorites_empty_body), icon = Icons.Filled.Star)
                    scope == ContactScope.RECENT -> EmptyState(stringResource(R.string.recent_empty_title), stringResource(R.string.recent_empty_body))
                    else -> EmptyState(stringResource(R.string.contacts_empty_title), stringResource(R.string.contacts_empty_body), actionLabel = stringResource(R.string.contact_add), onAction = onAddContact)
                }
                else -> LazyColumn(contentPadding = PaddingValues(bottom = Dimensions.FabClearance)) {
                    val showSections = scope == ContactScope.ALL && state.sort == ContactSort.NAME && state.query.isBlank()
                    itemsIndexed(visible, key = { _, contact -> contact.id }) { index, contact ->
                        val section = sectionOf(contact.name)
                        if (showSections && (index == 0 || sectionOf(visible[index - 1].name) != section)) {
                            Text(
                                section,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = Dimensions.ScreenPadding, top = 14.dp, bottom = 2.dp),
                            )
                        }
                        ContactRow(
                            contact = contact,
                            scope = scope,
                            onOpen = { onOpenContact(contact) },
                            onCall = { ContactActions.call(context, contact.phoneNumber) },
                            onEdit = { onEditContact(contact) },
                            onFavorite = { viewModel.toggleFavorite(contact) },
                            onDelete = { viewModel.requestDelete(contact) },
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = Dimensions.ScreenPadding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: Contact,
    scope: ContactScope,
    onOpen: () -> Unit,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = Dimensions.ScreenPadding, end = 8.dp, top = 10.dp, bottom = 10.dp),
    ) {
        ContactAvatar(contact.name, size = 48.dp)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(contact.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (contact.favorite && scope != ContactScope.FAVORITES) {
                    Icon(Icons.Filled.Star, contentDescription = stringResource(R.string.favorite_marker), tint = GrinColors.star, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                }
            }
            Text(contact.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            if (scope == ContactScope.RECENT && contact.createdAtMillis > 0) {
                Text(relativeTime(contact.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when (scope) {
            ContactScope.FAVORITES -> IconButton(onClick = onFavorite) {
                Icon(Icons.Filled.Star, contentDescription = stringResource(R.string.favorite_remove), tint = GrinColors.star)
            }
            ContactScope.RECENT -> IconButton(onClick = onCall) {
                Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.contact_call), tint = MaterialTheme.colorScheme.primary)
            }
            ContactScope.ALL -> {
                IconButton(onClick = onCall) {
                    Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.contact_call), tint = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.contact_more), tint = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.contact_edit)) }, onClick = { menuOpen = false; onEdit() })
                        DropdownMenuItem(
                            text = { Text(stringResource(if (contact.favorite) R.string.favorite_remove else R.string.favorite_add)) },
                            onClick = { menuOpen = false; onFavorite() },
                        )
                        DropdownMenuItem(text = { Text(stringResource(R.string.contact_delete), color = MaterialTheme.colorScheme.error) }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    filter: ContactFilter,
    sort: ContactSort,
    onFilterChange: (ContactFilter) -> Unit,
    onSortChange: (ContactSort) -> Unit,
    onDone: () -> Unit,
) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimensions.ScreenPadding)
            .padding(bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(
                onClick = {
                    onFilterChange(ContactFilter.ALL)
                    onSortChange(ContactSort.NAME)
                },
                enabled = filter != ContactFilter.ALL || sort != ContactSort.NAME,
            ) { Text(stringResource(R.string.filter_reset)) }
        }
        Text(stringResource(R.string.filter_show), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 18.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContactFilter.entries.forEach {
                FilterChip(selected = it == filter, onClick = { onFilterChange(it) }, label = { Text(stringResource(it.labelRes())) })
            }
        }
        Text(stringResource(R.string.filter_sort_by), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContactSort.entries.forEach {
                FilterChip(selected = it == sort, onClick = { onSortChange(it) }, label = { Text(stringResource(it.labelRes())) })
            }
        }
        Spacer(Modifier.height(16.dp))
        GrinButton(stringResource(R.string.action_done), onDone, Modifier.fillMaxWidth().height(50.dp))
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Filled.PersonSearch, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpaceSm, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpaceLg),
    ) {
        IconBubble(icon, size = 88.dp)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun DeleteContactDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.contact_delete_title),
        message = stringResource(R.string.contact_delete_message, name),
        confirmLabel = stringResource(R.string.contact_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
