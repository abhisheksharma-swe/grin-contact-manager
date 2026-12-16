package com.grin.contactmanager.data.repository

import android.content.Context
import android.provider.ContactsContract
import com.grin.contactmanager.domain.model.DeviceContact
import com.grin.contactmanager.domain.repository.DeviceContactRepository
import com.grin.contactmanager.utils.PhoneNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeviceContactRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DeviceContactRepository {

    override suspend fun readContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        val result = LinkedHashMap<String, DeviceContact>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val number = cursor.getString(numberIndex)?.trim().orEmpty()
                val key = PhoneNormalizer.normalize(number) ?: continue
                val name = cursor.getString(nameIndex)?.trim().orEmpty().ifEmpty { number }
                result.putIfAbsent(key, DeviceContact(name.take(100), number))
            }
        }
        result.values.toList()
    }
}
