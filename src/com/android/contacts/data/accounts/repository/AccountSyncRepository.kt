package com.android.contacts.data.accounts.repository

import android.accounts.Account
import android.content.ContentResolver
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.ContactsContract
import androidx.core.content.edit
import com.android.contacts.data.accounts.mapper.AccountModelMapper
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.di.core.PackagePreferences
import com.android.contacts.domain.accounts.model.AccountFilter
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext

internal interface AccountSyncRepository {

    fun observeSyncableAccounts(): Flow<List<AccountModel>>

    suspend fun requestSync(accounts: List<AccountModel>)

    fun observeIsSyncing(accounts: List<AccountModel>): Flow<Boolean>

    fun observeSyncOff(accounts: List<AccountModel>, isSingleAccount: Boolean): Flow<SyncOff?>

    suspend fun enableGlobalSync(accounts: List<AccountModel>)

    suspend fun enableAccountSync(account: AccountModel)

    suspend fun dismissSyncOff(syncOff: SyncOff)
}

internal class AccountSyncRepositoryImpl @Inject constructor(
    @param:PackagePreferences private val preferences: SharedPreferences,
    private val accountsRepository: AccountsRepository,
    private val accountModelMapper: AccountModelMapper,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AccountSyncRepository {

    override fun observeSyncableAccounts(): Flow<List<AccountModel>> {
        return accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE)
            .map { accounts -> accounts.orEmpty().map { it.account }.filter { it.isSyncable() } }
            .flowOn(ioDispatcher)
            .distinctUntilChanged()
    }

    override suspend fun requestSync(accounts: List<AccountModel>) {
        val extras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
        }
        withContext(ioDispatcher) {
            accounts.toAccounts()
                .filterNot { it.isSyncPendingOrActive() }
                .forEach { account ->
                    ContentResolver.requestSync(account, ContactsContract.AUTHORITY, extras)
                }
        }
    }

    override fun observeIsSyncing(accounts: List<AccountModel>): Flow<Boolean> {
        val syncAccounts = accounts.toAccounts()
        return onSyncStatusChanged(SYNC_PENDING_OR_ACTIVE)
            .map {
                withContext(ioDispatcher) {
                    syncAccounts.any { it.isSyncPendingOrActive() }
                }
            }
            .distinctUntilChanged()
    }

    override fun observeSyncOff(
        accounts: List<AccountModel>,
        isSingleAccount: Boolean,
    ): Flow<SyncOff?> {
        if (accounts.isEmpty()) return flowOf(null)
        val account = accounts.singleOrNull()?.takeIf { isSingleAccount }

        return merge(
            onSyncStatusChanged(ContentResolver.SYNC_OBSERVER_TYPE_SETTINGS),
            onPreferencesChanged(),
        )
            .map { withContext(ioDispatcher) { resolveSyncOff(account) } }
            .distinctUntilChanged()
    }

    override suspend fun enableGlobalSync(accounts: List<AccountModel>) {
        withContext(ioDispatcher) {
            ContentResolver.setMasterSyncAutomatically(true)
            accounts.toAccounts().forEach { account ->
                ContentResolver.setSyncAutomatically(account, ContactsContract.AUTHORITY, true)
            }
        }
    }

    override suspend fun enableAccountSync(account: AccountModel) {
        val syncAccount = account.toAccount() ?: return
        withContext(ioDispatcher) {
            ContentResolver.setSyncAutomatically(syncAccount, ContactsContract.AUTHORITY, true)
        }
    }

    override suspend fun dismissSyncOff(syncOff: SyncOff) {
        val key = syncOff.dismissKey() ?: return
        withContext(ioDispatcher) {
            preferences.edit { putInt(key, 1) }
        }
    }

    private fun resolveSyncOff(account: AccountModel?): SyncOff? {
        val accountSyncOff = account?.let { SyncOff.Account(it) }
        val isAccountSyncOn = account?.toAccount()?.let {
            ContentResolver.getSyncAutomatically(it, ContactsContract.AUTHORITY)
        }
        val syncOff = when {
            !ContentResolver.getMasterSyncAutomatically() -> SyncOff.Global
            isAccountSyncOn == false -> accountSyncOff
            else -> null
        }

        if (syncOff != SyncOff.Global) clearDismissal(SyncOff.Global)
        if (syncOff == null) accountSyncOff?.let { clearDismissal(it) }

        return syncOff?.takeUnless { isDismissed(it) }
    }

    private fun isDismissed(syncOff: SyncOff): Boolean {
        val key = syncOff.dismissKey() ?: return false
        return preferences.getInt(key, 0) > 0
    }

    private fun clearDismissal(syncOff: SyncOff) {
        val key = syncOff.dismissKey() ?: return
        if (preferences.contains(key)) {
            preferences.edit { remove(key) }
        }
    }

    private fun SyncOff.dismissKey(): String? {
        return when (this) {
            SyncOff.Global -> KEY_GLOBAL_SYNC_OFF_DISMISSES
            is SyncOff.Account -> account.name?.let { "$it-$KEY_ACCOUNT_SYNC_OFF_DISMISSES" }
        }
    }

    private fun onSyncStatusChanged(mask: Int): Flow<Unit> {
        return callbackFlow {
            val handle = ContentResolver.addStatusChangeListener(mask) { trySend(Unit) }
            trySend(Unit)

            awaitClose { ContentResolver.removeStatusChangeListener(handle) }
        }
            .buffer(Channel.CONFLATED)
    }

    private fun onPreferencesChanged(): Flow<Unit> {
        return callbackFlow {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key?.endsWith(KEY_SYNC_OFF_DISMISSES_SUFFIX) == true) trySend(Unit)
            }
            preferences.registerOnSharedPreferenceChangeListener(listener)

            awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
        }
            .buffer(Channel.CONFLATED)
    }

    private fun List<AccountModel>.toAccounts(): List<Account> {
        return mapNotNull { it.toAccount() }.distinct()
    }

    private fun Account.isSyncPendingOrActive(): Boolean {
        return ContentResolver.isSyncPending(this, ContactsContract.AUTHORITY) ||
            ContentResolver.isSyncActive(this, ContactsContract.AUTHORITY)
    }

    private fun AccountModel.isSyncable(): Boolean {
        val account = toAccount() ?: return false
        return ContentResolver.getIsSyncable(account, ContactsContract.AUTHORITY) > 0
    }

    private fun AccountModel.toAccount(): Account? {
        return accountModelMapper.map(this).accountOrNull
    }

    private companion object {
        const val SYNC_PENDING_OR_ACTIVE =
            ContentResolver.SYNC_OBSERVER_TYPE_PENDING or ContentResolver.SYNC_OBSERVER_TYPE_ACTIVE

        const val KEY_SYNC_OFF_DISMISSES_SUFFIX = "sync-off"
        const val KEY_GLOBAL_SYNC_OFF_DISMISSES = "num-of-dismisses-auto-sync-off"
        const val KEY_ACCOUNT_SYNC_OFF_DISMISSES = "num-of-dismisses-account-sync-off"
    }
}
