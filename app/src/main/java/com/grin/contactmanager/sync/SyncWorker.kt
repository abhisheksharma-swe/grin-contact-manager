package com.grin.contactmanager.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.grin.contactmanager.domain.model.ContactError
import com.grin.contactmanager.domain.repository.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncRepository: SyncRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        syncRepository.sync().fold(
            onSuccess = { Result.success() },
            onFailure = { error ->
                when {
                    // Signed out: nothing to sync, and retrying would never help.
                    error == ContactError.PermissionDenied -> Result.success()
                    error == ContactError.Network && runAttemptCount < MAX_ATTEMPTS -> Result.retry()
                    else -> Result.failure()
                }
            },
        )

    companion object {
        const val MAX_ATTEMPTS = 3
    }
}
