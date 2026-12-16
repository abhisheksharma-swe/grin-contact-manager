package com.grin.contactmanager.di

import com.grin.contactmanager.domain.repository.AdminRepository
import com.grin.contactmanager.data.repository.AdminRepositoryImpl
import com.grin.contactmanager.domain.repository.SettingsRepository
import com.grin.contactmanager.data.repository.SettingsRepositoryImpl
import com.grin.contactmanager.domain.repository.PushTokenRepository
import com.grin.contactmanager.data.repository.PushTokenRepositoryImpl
import com.grin.contactmanager.domain.repository.SyncScheduler
import com.grin.contactmanager.sync.WorkManagerSyncScheduler
import com.grin.contactmanager.domain.repository.SyncRepository
import com.grin.contactmanager.data.repository.SyncRepositoryImpl
import com.grin.contactmanager.data.repository.AuthRepositoryImpl
import com.grin.contactmanager.data.repository.ContactRepositoryImpl
import com.grin.contactmanager.data.repository.UserRepositoryImpl
import com.grin.contactmanager.domain.repository.ContactRepository
import com.grin.contactmanager.domain.repository.AuthRepository
import com.grin.contactmanager.domain.repository.UserRepository
import com.grin.contactmanager.data.repository.DeviceContactRepositoryImpl
import com.grin.contactmanager.domain.repository.DeviceContactRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    @Binds
    abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository

    @Binds
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    @Binds
    abstract fun bindPushTokenRepository(impl: PushTokenRepositoryImpl): PushTokenRepository

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindAdminRepository(impl: AdminRepositoryImpl): AdminRepository

    @Binds
    abstract fun bindDeviceContactRepository(impl: DeviceContactRepositoryImpl): DeviceContactRepository
}
