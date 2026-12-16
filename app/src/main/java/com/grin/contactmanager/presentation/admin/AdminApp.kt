package com.grin.contactmanager.presentation.admin

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.grin.contactmanager.domain.model.UserProfile
import android.net.Uri
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.Role
import com.grin.contactmanager.presentation.admin.PendingAdminAction.ChangeDisabled
import com.grin.contactmanager.presentation.admin.PendingAdminAction.ChangeRole
import com.grin.contactmanager.presentation.components.ConfirmDialog
import com.grin.contactmanager.presentation.profile.AboutScreen
import com.grin.contactmanager.presentation.profile.EditProfileScreen
import com.grin.contactmanager.presentation.profile.NotificationSettingsScreen

private object AdminRoutes {
    const val HOME = "home"
    const val USERS = "users"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val USER = "user/{uid}"
    const val CONTACTS = "contacts"
    const val CONTACT = "contact/{ownerId}/{contactId}"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val NOTIFICATIONS = "notifications"
    const val ACTIVITY = "activity"
    const val INFO = "info/{kind}"
    const val ABOUT = "about"
}

private data class AdminTab(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val adminTabs = listOf(
    AdminTab(AdminRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
    AdminTab(AdminRoutes.USERS, R.string.nav_users, Icons.Outlined.Groups),
    AdminTab(AdminRoutes.ANALYTICS, R.string.nav_analytics, Icons.Outlined.BarChart),
    AdminTab(AdminRoutes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings),
)

@Composable
fun AdminApp(onLogout: () -> Unit, viewModel: AdminViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var userFilter by rememberSaveable { mutableStateOf(UserFilter.ALL) }
    var contactsOwner by rememberSaveable { mutableStateOf<String?>(null) }
    val openContacts: (String?) -> Unit = { owner ->
        contactsOwner = owner
        nav.navigate(AdminRoutes.CONTACTS)
    }
    val openUser: (UserProfile) -> Unit = { nav.navigate("user/${Uri.encode(it.uid)}") }

    val snackbar = remember { SnackbarHostState() }
    val doneText = state.completed?.let { done ->
        val name = done.user.displayName
        when (done) {
            is ChangeRole -> stringResource(R.string.admin_role_updated, name, stringResource(done.newRole.labelRes()))
            is ChangeDisabled -> stringResource(if (done.disabled) R.string.admin_disabled_done else R.string.admin_enabled_done, name)
        }
    }
    LaunchedEffect(state.completed) {
        if (doneText != null) {
            snackbar.showSnackbar(doneText)
            viewModel.completionShown()
        }
    }

    state.pending?.let { action ->
        val name = action.user.displayName
        val (title, message) = when (action) {
            is ChangeRole -> R.string.users_confirm_title to
                stringResource(R.string.users_confirm_message, name, stringResource(action.newRole.labelRes()))
            is ChangeDisabled -> if (action.disabled) {
                R.string.admin_disable_title to stringResource(R.string.admin_disable_message, name)
            } else {
                R.string.admin_enable_title to stringResource(R.string.admin_enable_message, name)
            }
        }
        // The button says what will happen, and only taking access away is styled as destructive.
        val (confirmLabel, destructive) = when (action) {
            is ChangeRole -> if (action.newRole == Role.ADMIN) R.string.users_make_admin to false else R.string.users_make_user to true
            is ChangeDisabled -> if (action.disabled) R.string.admin_disable_short to true else R.string.admin_enable_short to false
        }
        ConfirmDialog(stringResource(title), message, stringResource(confirmLabel), viewModel::confirm, viewModel::dismiss, destructive)
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = stringResource(R.string.logout_title),
            message = stringResource(if (state.me?.authProvider == "anonymous") R.string.logout_guest_message else R.string.admin_sign_out_message),
            confirmLabel = stringResource(R.string.action_logout),
            onConfirm = {
                confirmSignOut = false
                onLogout()
            },
            onDismiss = { confirmSignOut = false },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            // Above the bottom bar on tabs; above the system navigation buttons elsewhere.
            val onTab = adminTabs.any { it.route == route }
            SnackbarHost(snackbar, if (onTab) Modifier else Modifier.navigationBarsPadding())
        },
        bottomBar = {
            if (adminTabs.any { it.route == route }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    adminTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.toTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label), maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val back: () -> Unit = { nav.popBackStack() }
        NavHost(nav, startDestination = AdminRoutes.HOME, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(AdminRoutes.HOME) {
                AdminDashboardScreen(
                    state, viewModel::retry,
                    onUsers = {
                        userFilter = it
                        nav.toTab(AdminRoutes.USERS)
                    },
                    onContacts = { openContacts(null) },
                    onAnalytics = { nav.toTab(AdminRoutes.ANALYTICS) },
                    onProfile = { nav.navigate(AdminRoutes.PROFILE) },
                )
            }
            composable(AdminRoutes.USERS) {
                UserManagementScreen(state, userFilter, { userFilter = it }, viewModel::retry, onOpenUser = openUser)
            }
            composable(AdminRoutes.ANALYTICS) { AnalyticsScreen(state, viewModel::retry, onOpenUser = openUser) }
            composable(AdminRoutes.SETTINGS) {
                AdminSettingsScreen(
                    onProfile = { nav.navigate(AdminRoutes.PROFILE) },
                    onContacts = { openContacts(null) },
                    onNotifications = { nav.navigate(AdminRoutes.NOTIFICATIONS) },
                    onActivity = { nav.navigate(AdminRoutes.ACTIVITY) },
                    onInfo = { nav.navigate("info/${it.name}") },
                    onAbout = { nav.navigate(AdminRoutes.ABOUT) },
                    onSignOut = { confirmSignOut = true },
                )
            }
            composable(AdminRoutes.USER) { entry ->
                UserDetailsScreen(
                    state, entry.arguments?.getString("uid").orEmpty(), viewModel::retry, back,
                    onViewContacts = { openContacts(it.uid) },
                    onRoleChange = { user, role: Role -> viewModel.requestRoleChange(user, role) },
                    onDisabledChange = viewModel::requestDisabledChange,
                )
            }
            composable(AdminRoutes.CONTACTS) {
                ContactManagementScreen(state, contactsOwner, { contactsOwner = null }, viewModel::retry, back, onOpen = {
                    nav.navigate("contact/${Uri.encode(it.ownerId)}/${Uri.encode(it.id)}")
                })
            }
            composable(AdminRoutes.CONTACT) { entry ->
                AdminContactDetailsScreen(
                    state,
                    entry.arguments?.getString("ownerId").orEmpty(),
                    entry.arguments?.getString("contactId").orEmpty(),
                    viewModel::retry, back,
                )
            }
            composable(AdminRoutes.PROFILE) {
                AdminProfileScreen(
                    state, back,
                    onEdit = { nav.navigate(AdminRoutes.EDIT_PROFILE) },
                    onNotifications = { nav.navigate(AdminRoutes.NOTIFICATIONS) },
                    onActivity = { nav.navigate(AdminRoutes.ACTIVITY) },
                    onAbout = { nav.navigate(AdminRoutes.ABOUT) },
                )
            }
            composable(AdminRoutes.EDIT_PROFILE) { EditProfileScreen(onBack = back) }
            composable(AdminRoutes.NOTIFICATIONS) { NotificationSettingsScreen(onBack = back) }
            composable(AdminRoutes.ACTIVITY) { ActivityLogScreen(state, viewModel::retry, back) }
            composable(AdminRoutes.INFO) { entry ->
                val info = AdminInfo.entries.firstOrNull { it.name == entry.arguments?.getString("kind") } ?: AdminInfo.SECURITY
                AdminInfoScreen(info, state, back)
            }
            composable(AdminRoutes.ABOUT) { AboutScreen(onBack = back) }
        }
    }
}

private fun NavHostController.toTab(route: String) {
    navigate(route) {
        popUpTo(AdminRoutes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
