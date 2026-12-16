package com.grin.contactmanager.domain.model

sealed interface PhoneCodeResult {
    data class CodeSent(val verificationId: String) : PhoneCodeResult

    data object SignedIn : PhoneCodeResult
}
