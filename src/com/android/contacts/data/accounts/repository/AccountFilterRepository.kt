package com.android.contacts.data.accounts.repository

import android.content.IntentFilter
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.di.core.MainDispatcher
import com.android.contacts.domain.accounts.mapper.ContactsAccountFilterMapper
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.list.ContactListFilterController
import com.android.contacts.list.ContactListFilterController.ContactListFilterListener
import com.android.contacts.model.AccountTypeManager
import com.android.contacts.util.core.BuildBroadcastReceiverFlow
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal interface AccountFilterRepository {
    fun get(): Flow<ContactsAccountFilter>

    suspend fun save(filter: ContactsAccountFilter)
}

internal class AccountFilterRepositoryImpl @Inject constructor(
    private val controller: ContactListFilterController,
    private val mapper: ContactsAccountFilterMapper,
    private val buildBroadcastReceiverFlow: BuildBroadcastReceiverFlow,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : AccountFilterRepository {

    override fun get(): Flow<ContactsAccountFilter> {
        return callbackFlow {
            val listener = ContactListFilterListener {
                trySend(mapper.map(controller.filter))
            }
            controller.checkFilterValidity(false)
            send(mapper.map(controller.filter))
            controller.addListener(listener)

            launch { recheckValidityOnAccountsChanged() }

            awaitClose { controller.removeListener(listener) }
        }
            .flowOn(mainDispatcher)
            .distinctUntilChanged()
    }

    override suspend fun save(filter: ContactsAccountFilter) {
        val legacyFilter = withContext(ioDispatcher) { mapper.map(filter) }
        withContext(mainDispatcher) {
            controller.setContactListFilter(legacyFilter, true)
        }
    }

    private suspend fun recheckValidityOnAccountsChanged() {
        buildBroadcastReceiverFlow(
            IntentFilter(AccountTypeManager.BROADCAST_ACCOUNTS_CHANGED),
        )
            .drop(1)
            .collect { controller.checkFilterValidity(true) }
    }
}
