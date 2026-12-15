package com.android.contacts.ui.home.screen.mapper

import android.content.res.Resources
import com.android.contacts.R
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.ui.common.mapper.ContactSectionedListMapper
import com.android.contacts.ui.home.screen.model.HomeAccountUiState
import com.android.contacts.ui.home.screen.model.HomeContentState
import com.android.contacts.ui.home.screen.model.HomeState
import com.android.contacts.ui.home.screen.model.HomeSyncState
import com.android.contacts.ui.home.screen.model.HomeUiState
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableSet

internal fun interface HomeUiStateMapper {
    fun map(
        state: HomeState,
        accountFilter: ContactsAccountFilter,
        content: HomeContentState,
        sync: HomeSyncState,
    ): HomeUiState
}

internal class HomeUiStateMapperImpl @Inject constructor(
    private val resources: Resources,
    private val contactSectionedListMapper: ContactSectionedListMapper,
) : HomeUiStateMapper {

    override fun map(
        state: HomeState,
        accountFilter: ContactsAccountFilter,
        content: HomeContentState,
        sync: HomeSyncState,
    ): HomeUiState {
        return when (content) {
            HomeContentState.Loading -> HomeUiState.Loading
            is HomeContentState.Ready -> mapReady(state, accountFilter, content, sync)
        }
    }

    private fun mapReady(
        state: HomeState,
        accountFilter: ContactsAccountFilter,
        content: HomeContentState.Ready,
        sync: HomeSyncState,
    ): HomeUiState.Content {
        val contacts = content.contacts.orEmpty()
        val selectedKeys = state.selectedKeys intersect contacts.mapTo(mutableSetOf()) { it.key }
        val isSelecting = selectedKeys.isNotEmpty()

        return HomeUiState.Content(
            accountState = mapAccountState(accountFilter, content.accounts),
            activeFilters = state.activeFilters.toImmutableSet(),
            contacts = contactSectionedListMapper.map(
                contacts = contacts,
                selectedKeys = selectedKeys,
                showFavorites = true,
            ),
            isContactsLoading = content.contacts == null,
            selectionTitle = when {
                isSelecting -> resources.getQuantityString(
                    R.plurals.contactPickerSelectedTitle,
                    selectedKeys.size,
                    selectedKeys.size,
                )
                else -> null
            },
            isSelecting = isSelecting,
            isSelectAllVisible = isSelecting && selectedKeys.size < contacts.size,
            isLinkVisible = selectedKeys.size > 1,
            isCreateVisible = !isSelecting && content.canCreateContact,
            isImportVisible = content.contacts?.isEmpty() == true && state.activeFilters.isEmpty(),
            deleteConfirmationMessage = when {
                isSelecting && state.deleteConfirmationKeys == selectedKeys ->
                    resources.getString(R.string.batch_delete_confirmation)
                else -> null
            },
            syncOffMessage = when {
                isSelecting -> null
                else -> mapSyncOffMessage(sync.syncOff)
            },
            isEnableSyncConfirmationVisible = sync.isEnableSyncConfirmationVisible,
            isRefreshing = sync.isRefreshing,
            isRefreshEnabled = sync.canRefresh && !isSelecting,
        )
    }

    private fun mapSyncOffMessage(syncOff: SyncOff?): String? {
        return when (syncOff) {
            SyncOff.Global -> resources.getString(R.string.auto_sync_off)
            is SyncOff.Account -> resources.getString(R.string.account_sync_off)
            null -> null
        }
    }

    private fun mapAccountState(
        accountFilter: ContactsAccountFilter,
        accounts: List<AccountDisplayModel>,
    ): HomeAccountUiState {
        return when {
            accounts.size <= 1 -> {
                HomeAccountUiState.OneAccount(
                    account = accounts.singleOrNull()
                        ?: AccountDisplayModel(account = AccountModel.NULL, name = null),
                    isSelectable = false,
                )
            }
            accountFilter is ContactsAccountFilter.One -> {
                accounts.firstOrNull { it.account == accountFilter.account }
                    ?.let { HomeAccountUiState.OneAccount(it) }
                    ?: HomeAccountUiState.AllAccounts
            }
            else -> {
                HomeAccountUiState.AllAccounts
            }
        }
    }
}
