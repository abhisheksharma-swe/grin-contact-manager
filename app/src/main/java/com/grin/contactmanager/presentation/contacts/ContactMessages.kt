package com.grin.contactmanager.presentation.contacts

import com.grin.contactmanager.utils.ValidationError
import androidx.annotation.StringRes
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.model.ContactFilter
import com.grin.contactmanager.domain.model.ContactSort

@StringRes
fun ContactError.messageRes(): Int = when (this) {
    ContactError.Duplicate -> R.string.contact_error_duplicate
    ContactError.InvalidPhone -> R.string.validation_contact_phone
    ContactError.NotFound -> R.string.contact_error_not_found
    ContactError.Network -> R.string.error_network
    ContactError.PermissionDenied -> R.string.error_permission_denied
    ContactError.Unknown -> R.string.error_unknown
}

@StringRes
fun ContactFilter.labelRes(): Int = when (this) {
    ContactFilter.ALL -> R.string.filter_all
    ContactFilter.MANUAL -> R.string.filter_manual
    ContactFilter.DEVICE -> R.string.filter_device
    ContactFilter.WITH_EMAIL -> R.string.filter_with_email
}

@StringRes
fun ContactSort.labelRes(): Int = when (this) {
    ContactSort.NAME -> R.string.sort_name
    ContactSort.RECENT -> R.string.sort_recent
}

/** Contact forms accept local numbers, so the sign-in wording about country codes would mislead. */
@StringRes
fun ValidationError.contactPhoneMessageRes(): Int = when (this) {
    ValidationError.Empty -> R.string.validation_required
    else -> R.string.validation_contact_phone
}
