@file:OptIn(ExperimentalCoroutinesApi::class)

package com.android.contacts.ui.home.screen.delegate

import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.data.accounts.repository.AccountSyncRepository
import com.android.contacts.data.connectivity.repository.ConnectivityRepository
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.HomeViewModel.Companion.STATE_TIMEOUT_MILLIS
import com.android.contacts.ui.home.screen.model.HomeAction
import com.android.contacts.ui.home.screen.model.HomeEffect
import com.android.contacts.ui.home.screen.model.HomeSyncState
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal interface HomeSyncDelegate {
    val syncState: Flow<HomeSyncState>

    fun bind(
        scope: CoroutineScope,
        accountFilter: Flow<ContactsAccountFilter>,
    )

    fun onAction(action: HomeAction.Sync)

    fun cancel()
}

internal class HomeSyncDelegateImpl @Inject constructor(
    private val holder: HomeStateHolder,
    private val accountSyncRepository: AccountSyncRepository,
    private val connectivityRepository: ConnectivityRepository,
) : HomeSyncDelegate {

    private val isRefreshing = MutableStateFlow(false)
    private var refreshJob: Job? = null

    private val syncTarget = MutableStateFlow<StateFlow<SyncTarget>?>(null)
    private val syncOffState = MutableStateFlow<StateFlow<SyncOff?>?>(null)
    private val isEnableSyncConfirmationVisible = MutableStateFlow(false)

    override val syncState: Flow<HomeSyncState> =
        combine(
            isRefreshing,
            syncTarget.filterNotNull().flatMapLatest { it },
            syncOffState.filterNotNull().flatMapLatest { it },
            isEnableSyncConfirmationVisible,
        ) { isRefreshing, target, syncOff, isConfirmationVisible ->
            HomeSyncState(
                isRefreshing = isRefreshing,
                canRefresh = target.accounts.isNotEmpty(),
                syncOff = syncOff,
                isEnableSyncConfirmationVisible =
                    isConfirmationVisible && syncOff == SyncOff.Global,
            )
        }

    private val syncOff: SyncOff?
        get() = syncOffState.value?.value

    private var boundScope: CoroutineScope? = null

    override fun bind(
        scope: CoroutineScope,
        accountFilter: Flow<ContactsAccountFilter>,
    ) {
        if (boundScope != null) return
        boundScope = scope

        val target = combine(
            accountFilter,
            accountSyncRepository.observeSyncableAccounts(),
        ) { filter, syncableAccounts ->
            when (filter) {
                is ContactsAccountFilter.One -> SyncTarget(
                    accounts = syncableAccounts.filter { it == filter.account },
                    isSingleAccount = true,
                )
                ContactsAccountFilter.All -> SyncTarget(
                    accounts = syncableAccounts,
                    isSingleAccount = false,
                )
            }
        }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MILLIS),
                initialValue = SyncTarget(),
            )
        syncTarget.value = target

        syncOffState.value = target
            .flatMapLatest { accountSyncRepository.observeSyncOff(it.accounts, it.isSingleAccount) }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MILLIS),
                initialValue = null,
            )
    }

    override fun onAction(action: HomeAction.Sync) {
        when (action) {
            HomeAction.Sync.Refreshed -> refresh()
            HomeAction.Sync.EnableSyncClicked -> onSyncOffClick()
            HomeAction.Sync.SyncOffDismissClicked -> dismissSyncOff()
            HomeAction.Sync.EnableSyncConfirmed -> onEnableSyncConfirmed()
            HomeAction.Sync.EnableSyncDismissed -> isEnableSyncConfirmationVisible.value = false
        }
    }

    override fun cancel() {
        refreshJob?.cancel()
        refreshJob = null
        isRefreshing.value = false
    }

    private fun refresh() {
        val scope = boundScope
        val accounts = currentAccounts()
        when {
            scope == null || refreshJob?.isActive == true || accounts.isEmpty() -> Unit
            !connectivityRepository.isNetworkConnected() -> {
                holder.send(HomeEffect.ShowConnectionError)
            }
            else -> refreshJob = launchRefresh(scope, accounts)
        }
    }

    private fun launchRefresh(scope: CoroutineScope, accounts: List<AccountModel>): Job {
        return scope.launch {
            isRefreshing.value = true
            try {
                accountSyncRepository.requestSync(accounts)
                val isSyncing = accountSyncRepository.observeIsSyncing(accounts)
                val hasStarted = withTimeoutOrNull(REFRESH_START_TIMEOUT) {
                    isSyncing.first { it }
                } != null
                if (hasStarted) {
                    withTimeoutOrNull(REFRESH_MAX_DURATION) {
                        isSyncing.first { !it }
                    }
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    private fun onSyncOffClick() {
        when (syncOff) {
            SyncOff.Global -> isEnableSyncConfirmationVisible.value = true
            is SyncOff.Account -> enableSync()
            null -> Unit
        }
    }

    private fun onEnableSyncConfirmed() {
        enableSync()
        isEnableSyncConfirmationVisible.value = false
    }

    private fun enableSync() {
        val scope = boundScope ?: return
        val syncOff = syncOff ?: return
        val accounts = currentAccounts()
        scope.launch {
            when (syncOff) {
                SyncOff.Global ->
                    accountSyncRepository.enableGlobalSync(accounts)
                is SyncOff.Account ->
                    accountSyncRepository.enableAccountSync(syncOff.account)
            }
        }
    }

    private fun dismissSyncOff() {
        val scope = boundScope ?: return
        val syncOff = syncOff ?: return
        scope.launch { accountSyncRepository.dismissSyncOff(syncOff) }
    }

    private fun currentAccounts(): List<AccountModel> {
        return syncTarget.value?.value?.accounts.orEmpty()
    }

    private data class SyncTarget(
        val accounts: List<AccountModel> = emptyList(),
        val isSingleAccount: Boolean = false,
    )

    private companion object {
        val REFRESH_START_TIMEOUT = 3.seconds
        val REFRESH_MAX_DURATION = 10.seconds
    }
}
