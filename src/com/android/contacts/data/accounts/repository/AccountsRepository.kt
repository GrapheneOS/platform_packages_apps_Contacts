package com.android.contacts.data.accounts.repository

import android.content.IntentFilter
import android.util.Log
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.domain.accounts.mapper.AccountDisplayModelMapper
import com.android.contacts.domain.accounts.mapper.AccountFilterMapper
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.model.AccountTypeManager
import com.android.contacts.model.account.AccountInfo
import com.android.contacts.preference.ContactsPreferences
import com.android.contacts.util.core.BuildBroadcastReceiverFlow
import com.google.common.base.Predicate
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal interface AccountsRepository {
    fun observeAccounts(filter: AccountFilter?): Flow<List<AccountDisplayModel>>

    suspend fun getDefaultAccountLabel(): String?
}

internal class AccountsRepositoryImpl @Inject constructor(
    private val buildBroadcastReceiverFlow: BuildBroadcastReceiverFlow,
    private val accountFilterMapper: AccountFilterMapper,
    private val accountDisplayModelMapper: AccountDisplayModelMapper,
    private val accountTypeManager: AccountTypeManager,
    private val contactsPreferences: ContactsPreferences,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AccountsRepository {

    override fun observeAccounts(filter: AccountFilter?): Flow<List<AccountDisplayModel>> {
        return buildBroadcastReceiverFlow(
            IntentFilter(AccountTypeManager.BROADCAST_ACCOUNTS_CHANGED),
        )
            .map {
                loadAccounts(accountFilterMapper.map(filter))
                    .map(accountDisplayModelMapper::map)
            }
            .flowOn(ioDispatcher)
    }

    override suspend fun getDefaultAccountLabel(): String? {
        return withContext(ioDispatcher) {
            val defaultAccount = contactsPreferences.defaultAccount ?: return@withContext null

            loadAccounts(AccountTypeManager.writableFilter())
                .firstOrNull { it.account == defaultAccount }
                ?.nameLabel
                ?.toString()
        }
    }

    private fun loadAccounts(predicate: Predicate<AccountInfo>): List<AccountInfo> {
        return try {
            accountTypeManager
                .filterAccountsAsync(predicate)
                .get()
                .orEmpty()
        } catch (e: InterruptedException) {
            Log.w(TAG, "Could not load accounts", e)
            emptyList()
        } catch (e: ExecutionException) {
            Log.w(TAG, "Could not load accounts", e)
            emptyList()
        }
    }

    private companion object {
        const val TAG = "AccountsRepository"
    }
}
