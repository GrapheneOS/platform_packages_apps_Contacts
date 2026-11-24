package com.android.contacts.di.home

import com.android.contacts.ui.home.screen.delegate.HomeGroupEventsDelegate
import com.android.contacts.ui.home.screen.delegate.HomeGroupEventsDelegateImpl
import com.android.contacts.ui.home.screen.delegate.HomeSelectionDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSelectionDelegateImpl
import com.android.contacts.ui.home.screen.delegate.HomeSyncDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSyncDelegateImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class HomeViewModelBindsModule {

    @Binds
    @ViewModelScoped
    abstract fun bindHomeSyncDelegate(
        impl: HomeSyncDelegateImpl,
    ): HomeSyncDelegate

    @Binds
    @ViewModelScoped
    abstract fun bindHomeGroupEventsDelegate(
        impl: HomeGroupEventsDelegateImpl,
    ): HomeGroupEventsDelegate

    @Binds
    @ViewModelScoped
    abstract fun bindHomeSelectionDelegate(
        impl: HomeSelectionDelegateImpl,
    ): HomeSelectionDelegate
}
