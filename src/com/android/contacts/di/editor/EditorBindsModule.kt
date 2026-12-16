package com.android.contacts.di.editor

import com.android.contacts.data.editor.repository.ContactEditorRepository
import com.android.contacts.data.editor.repository.ContactEditorRepositoryImpl
import com.android.contacts.data.editor.source.ContactEditorLoaderSource
import com.android.contacts.data.editor.source.ContactEditorLoaderSourceImpl
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorArgumentsMapper
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorArgumentsMapperImpl
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorUiStateMapper
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorUiStateMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class EditorBindsModule {

    @Binds
    @Reusable
    abstract fun bindContactEditorRepository(
        impl: ContactEditorRepositoryImpl,
    ): ContactEditorRepository

    @Binds
    @Reusable
    abstract fun bindContactEditorLoaderSource(
        impl: ContactEditorLoaderSourceImpl,
    ): ContactEditorLoaderSource

    @Binds
    @Reusable
    abstract fun bindContactEditorArgumentsMapper(
        impl: ContactEditorArgumentsMapperImpl,
    ): ContactEditorArgumentsMapper

    @Binds
    @Reusable
    abstract fun bindContactEditorUiStateMapper(
        impl: ContactEditorUiStateMapperImpl,
    ): ContactEditorUiStateMapper
}
