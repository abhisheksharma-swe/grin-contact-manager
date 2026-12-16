package com.grin.contactmanager.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.grin.contactmanager.domain.model.ContactError

fun Throwable.toContactError(): ContactError = when (this) {
    is ContactError -> this
    is FirebaseNetworkException -> ContactError.Network
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> ContactError.Network
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> ContactError.PermissionDenied
        FirebaseFirestoreException.Code.NOT_FOUND -> ContactError.NotFound
        else -> ContactError.Unknown
    }
    else -> ContactError.Unknown
}
