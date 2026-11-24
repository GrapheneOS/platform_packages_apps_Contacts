package com.android.contacts.di.accounts

import com.android.contacts.data.accounts.mapper.AccountModelMapper
import com.android.contacts.data.accounts.mapper.AccountModelMapperImpl
import com.android.contacts.data.accounts.repository.AccountFilterRepository
import com.android.contacts.data.accounts.repository.AccountFilterRepositoryImpl
import com.android.contacts.data.accounts.repository.AccountSyncRepository
import com.android.contacts.data.accounts.repository.AccountSyncRepositoryImpl
import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.data.accounts.repository.AccountsRepositoryImpl
import com.android.contacts.domain.accounts.mapper.AccountDisplayModelMapper
import com.android.contacts.domain.accounts.mapper.AccountDisplayModelMapperImpl
import com.android.contacts.domain.accounts.mapper.AccountFilterMapper
import com.android.contacts.domain.accounts.mapper.AccountFilterMapperImpl
import com.android.contacts.domain.accounts.mapper.AccountIconDataMapper
import com.android.contacts.domain.accounts.mapper.AccountIconDataMapperImpl
import com.android.contacts.domain.accounts.usecase.CanCreateContactInAccount
import com.android.contacts.domain.accounts.usecase.CanCreateContactInAccountImpl
import com.android.contacts.domain.accounts.usecase.GetDefaultAccount
import com.android.contacts.domain.accounts.usecase.GetDefaultAccountImpl
import com.android.contacts.domain.accounts.usecase.LoadAccountsWithContactsCount
import com.android.contacts.domain.accounts.usecase.LoadAccountsWithContactsCountImpl
import com.android.contacts.domain.accounts.usecase.ShouldPromptForDefaultAccount
import com.android.contacts.domain.accounts.usecase.ShouldPromptForDefaultAccountImpl
import com.android.contacts.ui.interactions.account.filter.screen.mapper.AccountFilterItemMapper
import com.android.contacts.ui.interactions.account.filter.screen.mapper.AccountFilterItemMapperImpl
import dagger.Binds
import dagger.Module
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AccountsBindsModule {

    @Binds
    @Reusable
    abstract fun bindAccountDisplayModelMapper(
        impl: AccountDisplayModelMapperImpl,
    ): AccountDisplayModelMapper

    @Binds
    @Reusable
    abstract fun bindAccountFilterMapper(
        impl: AccountFilterMapperImpl,
    ): AccountFilterMapper

    @Binds
    @Reusable
    abstract fun bindAccountFilterRepository(
        impl: AccountFilterRepositoryImpl,
    ): AccountFilterRepository

    @Binds
    @Reusable
    abstract fun bindAccountsRepository(
        impl: AccountsRepositoryImpl,
    ): AccountsRepository

    @Binds
    @Reusable
    abstract fun bindAccountSyncRepository(
        impl: AccountSyncRepositoryImpl,
    ): AccountSyncRepository

    @Binds
    @Reusable
    abstract fun bindAccountFilterItemMapper(
        impl: AccountFilterItemMapperImpl,
    ): AccountFilterItemMapper

    @Binds
    @Reusable
    abstract fun bindAccountModelMapper(
        impl: AccountModelMapperImpl,
    ): AccountModelMapper

    @Binds
    @Reusable
    abstract fun bindAccountIconDataMapper(
        impl: AccountIconDataMapperImpl,
    ): AccountIconDataMapper

    @Binds
    @Reusable
    abstract fun bindCanCreateContactInAccount(
        impl: CanCreateContactInAccountImpl,
    ): CanCreateContactInAccount

    @Binds
    @Reusable
    abstract fun bindGetDefaultAccount(
        impl: GetDefaultAccountImpl,
    ): GetDefaultAccount

    @Binds
    @Reusable
    abstract fun bindLoadAccountsWithContactCounts(
        impl: LoadAccountsWithContactsCountImpl,
    ): LoadAccountsWithContactsCount

    @Binds
    @Reusable
    abstract fun bindShouldPromptForDefaultAccount(
        impl: ShouldPromptForDefaultAccountImpl,
    ): ShouldPromptForDefaultAccount
}
