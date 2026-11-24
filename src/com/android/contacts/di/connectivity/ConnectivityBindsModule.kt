package com.android.contacts.di.connectivity

import com.android.contacts.data.connectivity.repository.ConnectivityRepository
import com.android.contacts.data.connectivity.repository.ConnectivityRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ConnectivityBindsModule {

    @Binds
    @Reusable
    abstract fun bindConnectivityRepository(
        impl: ConnectivityRepositoryImpl,
    ): ConnectivityRepository
}
