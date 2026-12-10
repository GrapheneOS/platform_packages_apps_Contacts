package com.android.contacts.di.interactions

import com.android.contacts.ui.interactions.deletion.screen.mapper.ContactDeletionUiStateMapper
import com.android.contacts.ui.interactions.deletion.screen.mapper.ContactDeletionUiStateMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ContactDeletionBindsModule {

    @Binds
    @Reusable
    abstract fun bindContactDeletionUiStateMapper(
        impl: ContactDeletionUiStateMapperImpl,
    ): ContactDeletionUiStateMapper
}
