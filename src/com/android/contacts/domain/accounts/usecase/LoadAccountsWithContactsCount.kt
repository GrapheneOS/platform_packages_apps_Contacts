package com.android.contacts.domain.accounts.usecase

import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.data.contacts.model.ContactsCount
import com.android.contacts.data.contacts.repository.ContactsRepository
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.AccountFilter
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal fun interface LoadAccountsWithContactsCount {
    operator fun invoke(
        filter: AccountFilter?,
    ): Flow<ContactsCount<AccountDisplayModel>>
}

internal class LoadAccountsWithContactsCountImpl @Inject constructor(
    private val accountsRepository: AccountsRepository,
    private val contactsRepository: ContactsRepository,
) : LoadAccountsWithContactsCount {

    override operator fun invoke(
        filter: AccountFilter?,
    ): Flow<ContactsCount<AccountDisplayModel>> {
        return combine(
            accountsRepository.observeAccounts(filter),
            contactsRepository.getContactsCount(),
        ) { accounts, counts ->
            ContactsCount(
                all = counts?.all ?: 0,
                byAccount = accounts.orEmpty().associateWith { account ->
                    counts?.byAccount[account.account] ?: 0
                },
            )
        }
    }
}
