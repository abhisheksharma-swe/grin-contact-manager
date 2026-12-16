package com.grin.contactmanager.domain.repository

import com.grin.contactmanager.domain.model.DeviceContact

interface DeviceContactRepository {
    /** Requires READ_CONTACTS; throws [SecurityException] without it. Reads locally only. */
    suspend fun readContacts(): List<DeviceContact>
}
