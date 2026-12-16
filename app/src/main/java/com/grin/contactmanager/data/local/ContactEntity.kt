package com.grin.contactmanager.data.local

import androidx.room.Entity
import com.grin.contactmanager.domain.model.Contact
import com.grin.contactmanager.domain.model.ContactSource

@Entity(tableName = "contacts", primaryKeys = ["ownerId", "id"])
data class ContactEntity(
    val ownerId: String,
    val id: String,
    val name: String,
    val phoneNumber: String,
    val email: String?,
    val source: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val favorite: Boolean,
) {
    fun toDomain() = Contact(
        id = id,
        name = name,
        phoneNumber = phoneNumber,
        normalizedPhone = id,
        email = email,
        source = ContactSource.entries.firstOrNull { it.name == source } ?: ContactSource.MANUAL,
        ownerId = ownerId,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        favorite = favorite,
    )
}

fun Contact.toEntity(owner: String) = ContactEntity(owner, id, name, phoneNumber, email, source.name, createdAtMillis, updatedAtMillis, favorite)
