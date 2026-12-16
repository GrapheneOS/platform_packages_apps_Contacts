package com.android.contacts.ui.home.screen.delegate

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.data.accounts.repository.AccountSyncRepository
import com.android.contacts.data.connectivity.repository.ConnectivityRepository
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.model.HomeAction.Sync as Action
import com.android.contacts.ui.home.screen.model.HomeEffect
import com.android.contacts.ui.home.screen.model.HomeSyncState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeSyncDelegateTest {

    private val holder = HomeStateHolder(SavedStateHandle())
    private val accountSyncRepository = mockk<AccountSyncRepository>(relaxed = true)
    private val connectivityRepository = mockk<ConnectivityRepository>()

    private val accountFilter = MutableStateFlow<ContactsAccountFilter>(ContactsAccountFilter.All)
    private val syncableAccounts = MutableStateFlow(ACCOUNTS)
    private val syncOff = MutableStateFlow<SyncOff?>(null)
    private val isSyncing = MutableStateFlow(false)
    private var isNetworkConnected = true

    private val subject = HomeSyncDelegateImpl(
        holder = holder,
        accountSyncRepository = accountSyncRepository,
        connectivityRepository = connectivityRepository,
    )

    @Before
    fun setUp() {
        every { accountSyncRepository.observeSyncableAccounts() } returns syncableAccounts
        every { accountSyncRepository.observeSyncOff(any(), any()) } returns syncOff
        every { accountSyncRepository.observeIsSyncing(any()) } returns isSyncing
        every { connectivityRepository.isNetworkConnected() } answers { isNetworkConnected }
    }

    // Sync state

    @Test
    fun syncState_beforeBinding_emitsNothing() = runTest {
        subject.syncState.test {
            runCurrent()

            expectNoEvents()
        }
    }

    @Test
    fun syncState_withAllAccounts_canRefreshEverySyncableAccount() = runTest {
        val state = bindSubject()

        assertEquals(HomeSyncState(canRefresh = true), state.value)
        verify { accountSyncRepository.observeSyncOff(ACCOUNTS, false) }
    }

    @Test
    fun syncState_withOneSyncableAccount_canRefreshThatAccount() = runTest {
        val state = bindSubject(ContactsAccountFilter.One(ACCOUNT_1))

        assertEquals(HomeSyncState(canRefresh = true), state.value)
        verify { accountSyncRepository.observeSyncOff(listOf(ACCOUNT_1), true) }
    }

    @Test
    fun syncState_withOneAccountThatCannotSync_cannotRefresh() = runTest {
        val state = bindSubject(ContactsAccountFilter.One(UNSYNCABLE_ACCOUNT))

        assertEquals(HomeSyncState(canRefresh = false), state.value)
        verify { accountSyncRepository.observeSyncOff(emptyList(), true) }
    }

    @Test
    fun syncState_withoutSyncableAccounts_cannotRefresh() = runTest {
        syncableAccounts.value = emptyList()

        val state = bindSubject()

        assertEquals(HomeSyncState(canRefresh = false), state.value)
    }

    @Test
    fun syncState_whenTheAccountFilterChanges_followsTheNewAccounts() = runTest {
        val state = bindSubject()

        accountFilter.value = ContactsAccountFilter.One(UNSYNCABLE_ACCOUNT)
        settle()

        assertFalse(state.value!!.canRefresh)
    }

    @Test
    fun syncState_withSyncOff_showsIt() = runTest {
        val state = bindSubject()

        syncOff.value = SyncOff.Global
        settle()

        assertEquals(HomeSyncState(canRefresh = true, syncOff = SyncOff.Global), state.value)
    }

    @Test
    fun bind_whenAlreadyBound_keepsTheFirstAccountFilter() = runTest {
        val state = bindSubject()

        subject.bind(
            scope = backgroundScope,
            accountFilter = MutableStateFlow(ContactsAccountFilter.One(UNSYNCABLE_ACCOUNT)),
        )
        settle()

        assertTrue(state.value!!.canRefresh)
    }

    // Refresh

    @Test
    fun onAction_withRefresh_refreshesUntilTheSyncEnds() = runTest {
        val state = bindSubject()

        subject.onAction(Action.Refreshed)
        runCurrent()
        assertTrue(state.value!!.isRefreshing)
        coVerify { accountSyncRepository.requestSync(ACCOUNTS) }
        verify { accountSyncRepository.observeIsSyncing(ACCOUNTS) }

        isSyncing.value = true
        runCurrent()
        assertTrue(state.value!!.isRefreshing)

        isSyncing.value = false
        runCurrent()
        assertFalse(state.value!!.isRefreshing)
    }

    @Test
    fun onAction_withRefreshForOneAccount_syncsThatAccount() = runTest {
        bindSubject(ContactsAccountFilter.One(ACCOUNT_1))

        subject.onAction(Action.Refreshed)
        runCurrent()

        coVerify { accountSyncRepository.requestSync(listOf(ACCOUNT_1)) }
    }

    @Test
    fun onAction_withRefreshWhenTheSyncNeverStarts_stopsRefreshingAfterATimeout() = runTest {
        val state = bindSubject()

        subject.onAction(Action.Refreshed)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertTrue(state.value!!.isRefreshing)

        settle()
        assertFalse(state.value!!.isRefreshing)
    }

    @Test
    fun onAction_withRefreshWhenTheSyncNeverEnds_stopsRefreshingAfterAMaxDuration() = runTest {
        val state = bindSubject()

        subject.onAction(Action.Refreshed)
        runCurrent()
        isSyncing.value = true
        runCurrent()
        advanceTimeBy(9.seconds)
        runCurrent()
        assertTrue(state.value!!.isRefreshing)

        settle()
        assertFalse(state.value!!.isRefreshing)
    }

    @Test
    fun onAction_withRefreshWhileRefreshing_doesNotSyncAgain() = runTest {
        bindSubject()

        subject.onAction(Action.Refreshed)
        runCurrent()
        subject.onAction(Action.Refreshed)
        runCurrent()

        coVerify(exactly = 1) { accountSyncRepository.requestSync(any()) }
    }

    @Test
    fun onAction_withRefreshWithoutConnection_showsAConnectionError() = runTest {
        isNetworkConnected = false
        val state = bindSubject()

        holder.effects.test {
            subject.onAction(Action.Refreshed)
            runCurrent()

            assertEquals(HomeEffect.ShowConnectionError, awaitItem())
        }
        assertFalse(state.value!!.isRefreshing)
        coVerify(exactly = 0) { accountSyncRepository.requestSync(any()) }
    }

    @Test
    fun onAction_withRefreshWithoutSyncableAccounts_doesNothing() = runTest {
        isNetworkConnected = false
        syncableAccounts.value = emptyList()
        val state = bindSubject()

        holder.effects.test {
            subject.onAction(Action.Refreshed)
            runCurrent()

            expectNoEvents()
        }
        assertFalse(state.value!!.isRefreshing)
        coVerify(exactly = 0) { accountSyncRepository.requestSync(any()) }
    }

    @Test
    fun onAction_withRefreshBeforeBinding_doesNothing() = runTest {
        holder.effects.test {
            subject.onAction(Action.Refreshed)
            runCurrent()

            expectNoEvents()
        }
        coVerify(exactly = 0) { accountSyncRepository.requestSync(any()) }
    }

    @Test
    fun cancel_whileRefreshing_stopsRefreshing() = runTest {
        val state = bindSubject()
        subject.onAction(Action.Refreshed)
        runCurrent()

        subject.cancel()
        runCurrent()

        assertFalse(state.value!!.isRefreshing)
    }

    @Test
    fun cancel_whileRefreshing_allowsANewRefresh() = runTest {
        bindSubject()
        subject.onAction(Action.Refreshed)
        runCurrent()
        subject.cancel()

        subject.onAction(Action.Refreshed)
        runCurrent()

        coVerify(exactly = 2) { accountSyncRepository.requestSync(ACCOUNTS) }
    }

    // Sync off

    @Test
    fun onAction_withSyncOffClickForGlobalSync_asksToEnableSync() = runTest {
        syncOff.value = SyncOff.Global
        val state = bindSubject()

        subject.onAction(Action.EnableSyncClicked)
        settle()

        assertTrue(state.value!!.isEnableSyncConfirmationVisible)
        coVerify(exactly = 0) { accountSyncRepository.enableGlobalSync(any()) }
    }

    @Test
    fun onAction_withEnableSyncConfirmed_enablesGlobalSync() = runTest {
        syncOff.value = SyncOff.Global
        val state = bindSubject()
        subject.onAction(Action.EnableSyncClicked)

        subject.onAction(Action.EnableSyncConfirmed)
        settle()

        assertFalse(state.value!!.isEnableSyncConfirmationVisible)
        coVerify { accountSyncRepository.enableGlobalSync(ACCOUNTS) }
    }

    @Test
    fun onAction_withEnableSyncDismissed_hidesTheConfirmation() = runTest {
        syncOff.value = SyncOff.Global
        val state = bindSubject()
        subject.onAction(Action.EnableSyncClicked)

        subject.onAction(Action.EnableSyncDismissed)
        settle()

        assertFalse(state.value!!.isEnableSyncConfirmationVisible)
        coVerify(exactly = 0) { accountSyncRepository.enableGlobalSync(any()) }
    }

    @Test
    fun syncState_whenGlobalSyncTurnsBackOn_hidesTheConfirmation() = runTest {
        syncOff.value = SyncOff.Global
        val state = bindSubject()
        subject.onAction(Action.EnableSyncClicked)
        settle()

        syncOff.value = null
        settle()

        assertEquals(HomeSyncState(canRefresh = true), state.value)
    }

    @Test
    fun onAction_withSyncOffClickForAnAccount_enablesTheAccountSync() = runTest {
        syncOff.value = SyncOff.Account(ACCOUNT_1)
        val state = bindSubject(ContactsAccountFilter.One(ACCOUNT_1))

        subject.onAction(Action.EnableSyncClicked)
        settle()

        assertFalse(state.value!!.isEnableSyncConfirmationVisible)
        coVerify { accountSyncRepository.enableAccountSync(ACCOUNT_1) }
    }

    @Test
    fun onAction_withSyncOffClickWhileSyncIsOn_doesNothing() = runTest {
        val state = bindSubject()

        subject.onAction(Action.EnableSyncClicked)
        settle()

        assertEquals(HomeSyncState(canRefresh = true), state.value)
        coVerify(exactly = 0) { accountSyncRepository.enableGlobalSync(any()) }
        coVerify(exactly = 0) { accountSyncRepository.enableAccountSync(any()) }
    }

    @Test
    fun onAction_withEnableSyncConfirmedWhileSyncIsOn_doesNothing() = runTest {
        bindSubject()

        subject.onAction(Action.EnableSyncConfirmed)
        settle()

        coVerify(exactly = 0) { accountSyncRepository.enableGlobalSync(any()) }
        coVerify(exactly = 0) { accountSyncRepository.enableAccountSync(any()) }
    }

    @Test
    fun onAction_withSyncOffDismissClick_dismissesTheSyncOff() = runTest {
        syncOff.value = SyncOff.Account(ACCOUNT_1)
        bindSubject(ContactsAccountFilter.One(ACCOUNT_1))

        subject.onAction(Action.SyncOffDismissClicked)
        settle()

        coVerify { accountSyncRepository.dismissSyncOff(SyncOff.Account(ACCOUNT_1)) }
    }

    @Test
    fun onAction_withSyncOffDismissClickWhileSyncIsOn_doesNothing() = runTest {
        bindSubject()

        subject.onAction(Action.SyncOffDismissClicked)
        settle()

        coVerify(exactly = 0) { accountSyncRepository.dismissSyncOff(any()) }
    }

    @Test
    fun onAction_withSyncOffActionsBeforeBinding_doesNothing() = runTest {
        syncOff.value = SyncOff.Global

        subject.onAction(Action.EnableSyncClicked)
        subject.onAction(Action.EnableSyncConfirmed)
        subject.onAction(Action.SyncOffDismissClicked)
        settle()

        coVerify(exactly = 0) { accountSyncRepository.enableGlobalSync(any()) }
        coVerify(exactly = 0) { accountSyncRepository.dismissSyncOff(any()) }
    }

    private fun TestScope.bindSubject(
        filter: ContactsAccountFilter = ContactsAccountFilter.All,
    ): StateFlow<HomeSyncState?> {
        accountFilter.value = filter
        subject.bind(scope = backgroundScope, accountFilter = accountFilter)
        val state = subject.syncState.stateIn(
            scope = backgroundScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )
        settle()
        return state
    }

    // advanceUntilIdle() ignores work running only in backgroundScope, where the delegate is bound.
    private fun TestScope.settle() {
        advanceTimeBy(1.minutes)
        runCurrent()
    }

    private companion object {
        val ACCOUNT_1 = AccountModelFactory.build(name = "one", type = "com.example")
        val ACCOUNT_2 = AccountModelFactory.build(name = "two", type = "com.example")
        val UNSYNCABLE_ACCOUNT = AccountModelFactory.build(name = "local", type = "local")
        val ACCOUNTS = listOf(ACCOUNT_1, ACCOUNT_2)
    }
}
