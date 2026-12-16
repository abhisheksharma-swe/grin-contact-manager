package com.grin.contactmanager.presentation.auth

import android.app.Activity
import android.content.Context
import com.grin.contactmanager.domain.model.AuthSession
import com.grin.contactmanager.domain.model.PhoneCodeResult
import com.grin.contactmanager.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository : AuthRepository {
    val session = MutableStateFlow<AuthSession?>(null)
    var result: Result<Unit> = Result.success(Unit)
    var phoneCodeResult: Result<PhoneCodeResult> = Result.success(PhoneCodeResult.CodeSent("verification-id"))

    val loginCalls = mutableListOf<Pair<String, String>>()
    val resetEmails = mutableListOf<String>()
    val phoneRequests = mutableListOf<Pair<String, Boolean>>()
    val verifiedCodes = mutableListOf<Pair<String, String>>()
    var registerCalls = 0
    var guestCalls = 0
    var googleCalls = 0

    override val authState: Flow<AuthSession?> = session

    override suspend fun register(name: String, username: String, email: String, password: String): Result<Unit> {
        registerCalls++
        return result
    }

    override suspend fun login(identifier: String, password: String): Result<Unit> {
        loginCalls += identifier to password
        return result
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        resetEmails += email
        return result
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<Unit> {
        googleCalls++
        return result
    }

    override suspend fun signInAnonymously(): Result<Unit> {
        guestCalls++
        return result
    }

    override suspend fun sendPhoneCode(phoneNumber: String, activity: Activity, isResend: Boolean): Result<PhoneCodeResult> {
        phoneRequests += phoneNumber to isResend
        return phoneCodeResult
    }

    override suspend fun verifyPhoneCode(verificationId: String, code: String): Result<Unit> {
        verifiedCodes += verificationId to code
        return result
    }

    var sessionCheck = com.grin.contactmanager.domain.model.SessionCheck.VALID
    var validations = 0

    override suspend fun validateSession(): com.grin.contactmanager.domain.model.SessionCheck {
        validations++
        if (sessionCheck == com.grin.contactmanager.domain.model.SessionCheck.ENDED) session.value = null
        return sessionCheck
    }

    var profileChecks = 0

    override suspend fun ensureProfileExists(): Result<Unit> {
        profileChecks++
        return Result.success(Unit)
    }

    override fun logout() {
        session.value = null
    }
}
