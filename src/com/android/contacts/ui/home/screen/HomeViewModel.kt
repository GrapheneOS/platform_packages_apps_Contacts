@file:OptIn(ExperimentalCoroutinesApi::class)

package com.android.contacts.ui.home.screen

import android.content.ContentUris
import android.provider.ContactsContract.Contacts
import android.view.KeyCharacterMap
import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.repository.AccountFilterRepository
import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.data.contacts.repository.ProviderStatusRepository
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.accounts.usecase.CanCreateContactInAccount
import com.android.contacts.domain.contacts.model.ContactDataRequirement
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.contacts.model.ContactSelectionFilter
import com.android.contacts.domain.contacts.model.ContactsProviderStatus
import com.android.contacts.domain.contacts.usecase.GetContacts
import com.android.contacts.ui.home.model.HomeRequest
import com.android.contacts.ui.home.screen.delegate.HomeGroupEventsDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSelectionDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSyncDelegate
import com.android.contacts.ui.home.screen.mapper.HomeFilterMapper
import com.android.contacts.ui.home.screen.mapper.HomeUiStateMapper
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeContentState as Content
import com.android.contacts.ui.home.screen.model.HomeEffect as Effect
import com.android.contacts.ui.home.screen.model.HomeUiState as UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal interface HomeScreenModel {
    val effects: Flow<Effect>
    val uiState: StateFlow<UiState>

    fun onAction(action: Action)
    fun onKeyDown(event: KeyEvent): Boolean
}

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    uiStateMapper: HomeUiStateMapper,
    private val filterMapper: HomeFilterMapper,
    private val holder: HomeStateHolder,
    private val syncDelegate: HomeSyncDelegate,
    private val groupEventsDelegate: HomeGroupEventsDelegate,
    private val selectionDelegate: HomeSelectionDelegate,
    private val providerStatusRepository: ProviderStatusRepository,
    private val getContacts: GetContacts,
    private val accountsRepository: AccountsRepository,
    private val canCreateContactInAccount: CanCreateContactInAccount,
    private val accountFilterRepository: AccountFilterRepository,
) : ViewModel(),
    HomeScreenModel {

    override val effects: Flow<Effect> = holder.effects

    private val isScreenStarted = MutableStateFlow(false)
    private var isOpeningSearchFromKey = false

    private val accountFilter: StateFlow<ContactsAccountFilter?> =
        accountFilterRepository.get()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MILLIS),
                initialValue = null,
            )

    private val content: StateFlow<Content> =
        isProviderBusy()
            .flatMapLatest { isBusy ->
                when {
                    isBusy -> flowOf(Content.Loading)
                    else -> loadContent()
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MILLIS),
                initialValue = Content.Loading,
            )

    override val uiState: StateFlow<UiState> =
        combine(
            holder.state,
            accountFilter.filterNotNull(),
            content,
            syncDelegate.syncState,
            uiStateMapper::map,
        )
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    init {
        syncDelegate.bind(
            scope = viewModelScope,
            accountFilter = accountFilter.filterNotNull(),
        )
        groupEventsDelegate.bind(
            scope = viewModelScope,
            isScreenStarted = isScreenStarted,
        )
        selectionDelegate.bind(content)
    }

    private fun loadContent(): Flow<Content> {
        return combine(
            getContacts(),
            accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE),
            onCanCreateContact(),
        ) { contacts, accounts, canCreateContact ->
            Content.Ready(
                contacts = contacts,
                accounts = accounts.orEmpty(),
                canCreateContact = canCreateContact,
            )
        }
    }

    override fun onAction(action: Action) {
        when (action) {
            is Action.RequestReceived -> onRequestReceived(action.request)
            is Action.AccountFilterPicked -> onAccountFilterPicked(action.filter)
            is Action.FilterToggled -> toggleFilter(action.filter)
            is Action.ContactClicked -> onContactClick(action.key)
            Action.ScreenStarted -> onScreenStarted()
            Action.ScreenStopped -> onScreenStopped()
            is Action.Navigation -> onNavigationAction(action)
            is Action.Selection -> selectionDelegate.onAction(action)
            is Action.GroupEvents -> groupEventsDelegate.onAction(action)
            is Action.Sync -> syncDelegate.onAction(action)
        }
    }

    private fun onScreenStarted() {
        isScreenStarted.value = true
        isOpeningSearchFromKey = false
    }

    private fun onScreenStopped() {
        isScreenStarted.value = false
    }

    private fun onNavigationAction(action: Action.Navigation) {
        val effect = when (action) {
            Action.Navigation.AccountsClicked -> Effect.OpenAccountFilter(currentAccountFilter())
            Action.Navigation.CreateClicked -> Effect.CreateContact(currentAccount())
            Action.Navigation.GroupsClicked -> Effect.OpenGroups(currentAccount())
            Action.Navigation.ImportClicked -> Effect.OpenImport
            Action.Navigation.SearchClicked -> Effect.OpenSearch()
            Action.Navigation.SettingsClicked -> Effect.OpenSettings
        }
        holder.send(effect)
    }

    override fun onKeyDown(event: KeyEvent): Boolean {
        val effect = searchEffectForKey(event) ?: return false

        // Keys keep arriving here until search takes focus: only the first one opens it
        if (event.repeatCount == 0 && !isOpeningSearchFromKey) {
            isOpeningSearchFromKey = true
            holder.send(effect)
        }
        return true
    }

    private fun searchEffectForKey(event: KeyEvent): Effect.OpenSearch? = when {
        isKeyInputBlocked() -> null
        event.isSearchShortcut() -> Effect.OpenSearch(requestFocus = true)
        else -> event.typedText()?.let { Effect.OpenSearch(query = it, requestFocus = true) }
    }

    private fun isKeyInputBlocked(): Boolean {
        val content = uiState.value as? UiState.Content ?: return false
        val isDialogVisible = content.deleteConfirmationMessage != null ||
            content.isEnableSyncConfirmationVisible
        return content.isSelecting || isDialogVisible
    }

    private fun KeyEvent.isSearchShortcut(): Boolean {
        return keyCode == KeyEvent.KEYCODE_SEARCH ||
            (keyCode == KeyEvent.KEYCODE_F && isCtrlPressed)
    }

    private fun KeyEvent.typedText(): String? {
        if (isCtrlPressed || isMetaPressed) return null
        return when {
            unicodeChar == 0 -> null
            // Dead keys for accents, combined with the next key typed
            unicodeChar and KeyCharacterMap.COMBINING_ACCENT != 0 -> null
            Character.isWhitespace(unicodeChar) -> null
            else -> String(Character.toChars(unicodeChar))
        }
    }

    private fun onRequestReceived(request: HomeRequest.Internal) {
        when (request) {
            HomeRequest.Internal.ShowAllContacts -> {
                onAccountFilterPicked(ContactsAccountFilter.All)
                holder.update { it.copy(activeFilters = emptySet()) }
            }
            HomeRequest.Internal.ShowContactsWithPhones -> {
                onAccountFilterPicked(ContactsAccountFilter.All)
                holder.update { it.copy(activeFilters = setOf(HomeContactsFilter.PHONE_CONTACTS)) }
            }
            is HomeRequest.Internal.Search -> {
                holder.send(Effect.OpenSearch(request.query))
            }
        }
    }

    private fun onAccountFilterPicked(filter: ContactsAccountFilter) {
        selectionDelegate.clear()
        syncDelegate.cancel()
        viewModelScope.launch { accountFilterRepository.save(filter) }
    }

    private fun toggleFilter(filter: HomeContactsFilter) {
        holder.update { state ->
            val activeFilters = state.activeFilters
            state.copy(
                activeFilters = when (filter) {
                    in activeFilters -> activeFilters - filter
                    else -> activeFilters + filter
                },
            )
        }
    }

    private fun onContactClick(key: ContactItemKey) {
        val isSelectionClick = selectionDelegate.onContactClick(key)
        if (!isSelectionClick && key is ContactItemKey.Local) {
            val contactUri = ContentUris.withAppendedId(Contacts.CONTENT_URI, key.id)
            holder.send(Effect.OpenContact(contactUri))
        }
    }

    private fun isProviderBusy(): Flow<Boolean> {
        return providerStatusRepository.observeStatus()
            .map { it == ContactsProviderStatus.BUSY }
            .distinctUntilChanged()
    }

    private fun getContacts(): Flow<List<ContactItem>?> {
        return combine(onAccount(), onDataTypeRequirements(), ::Pair)
            .flatMapLatest { (account, dataRequirements) ->
                getContacts(
                    filter = ContactSelectionFilter.Contacts(
                        account = account,
                        dataRequirements = dataRequirements,
                    ),
                )
                    .map<_, List<ContactItem>?> { it.contacts }
                    .onStart { emit(null) }
            }
    }

    private fun onAccount(): Flow<AccountModel?> {
        return accountFilter
            .filterNotNull()
            .map { it.account() }
            .distinctUntilChanged()
    }

    private fun onDataTypeRequirements(): Flow<Set<ContactDataRequirement>> {
        return holder.state
            .map { it.activeFilters }
            .distinctUntilChanged()
            .map { filters -> filters.mapTo(mutableSetOf(), filterMapper::map) }
    }

    private fun onCanCreateContact(): Flow<Boolean> {
        return onAccount()
            .map { account -> account?.let { canCreateContactInAccount(it) } ?: true }
            .distinctUntilChanged()
    }

    private fun currentAccountFilter(): ContactsAccountFilter =
        accountFilter.value ?: ContactsAccountFilter.All

    private fun currentAccount(): AccountModel? = currentAccountFilter().account()

    private fun ContactsAccountFilter.account(): AccountModel? {
        return when (this) {
            is ContactsAccountFilter.One -> account
            ContactsAccountFilter.All -> null
        }
    }

    companion object {
        internal const val STATE_TIMEOUT_MILLIS = 5_000L
    }
}
