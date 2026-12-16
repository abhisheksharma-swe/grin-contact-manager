package com.grin.contactmanager.sync

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.grin.contactmanager.domain.repository.PushTokenRepository
import com.grin.contactmanager.domain.repository.SettingsRepository
import com.grin.contactmanager.domain.repository.SyncScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class GrinMessagingService : FirebaseMessagingService() {

    @Inject lateinit var pushTokens: PushTokenRepository
    @Inject lateinit var scheduler: SyncScheduler
    @Inject lateinit var settings: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        // Does nothing while signed out; the token is registered again at the next sign-in.
        scope.launch { pushTokens.register(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Only the message type is read. Contact data is never carried in a push; the sync fetches it.
        if (message.data["type"] == TYPE_SYNC) scheduler.syncSoon()

        message.notification?.let { showNotification(it.title, it.body) }
    }

    private fun showNotification(title: String?, body: String?) {
        // FCM delivers on a background thread, so a short blocking read is fine here.
        if (!runBlocking { settings.settings.first().notificationsEnabled }) return

        PushNotifications.show(this, title, body)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val TYPE_SYNC = "sync"
    }
}
