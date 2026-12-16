package com.grin.contactmanager.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.grin.contactmanager.data.remote.toContactError
import com.grin.contactmanager.domain.model.ContactError
import org.junit.Assert.assertEquals
import org.junit.Test

class ContactErrorMapperTest {
    private fun firestore(code: Code) = FirebaseFirestoreException("x", code)

    @Test fun `unavailable and network failures are Network`() {
        assertEquals(ContactError.Network, firestore(Code.UNAVAILABLE).toContactError())
        assertEquals(ContactError.Network, FirebaseNetworkException("x").toContactError())
    }

    @Test fun `rule denial is PermissionDenied`() = assertEquals(ContactError.PermissionDenied, firestore(Code.PERMISSION_DENIED).toContactError())

    @Test fun `missing document is NotFound`() = assertEquals(ContactError.NotFound, firestore(Code.NOT_FOUND).toContactError())

    @Test fun `anything else is Unknown`() {
        assertEquals(ContactError.Unknown, firestore(Code.INTERNAL).toContactError())
        assertEquals(ContactError.Unknown, IllegalStateException().toContactError())
    }

    @Test fun `domain errors pass through`() = assertEquals(ContactError.Duplicate, ContactError.Duplicate.toContactError())
}
