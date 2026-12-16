package com.android.contacts.ui.home.screen

import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.contacts.model.ContactDataRequirement
import com.android.contacts.domain.contacts.model.ContactSelectionFilter
import com.android.contacts.domain.contacts.model.ContactsProviderStatus
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeContentState as Content
import com.android.contacts.ui.home.screen.model.HomeState
import com.android.contacts.ui.home.screen.model.HomeSyncState
import com.android.contacts.ui.home.screen.model.HomeUiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelStateTest : BaseHomeViewModelTest() {

    // Initial state

    @Test
    fun uiState_beforeCollection_isLoading() = runTest {
        val viewModel = createViewModel()

        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun uiState_afterLoading_isTheMappedContent() = runTest {
        val viewModel = loadedViewModel()

        assertEquals(MAPPED_CONTENT, viewModel.uiState.value)
        assertEquals(HomeState(), uiStateMapper.lastState)
        assertEquals(ContactsAccountFilter.All, uiStateMapper.lastAccountFilter)
        assertEquals(HomeSyncState(), uiStateMapper.lastSync)
    }

    @Test
    fun uiState_afterLoading_mapsTheLoadedContent() = runTest {
        loadedViewModel()

        assertEquals(
            Content.Ready(contacts = CONTACTS, accounts = ACCOUNTS, canCreateContact = true),
            uiStateMapper.lastContent,
        )
    }

    @Test
    fun uiState_withoutContacts_mapsEmptyContent() = runTest {
        contacts.value = emptyList()

        loadedViewModel()

        assertEquals(
            Content.Ready(contacts = emptyList(), accounts = ACCOUNTS, canCreateContact = true),
            uiStateMapper.lastContent,
        )
    }

    @Test
    fun uiState_whenAccountsFailToLoad_mapsContentWithoutAccounts() = runTest {
        accounts.value = null

        loadedViewModel()

        assertEquals(
            Content.Ready(contacts = CONTACTS, accounts = emptyList(), canCreateContact = true),
            uiStateMapper.lastContent,
        )
    }

    @Test
    fun uiState_withoutAccountFilter_staysLoading() = runTest {
        accountFilterSource = emptyFlow()

        val viewModel = loadedViewModel()

        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
        assertNull(uiStateMapper.lastState)
    }

    @Test
    fun uiState_loadsDrawerDisplayableAccounts() = runTest {
        loadedViewModel()

        verify { accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE) }
    }

    // Provider status

    @Test
    fun uiState_whileTheProviderIsBusy_isLoading() = runTest {
        providerStatus.value = ContactsProviderStatus.BUSY

        val viewModel = loadedViewModel()

        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
        assertEquals(Content.Loading, uiStateMapper.lastContent)
        verify(exactly = 0) { getContacts(any(), any()) }
    }

    @Test
    fun uiState_whenTheProviderStopsBeingBusy_loadsTheContent() = runTest {
        providerStatus.value = ContactsProviderStatus.BUSY
        val viewModel = loadedViewModel()

        providerStatus.value = ContactsProviderStatus.NORMAL
        advanceUntilIdle()

        assertEquals(MAPPED_CONTENT, viewModel.uiState.value)
    }

    @Test
    fun uiState_whenTheProviderBecomesBusy_isLoadingAgain() = runTest {
        val viewModel = loadedViewModel()

        providerStatus.value = ContactsProviderStatus.BUSY
        advanceUntilIdle()

        assertEquals(HomeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun uiState_withAnEmptyProvider_loadsTheContent() = runTest {
        providerStatus.value = ContactsProviderStatus.EMPTY

        val viewModel = loadedViewModel()

        assertEquals(MAPPED_CONTENT, viewModel.uiState.value)
    }

    // Contacts query

    @Test
    fun uiState_withAllAccounts_queriesEveryContact() = runTest {
        loadedViewModel()

        verify {
            getContacts(
                ContactSelectionFilter.Contacts(account = null, dataRequirements = emptySet()),
                any(),
            )
        }
    }

    @Test
    fun uiState_withOneAccount_queriesThatAccount() = runTest {
        accountFilter.value = ACCOUNT_FILTER

        loadedViewModel()

        assertEquals(ACCOUNT_FILTER, uiStateMapper.lastAccountFilter)
        verify {
            getContacts(
                ContactSelectionFilter.Contacts(account = ACCOUNT, dataRequirements = emptySet()),
                any(),
            )
        }
    }

    @Test
    fun uiState_whenTheAccountFilterChanges_requeriesTheContacts() = runTest {
        loadedViewModel()

        accountFilter.value = ACCOUNT_FILTER
        advanceUntilIdle()

        assertEquals(ACCOUNT_FILTER, uiStateMapper.lastAccountFilter)
        verify {
            getContacts(
                ContactSelectionFilter.Contacts(account = ACCOUNT, dataRequirements = emptySet()),
                any(),
            )
        }
    }

    @Test
    fun uiState_whenContactsChange_isRemapped() = runTest {
        loadedViewModel()

        contacts.value = listOf(CONTACT_2)
        advanceUntilIdle()

        assertEquals(listOf(CONTACT_2), (uiStateMapper.lastContent as Content.Ready).contacts)
    }

    @Test
    fun uiState_withActiveFilters_queriesTheDataRequirements() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS))
        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.EMAIL_CONTACTS))
        advanceUntilIdle()

        verify {
            getContacts(
                ContactSelectionFilter.Contacts(
                    account = null,
                    dataRequirements = setOf(
                        ContactDataRequirement.PHONE_NUMBER,
                        ContactDataRequirement.EMAIL,
                    ),
                ),
                any(),
            )
        }
    }

    // Can create contact

    @Test
    fun uiState_withAllAccounts_canCreateAContact() = runTest {
        loadedViewModel()

        assertTrue((uiStateMapper.lastContent as Content.Ready).canCreateContact)
        coVerify(exactly = 0) { canCreateContactInAccount(any()) }
    }

    @Test
    fun uiState_withAnAccountThatCannotCreate_cannotCreateAContact() = runTest {
        coEvery { canCreateContactInAccount(ACCOUNT) } returns false
        accountFilter.value = ACCOUNT_FILTER

        loadedViewModel()

        assertFalse((uiStateMapper.lastContent as Content.Ready).canCreateContact)
    }

    @Test
    fun uiState_withAnAccountThatCanCreate_canCreateAContact() = runTest {
        accountFilter.value = ACCOUNT_FILTER

        loadedViewModel()

        assertTrue((uiStateMapper.lastContent as Content.Ready).canCreateContact)
        coVerify { canCreateContactInAccount(ACCOUNT) }
    }

    // Filters

    @Test
    fun onAction_withFilterToggled_addsTheFilter() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS))
        advanceUntilIdle()

        assertEquals(
            HomeState(activeFilters = setOf(HomeContactsFilter.PHONE_CONTACTS)),
            uiStateMapper.lastState,
        )
    }

    @Test
    fun onAction_withActiveFilterToggled_removesTheFilter() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS))
        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.EMAIL_CONTACTS))

        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS))
        advanceUntilIdle()

        assertEquals(
            HomeState(activeFilters = setOf(HomeContactsFilter.EMAIL_CONTACTS)),
            uiStateMapper.lastState,
        )
    }

    // Sync

    @Test
    fun uiState_whenTheSyncStateChanges_isRemapped() = runTest {
        loadedViewModel()
        val newSyncState = HomeSyncState(
            isRefreshing = true,
            canRefresh = true,
            syncOff = SyncOff.Global,
            isEnableSyncConfirmationVisible = true,
        )

        syncState.value = newSyncState
        advanceUntilIdle()

        assertEquals(newSyncState, uiStateMapper.lastSync)
    }

    // Delegates

    @Test
    fun init_bindsTheSyncDelegateToTheAccountFilter() = runTest {
        val accountFilterSlot = slot<Flow<ContactsAccountFilter>>()
        createViewModel()

        verify { syncDelegate.bind(any(), capture(accountFilterSlot)) }
        accountFilter.value = ACCOUNT_FILTER
        assertEquals(ACCOUNT_FILTER, accountFilterSlot.captured.first())
    }

    @Test
    fun init_bindsTheGroupEventsDelegateToTheScreenLifecycle() = runTest {
        val isScreenStartedSlot = slot<Flow<Boolean>>()
        val viewModel = createViewModel()
        verify { groupEventsDelegate.bind(any(), capture(isScreenStartedSlot)) }
        assertFalse(isScreenStartedSlot.captured.first())

        viewModel.onAction(Action.ScreenStarted)
        assertTrue(isScreenStartedSlot.captured.first())

        viewModel.onAction(Action.ScreenStopped)
        assertFalse(isScreenStartedSlot.captured.first())
    }

    @Test
    fun init_bindsTheSelectionDelegateToTheContent() = runTest {
        val contentSlot = slot<StateFlow<Content>>()
        loadedViewModel()
        verify { selectionDelegate.bind(capture(contentSlot)) }

        assertEquals(
            Content.Ready(contacts = CONTACTS, accounts = ACCOUNTS, canCreateContact = true),
            contentSlot.captured.value,
        )
    }
}
