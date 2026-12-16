package com.grin.contactmanager.data.remote

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun <T : Any> Query.observeList(
    mapError: (FirebaseFirestoreException) -> Throwable,
    map: (DocumentSnapshot) -> T?,
): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(mapError(error))
        } else {
            trySend(snapshot?.documents.orEmpty().mapNotNull(map))
        }
    }
    awaitClose { registration.remove() }
}

fun <T> DocumentReference.observe(
    mapError: (FirebaseFirestoreException) -> Throwable,
    map: (DocumentSnapshot) -> T?,
): Flow<T?> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(mapError(error))
        } else {
            trySend(snapshot?.let(map))
        }
    }
    awaitClose { registration.remove() }
}
