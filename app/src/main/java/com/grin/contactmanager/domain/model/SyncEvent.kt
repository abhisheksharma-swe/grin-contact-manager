package com.grin.contactmanager.domain.model

data class SyncEvent(
    val id: String,
    val ownerId: String,
    val success: Boolean,
    val count: Int,
    val atMillis: Long,
)

enum class SyncStep { CONNECTING, UPLOADING, DOWNLOADING, SAVING }
