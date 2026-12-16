package com.grin.contactmanager.presentation.navigation

import android.net.Uri

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val PHONE_LOGIN = "phone_login"
    const val DASHBOARD = "dashboard"
    const val SYNC = "sync"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "profile/edit"
    const val NOTIFICATION_SETTINGS = "profile/notifications"
    const val APP_SETTINGS = "profile/settings"
    const val ABOUT = "profile/about"
    const val PERMISSIONS = "profile/permissions"
    const val HELP = "profile/help"
    const val FAVORITES = "favorites"
    const val RECENT = "recent"
    const val ADMIN_HOME = "admin"

    const val CONTACT_LIST = "contacts"
    const val DEVICE_CONTACTS = "device_contacts"
    const val ADD_CONTACT = "contact_add"
    const val CONTACT_DETAILS = "contact/{contactId}"
    const val EDIT_CONTACT = "contact/{contactId}/edit"

    // Contact ids are phone numbers and can contain '+', so they are URL-encoded into the route.
    fun contactDetails(id: String) = "contact/${Uri.encode(id)}"
    fun editContact(id: String) = "contact/${Uri.encode(id)}/edit"
}
