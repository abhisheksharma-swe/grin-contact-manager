package com.grin.contactmanager

import com.google.firebase.FirebaseApp
import com.grin.contactmanager.utils.PhoneNormalizer
import java.util.Locale
import android.telephony.TelephonyManager
import com.grin.contactmanager.sync.PushNotifications
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.grin.contactmanager.domain.repository.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class GrinApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var syncScheduler: SyncScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        PhoneNormalizer.defaultRegion = deviceRegion()
        // The worker does nothing while signed out, so scheduling is safe at every start.
        if (FirebaseApp.getApps(this).isNotEmpty()) syncScheduler.schedulePeriodic()
        // Must exist before a push arrives while the app is closed.
        PushNotifications.createChannel(this)
    }

    private fun deviceRegion(): String {
        val telephony = getSystemService(TelephonyManager::class.java)
        return telephony?.simCountryIso.orEmpty()
            .ifBlank { telephony?.networkCountryIso.orEmpty() }
            .ifBlank { Locale.getDefault().country }
            .uppercase(Locale.ROOT)
    }
}
