package com.grin.contactmanager.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sync
import com.grin.contactmanager.presentation.contacts.ContactScope
import com.grin.contactmanager.presentation.profile.AboutScreen
import com.grin.contactmanager.presentation.profile.AppSettingsScreen
import com.grin.contactmanager.presentation.profile.EditProfileScreen
import com.grin.contactmanager.presentation.profile.HelpScreen
import com.grin.contactmanager.presentation.profile.NotificationSettingsScreen
import com.grin.contactmanager.presentation.profile.ProfileScreen
import com.grin.contactmanager.presentation.sync.SyncScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import com.grin.contactmanager.R
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.grin.contactmanager.presentation.contacts.ContactDetailScreen
import com.grin.contactmanager.presentation.contacts.ContactFormScreen
import com.grin.contactmanager.presentation.contacts.ContactListScreen
import com.grin.contactmanager.presentation.contacts.DeviceContactsScreen
import com.grin.contactmanager.presentation.admin.AdminApp
import com.grin.contactmanager.presentation.profile.PermissionsScreen
import com.grin.contactmanager.presentation.auth.ForgotPasswordScreen
import com.grin.contactmanager.presentation.auth.LoginScreen
import com.grin.contactmanager.presentation.auth.PhoneAuthScreen
import com.grin.contactmanager.presentation.auth.RegisterScreen
import com.grin.contactmanager.presentation.dashboard.DashboardScreen
import com.grin.contactmanager.presentation.dashboard.SplashScreen
import com.grin.contactmanager.domain.model.Role

@Composable
fun AppNavHost(
    sessionViewModel: SessionViewModel = hiltViewModel(),
    navController: NavHostController = rememberNavController(),
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val sessionExpired by sessionViewModel.sessionExpired.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { sessionViewModel.revalidate() }

    // Authentication decides which graph is reachable. Clearing the whole back stack when it flips
    // means a signed-out user cannot go back into protected screens and a signed-in user cannot go
    // back to login. Keyed on the destination so a role change alone does not reset navigation.
    // There is one login for everyone: the role stored on the profile picks the graph.
    val authDestination = when (val current = sessionState) {
        SessionState.Loading -> null
        SessionState.Unauthenticated -> Routes.LOGIN
        is SessionState.Authenticated -> if (current.role == Role.ADMIN) Routes.ADMIN_HOME else Routes.DASHBOARD
    }
    var shownDestination by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(authDestination) {
        val destination = authDestination ?: return@LaunchedEffect
        if (destination == shownDestination) return@LaunchedEffect
        shownDestination = destination
        navController.navigate(destination) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBar = mainTabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    mainTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(Routes.SPLASH) { SplashScreen(onSignOut = sessionViewModel::logout) }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                    onNavigateToForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                    onNavigateToPhone = { navController.navigate(Routes.PHONE_LOGIN) },
                    sessionExpired = sessionExpired,
                )
            }
            composable(Routes.FORGOT_PASSWORD) {
                ForgotPasswordScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.PHONE_LOGIN) {
                PhoneAuthScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    onNavigateToLogin = { navController.popBackStack() },
                    onNavigateToPhone = { navController.navigate(Routes.PHONE_LOGIN) },
                )
            }
            composable(Routes.DASHBOARD) {
                val session = sessionState
                if (session is SessionState.Authenticated) {
                    DashboardScreen(
                        role = session.role,
                        onAddContact = { navController.navigate(Routes.ADD_CONTACT) },
                        onOpenContacts = { navController.navigateToTab(Routes.CONTACT_LIST) },
                        onOpenContact = { navController.navigate(Routes.contactDetails(it)) },
                        onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                        onOpenRecent = { navController.navigate(Routes.RECENT) },
                        onOpenDeviceContacts = { navController.navigate(Routes.DEVICE_CONTACTS) },
                        onOpenSync = { navController.navigateToTab(Routes.SYNC) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                    )
                }
            }
            composable(Routes.CONTACT_LIST) {
                ContactListScreen(
                    onAddContact = { navController.navigate(Routes.ADD_CONTACT) },
                    onImportFromPhone = { navController.navigate(Routes.DEVICE_CONTACTS) },
                    onOpenContact = { navController.navigate(Routes.contactDetails(it.id)) },
                    onEditContact = { navController.navigate(Routes.editContact(it.id)) },
                )
            }
            listOf(Routes.FAVORITES to ContactScope.FAVORITES, Routes.RECENT to ContactScope.RECENT).forEach { (route, scope) ->
                composable(route) {
                    ContactListScreen(
                        onAddContact = { navController.navigate(Routes.ADD_CONTACT) },
                        onImportFromPhone = { navController.navigate(Routes.DEVICE_CONTACTS) },
                        onOpenContact = { navController.navigate(Routes.contactDetails(it.id)) },
                        onEditContact = { navController.navigate(Routes.editContact(it.id)) },
                        fixedScope = scope,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            composable(Routes.DEVICE_CONTACTS) {
                DeviceContactsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADD_CONTACT) {
                ContactFormScreen(onBack = { navController.popBackStack() }, onSaved = { _ -> navController.popBackStack() })
            }
            composable(
                Routes.CONTACT_DETAILS,
                arguments = listOf(navArgument("contactId") { type = NavType.StringType }),
            ) {
                ContactDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editContact(it.id)) },
                )
            }
            composable(
                Routes.EDIT_CONTACT,
                arguments = listOf(navArgument("contactId") { type = NavType.StringType }),
            ) {
                ContactFormScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { idChanged ->
                        // The details screen underneath is bound to the old id, so leave it too.
                        if (idChanged) {
                            navController.popBackStack(Routes.CONTACT_DETAILS, inclusive = true)
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable(Routes.SYNC) { SyncScreen() }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onNotificationSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                    onAppTheme = { navController.navigate(Routes.APP_SETTINGS) },
                    onPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onAbout = { navController.navigate(Routes.ABOUT) },
                    onHelp = { navController.navigate(Routes.HELP) },
                    onLogout = sessionViewModel::logout,
                )
            }
            composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.NOTIFICATION_SETTINGS) { NotificationSettingsScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.APP_SETTINGS) { AppSettingsScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.PERMISSIONS) { PermissionsScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.ABOUT) { AboutScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.HELP) { HelpScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.ADMIN_HOME) {
                RequireAdmin(sessionState) { AdminApp(onLogout = sessionViewModel::logout) }
            }
        }
    }
}

private data class MainTab(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val mainTabs = listOf(
    MainTab(Routes.DASHBOARD, R.string.nav_home, Icons.Outlined.Home),
    MainTab(Routes.CONTACT_LIST, R.string.nav_contacts, Icons.Outlined.Contacts),
    MainTab(Routes.SYNC, R.string.nav_sync, Icons.Outlined.Sync),
    MainTab(Routes.PROFILE, R.string.nav_profile, Icons.Outlined.Person),
)

/** Switches between bottom-bar tabs, keeping one copy of each and restoring its state. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Composes [content] only while the signed-in user is an admin; a demotion also moves them to the
 * user graph. This is a UX guard. The real enforcement is in the Firestore Security Rules.
 */
@Composable
private fun RequireAdmin(sessionState: SessionState, content: @Composable () -> Unit) {
    if ((sessionState as? SessionState.Authenticated)?.role == Role.ADMIN) content()
}
