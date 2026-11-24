package com.android.contacts.ui.home.screen

import android.view.KeyEvent
import androidx.lifecycle.SavedStateHandle
import com.android.contacts.data.accounts.repository.AccountFilterRepository
import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.data.contacts.repository.ProviderStatusRepository
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.accounts.usecase.CanCreateContactInAccount
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.contacts.model.ContactsProviderStatus
import com.android.contacts.domain.contacts.model.GetContactsForSelectionResult
import com.android.contacts.domain.contacts.usecase.GetContacts
import com.android.contacts.tests.MainDispatcherRule
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.tests.factory.ContactItemFactory
import com.android.contacts.ui.home.screen.delegate.HomeGroupEventsDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSelectionDelegate
import com.android.contacts.ui.home.screen.delegate.HomeSyncDelegate
import com.android.contacts.ui.home.screen.mapper.HomeFilterMapperImpl
import com.android.contacts.ui.home.screen.mapper.HomeUiStateMapper
import com.android.contacts.ui.home.screen.model.HomeContentState
import com.android.contacts.ui.home.screen.model.HomeState
import com.android.contacts.ui.home.screen.model.HomeSyncState
import com.android.contacts.ui.home.screen.model.HomeUiState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal abstract class BaseHomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    protected val holder = HomeStateHolder(SavedStateHandle())
    protected val syncDelegate = mockk<HomeSyncDelegate>(relaxed = true)
    protected val groupEventsDelegate = mockk<HomeGroupEventsDelegate>(relaxed = true)
    protected val selectionDelegate = mockk<HomeSelectionDelegate>(relaxed = true)
    protected val providerStatusRepository = mockk<ProviderStatusRepository>()
    protected val getContacts = mockk<GetContacts>()
    protected val accountsRepository = mockk<AccountsRepository>()
    protected val canCreateContactInAccount = mockk<CanCreateContactInAccount>()
    protected val accountFilterRepository = mockk<AccountFilterRepository>()
    protected val uiStateMapper = RecordingUiStateMapper()

    protected val providerStatus = MutableStateFlow(ContactsProviderStatus.NORMAL)
    protected var accountFilterSource: Flow<ContactsAccountFilter>? = null
    protected val accountFilter =
        MutableStateFlow<ContactsAccountFilter>(ContactsAccountFilter.All)
    protected val contacts = MutableStateFlow(CONTACTS)
    protected val accounts = MutableStateFlow<List<AccountDisplayModel>?>(ACCOUNTS)
    protected val syncState = MutableStateFlow(HomeSyncState())

    @Before
    fun setUpBase() {
        every { providerStatusRepository.observeStatus() } returns providerStatus
        every { accountFilterRepository.get() } answers { accountFilterSource ?: accountFilter }
        coEvery { accountFilterRepository.save(any()) } answers { accountFilter.value = firstArg() }
        every { getContacts(any(), any()) } answers {
            contacts.map { GetContactsForSelectionResult(contacts = it) }
        }
        every { accountsRepository.observeAccounts(any()) } returns accounts
        coEvery { canCreateContactInAccount(any()) } returns true
        every { syncDelegate.syncState } returns syncState
        every { selectionDelegate.onContactClick(any()) } returns false
    }

    protected fun createViewModel(): HomeViewModel {
        return HomeViewModel(
            uiStateMapper = uiStateMapper,
            filterMapper = HomeFilterMapperImpl(),
            holder = holder,
            syncDelegate = syncDelegate,
            groupEventsDelegate = groupEventsDelegate,
            selectionDelegate = selectionDelegate,
            providerStatusRepository = providerStatusRepository,
            getContacts = getContacts,
            accountsRepository = accountsRepository,
            canCreateContactInAccount = canCreateContactInAccount,
            accountFilterRepository = accountFilterRepository,
        )
    }

    protected fun TestScope.loadedViewModel(): HomeViewModel {
        val viewModel = createViewModel()
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        return viewModel
    }

    protected fun keyEvent(
        code: Int,
        char: Int = 0,
        repeat: Int = 0,
        ctrl: Boolean = false,
        meta: Boolean = false,
    ): KeyEvent {
        val event = mockk<KeyEvent>()
        every { event.keyCode } returns code
        every { event.unicodeChar } returns char
        every { event.repeatCount } returns repeat
        every { event.isCtrlPressed } returns ctrl
        every { event.isMetaPressed } returns meta
        return event
    }

    protected class RecordingUiStateMapper : HomeUiStateMapper {
        var lastState: HomeState? = null
            private set
        var lastAccountFilter: ContactsAccountFilter? = null
            private set
        var lastContent: HomeContentState? = null
            private set
        var lastSync: HomeSyncState? = null
            private set

        var mappedContent: HomeUiState.Content = MAPPED_CONTENT

        override fun map(
            state: HomeState,
            accountFilter: ContactsAccountFilter,
            content: HomeContentState,
            sync: HomeSyncState,
        ): HomeUiState {
            lastState = state
            lastAccountFilter = accountFilter
            lastContent = content
            lastSync = sync
            return when (content) {
                is HomeContentState.Loaded -> mappedContent
                HomeContentState.Loading -> HomeUiState.Loading
            }
        }
    }

    protected companion object {
        val ACCOUNT = AccountModelFactory.build(name = "work", type = "com.example")
        val ACCOUNT_FILTER = ContactsAccountFilter.One(ACCOUNT)

        val CONTACT_1 = ContactItemFactory.build(key = ContactItemKey.Local(1L), name = "Ann")
        val CONTACT_2 = ContactItemFactory.build(key = ContactItemKey.Local(2L), name = "Bob")
        val CONTACTS: List<ContactItem> = listOf(CONTACT_1, CONTACT_2)

        val ACCOUNTS = listOf(AccountDisplayModelFactory.build(account = ACCOUNT))

        val DIRECTORY_KEY = ContactItemKey.Directory(
            directoryId = 1L,
            id = 3L,
            lookupKey = "lookup",
        )

        val MAPPED_CONTENT = HomeUiState.Content(isCreateVisible = true)
    }
}
