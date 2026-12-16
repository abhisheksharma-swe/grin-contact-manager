package com.grin.contactmanager.data.repository

import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import com.grin.contactmanager.data.remote.observeList
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.grin.contactmanager.data.local.ContactDao
import com.grin.contactmanager.data.local.SyncPreferences
import com.grin.contactmanager.data.local.toEntity
import com.grin.contactmanager.data.remote.FirestorePaths
import com.grin.contactmanager.data.remote.toContact
import com.grin.contactmanager.data.remote.toContactError
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.repository.SyncRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.grin.contactmanager.data.remote.toSyncEvent
import com.grin.contactmanager.domain.model.SyncEvent
import com.grin.contactmanager.domain.model.SyncStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val dao: ContactDao,
    private val preferences: SyncPreferences,
    private val uploader: DeviceContactUploader,
) : SyncRepository {

    override val lastSyncMillis: Flow<Long?> = preferences.lastSyncMillis

    override val uploadDeviceContacts: Flow<Boolean> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(preferences.uploadEnabled(uid))
    }

    override suspend fun setUploadDeviceContacts(enabled: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        preferences.setUploadEnabled(uid, enabled)
    }

    override fun observeCached(): Flow<List<Contact>> {
        val uid = auth.currentUser?.uid ?: return emptyFlow()
        return dao.observe(uid).map { rows -> rows.map { it.toDomain() } }
    }

    override fun observeEvents(): Flow<List<SyncEvent>> = flow {
        val uid = auth.currentUser?.uid ?: throw ContactError.PermissionDenied
        val recent = events(uid).orderBy("at", Query.Direction.DESCENDING).limit(EVENT_LIMIT)
        emitAll(recent.observeList({ it.toContactError() }) { it.toSyncEvent() })
    }

    override suspend fun sync(onStep: (SyncStep) -> Unit): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(ContactError.PermissionDenied)
        return try {
            onStep(SyncStep.CONNECTING)
            val query = firestore.collection(FirestorePaths.USERS).document(uid).collection(FirestorePaths.CONTACTS)
            var snapshot = query.get(Source.SERVER).await()
            onStep(SyncStep.UPLOADING)
            val uploaded = uploader.upload(uid, snapshot.documents.mapTo(HashSet()) { it.id })
            onStep(SyncStep.DOWNLOADING)
            if (uploaded > 0) snapshot = query.get(Source.SERVER).await()
            val contacts = snapshot.documents.mapNotNull { it.toContact() }
            onStep(SyncStep.SAVING)
            dao.replaceAll(contacts.map { it.toEntity(uid) })
            preferences.setLastSync(System.currentTimeMillis())
            record(uid, success = true, count = contacts.size)
            Result.success(contacts.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sync failed", e)
            record(uid, success = false, count = 0)
            Result.failure(e.toContactError())
        }
    }

    private fun events(uid: String) =
        firestore.collection(FirestorePaths.USERS).document(uid).collection(FirestorePaths.SYNC_EVENTS)

    /** Not awaited: offline, to write is queued and would otherwise block until the network returns. */
    private fun record(uid: String, success: Boolean, count: Int) {
        events(uid)
            .add(mapOf("ownerId" to uid, "success" to success, "count" to count, "at" to FieldValue.serverTimestamp()))
            .addOnFailureListener { Log.w(TAG, "Could not record sync event", it) }
    }

    private companion object {
        const val TAG = "SyncRepository"
        const val EVENT_LIMIT = 30L
    }
}
