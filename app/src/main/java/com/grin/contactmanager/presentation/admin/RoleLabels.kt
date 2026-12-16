package com.grin.contactmanager.presentation.admin

import androidx.annotation.StringRes
import com.grin.contactmanager.R
import com.grin.contactmanager.domain.model.Role

@StringRes
fun Role.labelRes(): Int = when (this) {
    Role.ADMIN -> R.string.role_admin
    Role.USER -> R.string.role_user
}
