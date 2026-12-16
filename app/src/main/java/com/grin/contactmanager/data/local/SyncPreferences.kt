package com.grin.contactmanager.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncPreferences @Inject constructor(private val store: DataStore<Preferences>) {
    private val lastSyncKey = longPreferencesKey("last_sync_millis")

    val lastSyncMillis: Flow<Long?> = store.data.map { it[lastSyncKey] }

    suspend fun setLastSync(millis: Long) = store.edit { it[lastSyncKey] = millis }

    fun uploadEnabled(uid: String): Flow<Boolean> = store.data.map { it[uploadKey(uid)] ?: false }

    suspend fun setUploadEnabled(uid: String, enabled: Boolean) = store.edit { it[uploadKey(uid)] = enabled }

    suspend fun handledNumbers(uid: String): Set<String> = store.data.first()[handledKey(uid)].orEmpty()

    suspend fun addHandledNumbers(uid: String, numbers: Set<String>) {
        if (numbers.isEmpty()) return
        store.edit { it[handledKey(uid)] = it[handledKey(uid)].orEmpty() + numbers }
    }

    private fun uploadKey(uid: String) = booleanPreferencesKey("upload_device_contacts_$uid")

    private fun handledKey(uid: String) = stringSetPreferencesKey("handled_device_numbers_$uid")

    /** Called on logout. The per-account upload keys stay, or deleted contacts would be uploaded again. */
    suspend fun clear() = store.edit { it.remove(lastSyncKey) }
}
