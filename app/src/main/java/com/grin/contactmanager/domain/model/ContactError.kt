package com.grin.contactmanager.domain.model

sealed class ContactError : Exception() {
    data object Duplicate : ContactError()
    data object InvalidPhone : ContactError()
    data object NotFound : ContactError()
    data object Network : ContactError()
    data object PermissionDenied : ContactError()
    data object Unknown : ContactError()
}
