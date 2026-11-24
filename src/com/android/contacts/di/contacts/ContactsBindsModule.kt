package com.android.contacts.di.contacts

import com.android.contacts.data.contacts.repository.ContactsRepository
import com.android.contacts.data.contacts.repository.ContactsRepositoryImpl
import com.android.contacts.data.contacts.repository.DirectoriesRepository
import com.android.contacts.data.contacts.repository.DirectoriesRepositoryImpl
import com.android.contacts.data.contacts.repository.ProviderStatusRepository
import com.android.contacts.data.contacts.repository.ProviderStatusRepositoryImpl
import com.android.contacts.data.rawcontacts.repository.RawContactsRepository
import com.android.contacts.data.rawcontacts.repository.RawContactsRepositoryImpl
import com.android.contacts.domain.accounts.mapper.ContactsAccountFilterMapper
import com.android.contacts.domain.accounts.mapper.ContactsAccountFilterMapperImpl
import com.android.contacts.domain.contacts.mapper.ContactDirectoryMapper
import com.android.contacts.domain.contacts.mapper.ContactDirectoryMapperImpl
import com.android.contacts.domain.contacts.mapper.ContactItemMapper
import com.android.contacts.domain.contacts.mapper.ContactItemMapperImpl
import com.android.contacts.domain.contacts.mapper.ContactSnippetMapper
import com.android.contacts.domain.contacts.mapper.ContactSnippetMapperImpl
import com.android.contacts.domain.contacts.mapper.RawContactWithAccountMapper
import com.android.contacts.domain.contacts.mapper.RawContactWithAccountMapperImpl
import com.android.contacts.domain.contacts.usecase.GetContact
import com.android.contacts.domain.contacts.usecase.GetContactDeletionInfo
import com.android.contacts.domain.contacts.usecase.GetContactDeletionInfoImpl
import com.android.contacts.domain.contacts.usecase.GetContactImpl
import com.android.contacts.domain.contacts.usecase.GetContacts
import com.android.contacts.domain.contacts.usecase.GetContactsImpl
import com.android.contacts.domain.contacts.usecase.LoadRawContacts
import com.android.contacts.domain.contacts.usecase.LoadRawContactsImpl
import com.android.contacts.domain.contacts.usecase.SearchContacts
import com.android.contacts.domain.contacts.usecase.SearchContactsImpl
import com.android.contacts.domain.contacts.usecase.SearchDirectoryContacts
import com.android.contacts.domain.contacts.usecase.SearchDirectoryContactsImpl
import com.android.contacts.ui.common.mapper.ContactDirectoryNameMapper
import com.android.contacts.ui.common.mapper.ContactDirectoryNameMapperImpl
import com.android.contacts.ui.common.mapper.ContactSectionedListMapper
import com.android.contacts.ui.common.mapper.ContactSectionedListMapperImpl
import com.android.contacts.ui.common.mapper.ContactUiModelMapper
import com.android.contacts.ui.common.mapper.ContactUiModelMapperImpl
import com.android.contacts.ui.editor.springboard.screen.mapper.RawContactUiModelMapper
import com.android.contacts.ui.editor.springboard.screen.mapper.RawContactUiModelMapperImpl
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionEffectMapper
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionEffectMapperImpl
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionFilterMapper
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionFilterMapperImpl
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionModeMapper
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionModeMapperImpl
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionUiStateMapper
import com.android.contacts.ui.selection.screen.mapper.ContactSelectionUiStateMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ContactsBindsModule {

    @Binds
    @Reusable
    abstract fun bindContactUiModelMapper(
        impl: ContactUiModelMapperImpl,
    ): ContactUiModelMapper

    @Binds
    @Reusable
    abstract fun bindContactSectionedListMapper(
        impl: ContactSectionedListMapperImpl,
    ): ContactSectionedListMapper

    @Binds
    @Reusable
    abstract fun bindContactSelectionEffectMapper(
        impl: ContactSelectionEffectMapperImpl,
    ): ContactSelectionEffectMapper

    @Binds
    @Reusable
    abstract fun bindContactSelectionFilterMapper(
        impl: ContactSelectionFilterMapperImpl,
    ): ContactSelectionFilterMapper

    @Binds
    @Reusable
    abstract fun bindContactSelectionModeMapper(
        impl: ContactSelectionModeMapperImpl,
    ): ContactSelectionModeMapper

    @Binds
    @Reusable
    abstract fun bindContactSelectionUiStateMapper(
        impl: ContactSelectionUiStateMapperImpl,
    ): ContactSelectionUiStateMapper

    @Binds
    @Reusable
    abstract fun bindContactsAccountFilterMapper(
        impl: ContactsAccountFilterMapperImpl,
    ): ContactsAccountFilterMapper

    @Binds
    @Reusable
    abstract fun bindContactsRepository(
        impl: ContactsRepositoryImpl,
    ): ContactsRepository

    @Binds
    @Reusable
    abstract fun bindDirectoriesRepository(
        impl: DirectoriesRepositoryImpl,
    ): DirectoriesRepository

    @Binds
    @Reusable
    abstract fun bindRawContactsRepository(
        impl: RawContactsRepositoryImpl,
    ): RawContactsRepository

    @Binds
    @Reusable
    abstract fun bindProviderStatusRepository(
        impl: ProviderStatusRepositoryImpl,
    ): ProviderStatusRepository

    @Binds
    @Reusable
    abstract fun bindGetContact(
        impl: GetContactImpl,
    ): GetContact

    @Binds
    @Reusable
    abstract fun bindGetContactsForSelection(
        impl: GetContactsImpl,
    ): GetContacts

    @Binds
    @Reusable
    abstract fun bindLoadRawContacts(
        impl: LoadRawContactsImpl,
    ): LoadRawContacts

    @Binds
    @Reusable
    abstract fun bindGetContactDeletionInfo(
        impl: GetContactDeletionInfoImpl,
    ): GetContactDeletionInfo

    @Binds
    @Reusable
    abstract fun bindRawContactUiModelMapper(
        impl: RawContactUiModelMapperImpl,
    ): RawContactUiModelMapper

    @Binds
    @Reusable
    abstract fun bindRawContactWithAccountMapper(
        impl: RawContactWithAccountMapperImpl,
    ): RawContactWithAccountMapper

    @Binds
    @Reusable
    abstract fun bindContactItemMapper(
        impl: ContactItemMapperImpl,
    ): ContactItemMapper

    @Binds
    @Reusable
    abstract fun bindContactDirectoryMapper(
        impl: ContactDirectoryMapperImpl,
    ): ContactDirectoryMapper

    @Binds
    @Reusable
    abstract fun bindContactSnippetMapper(
        impl: ContactSnippetMapperImpl,
    ): ContactSnippetMapper

    @Binds
    @Reusable
    abstract fun bindSearchContacts(
        impl: SearchContactsImpl,
    ): SearchContacts

    @Binds
    @Reusable
    abstract fun bindSearchDirectoryContacts(
        impl: SearchDirectoryContactsImpl,
    ): SearchDirectoryContacts

    @Binds
    @Reusable
    abstract fun bindContactDirectoryNameMapper(
        impl: ContactDirectoryNameMapperImpl,
    ): ContactDirectoryNameMapper
}
