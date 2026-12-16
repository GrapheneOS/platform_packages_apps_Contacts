package com.android.contacts.data.accounts.repository

import android.accounts.Account
import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.content.SyncStatusObserver
import android.os.Bundle
import android.provider.ContactsContract
import androidx.core.content.edit
import app.cash.turbine.test
import com.android.contacts.data.accounts.mapper.AccountModelMapperImpl
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.tests.targetContext
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountSyncRepositoryImplTest {

    private val preferences: SharedPreferences =
        targetContext.getSharedPreferences("account_sync_test", Context.MODE_PRIVATE)
    private val accountsRepository = mockk<AccountsRepository>()

    private val statusObservers = mutableListOf<SyncStatusObserver>()
    private val statusObserverMasks = mutableListOf<Int>()

    private val repository = AccountSyncRepositoryImpl(
        preferences = preferences,
        accountsRepository = accountsRepository,
        accountModelMapper = AccountModelMapperImpl(),
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Before
    fun setUp() {
        preferences.edit(commit = true) { clear() }
        mockkStatic(ContentResolver::class)
        every { ContentResolver.addStatusChangeListener(any(), any()) } answers {
            statusObserverMasks += firstArg<Int>()
            statusObservers += secondArg<SyncStatusObserver>()
            STATUS_HANDLE
        }
        every { ContentResolver.removeStatusChangeListener(any()) } just Runs
        every { ContentResolver.requestSync(any(), any(), any()) } just Runs
        every { ContentResolver.setMasterSyncAutomatically(any()) } just Runs
        every { ContentResolver.setSyncAutomatically(any(), any(), any()) } just Runs
        every { ContentResolver.isSyncPending(any(), any()) } returns false
        every { ContentResolver.isSyncActive(any(), any()) } returns false
        givenMasterSync(enabled = true)
        every { ContentResolver.getSyncAutomatically(any(), any()) } returns true
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun observeSyncableAccounts_observesDrawerDisplayableAccounts_keepingSyncableOnes() = runTest {
        every { accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE) } returns
            flowOf(
                listOf(
                    AccountDisplayModelFactory.build(account = ACCOUNT_A),
                    AccountDisplayModelFactory.build(account = ACCOUNT_B),
                    AccountDisplayModelFactory.build(account = ACCOUNT_WITHOUT_TYPE),
                ),
            )
        givenSyncable(SYNC_ACCOUNT_A, isSyncable = 1)
        givenSyncable(SYNC_ACCOUNT_B, isSyncable = 0)

        val result = repository.observeSyncableAccounts().first()

        assertEquals(listOf(ACCOUNT_A), result)
    }

    @Test
    fun observeSyncableAccounts_whenAccountsFailToLoad_emitsEmptyList() = runTest {
        every { accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE) } returns
            flowOf(null)

        val result = repository.observeSyncableAccounts().first()

        assertEquals(emptyList<AccountModel>(), result)
    }

    @Test
    fun observeSyncableAccounts_whenSyncableAccountsAreUnchanged_doesNotEmitAgain() = runTest {
        every { accountsRepository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE) } returns
            flowOf(
                listOf(AccountDisplayModelFactory.build(account = ACCOUNT_A)),
                listOf(
                    AccountDisplayModelFactory.build(account = ACCOUNT_A),
                    AccountDisplayModelFactory.build(account = ACCOUNT_B),
                ),
            )
        givenSyncable(SYNC_ACCOUNT_A, isSyncable = 1)
        givenSyncable(SYNC_ACCOUNT_B, isSyncable = 0)

        val result = repository.observeSyncableAccounts().toList()

        assertEquals(listOf(listOf(ACCOUNT_A)), result)
    }

    @Test
    fun requestSync_requestsExpeditedManualSyncForEachDistinctValidAccount() = runTest {
        val extrasSlot = slot<Bundle>()
        every {
            ContentResolver.requestSync(
                SYNC_ACCOUNT_A,
                ContactsContract.AUTHORITY,
                capture(extrasSlot),
            )
        } just Runs

        repository.requestSync(
            listOf(ACCOUNT_A, ACCOUNT_A, ACCOUNT_WITHOUT_TYPE, AccountModel.NULL),
        )

        verify(exactly = 1) { ContentResolver.requestSync(any(), any(), any()) }
        assertTrue(extrasSlot.captured.getBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED))
        assertTrue(extrasSlot.captured.getBoolean(ContentResolver.SYNC_EXTRAS_MANUAL))
    }

    @Test
    fun requestSync_skipsAccountsAlreadySyncing() = runTest {
        every { ContentResolver.isSyncPending(SYNC_ACCOUNT_A, ContactsContract.AUTHORITY) } returns
            true
        every { ContentResolver.isSyncActive(SYNC_ACCOUNT_B, ContactsContract.AUTHORITY) } returns
            true

        repository.requestSync(listOf(ACCOUNT_A, ACCOUNT_B, ACCOUNT_C))

        verify(exactly = 1) { ContentResolver.requestSync(any(), any(), any()) }
        verify { ContentResolver.requestSync(SYNC_ACCOUNT_C, ContactsContract.AUTHORITY, any()) }
    }

    @Test
    fun observeIsSyncing_listensForPendingAndActiveSyncStatus() = runTest {
        repository.observeIsSyncing(listOf(ACCOUNT_A)).first()

        assertEquals(
            listOf(
                ContentResolver.SYNC_OBSERVER_TYPE_PENDING or
                    ContentResolver.SYNC_OBSERVER_TYPE_ACTIVE,
            ),
            statusObserverMasks,
        )
    }

    @Test
    fun observeIsSyncing_whenNoAccountIsSyncing_emitsFalse() = runTest {
        assertFalse(repository.observeIsSyncing(listOf(ACCOUNT_A, ACCOUNT_B)).first())
    }

    @Test
    fun observeIsSyncing_whenAnyAccountIsSyncing_emitsTrue() = runTest {
        every { ContentResolver.isSyncActive(SYNC_ACCOUNT_B, ContactsContract.AUTHORITY) } returns
            true

        assertTrue(repository.observeIsSyncing(listOf(ACCOUNT_A, ACCOUNT_B)).first())
    }

    @Test
    fun observeIsSyncing_whenSyncStatusChanges_emitsNewValue() = runTest {
        repository.observeIsSyncing(listOf(ACCOUNT_A)).test {
            assertFalse(awaitItem())

            every {
                ContentResolver.isSyncPending(SYNC_ACCOUNT_A, ContactsContract.AUTHORITY)
            } returns true
            statusObservers.single().onStatusChanged(ContentResolver.SYNC_OBSERVER_TYPE_PENDING)

            assertTrue(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeIsSyncing_whenValueIsUnchanged_doesNotEmitAgain() = runTest {
        repository.observeIsSyncing(listOf(ACCOUNT_A)).test {
            assertFalse(awaitItem())

            statusObservers.single().onStatusChanged(ContentResolver.SYNC_OBSERVER_TYPE_ACTIVE)

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeIsSyncing_whenCollectionStops_removesStatusListener() = runTest {
        repository.observeIsSyncing(listOf(ACCOUNT_A)).test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify { ContentResolver.removeStatusChangeListener(STATUS_HANDLE) }
    }

    @Test
    fun observeSyncOff_withoutAccounts_emitsNull() = runTest {
        givenMasterSync(enabled = false)

        assertEquals(listOf(null), repository.observeSyncOff(emptyList(), true).toList())
    }

    @Test
    fun observeSyncOff_whenMasterSyncIsOff_emitsGlobal() = runTest {
        givenMasterSync(enabled = false)

        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertEquals(SyncOff.Global, result)
    }

    @Test
    fun observeSyncOff_listensForSyncSettingsChanges() = runTest {
        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertEquals(listOf(ContentResolver.SYNC_OBSERVER_TYPE_SETTINGS), statusObserverMasks)
    }

    @Test
    fun observeSyncOff_whenSingleAccountSyncIsOff_emitsAccount() = runTest {
        givenAccountSync(SYNC_ACCOUNT_A, enabled = false)

        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertEquals(SyncOff.Account(ACCOUNT_A), result)
    }

    @Test
    fun observeSyncOff_whenNotSingleAccount_ignoresAccountSync() = runTest {
        givenAccountSync(SYNC_ACCOUNT_A, enabled = false)

        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = false).first()

        assertNull(result)
    }

    @Test
    fun observeSyncOff_withSeveralAccounts_ignoresAccountSync() = runTest {
        givenAccountSync(SYNC_ACCOUNT_A, enabled = false)

        val result = repository.observeSyncOff(
            accounts = listOf(ACCOUNT_A, ACCOUNT_B),
            isSingleAccount = true,
        ).first()

        assertNull(result)
    }

    @Test
    fun observeSyncOff_whenAllSyncIsOn_emitsNull() = runTest {
        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertNull(result)
    }

    @Test
    fun observeSyncOff_whenGlobalSyncOffWasDismissed_emitsNull() = runTest {
        givenMasterSync(enabled = false)
        givenDismissed(KEY_GLOBAL_DISMISSES)

        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertNull(result)
    }

    @Test
    fun observeSyncOff_whenAccountSyncOffWasDismissed_emitsNull() = runTest {
        givenAccountSync(SYNC_ACCOUNT_A, enabled = false)
        givenDismissed(KEY_ACCOUNT_A_DISMISSES)

        val result = repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertNull(result)
    }

    @Test
    fun observeSyncOff_whenMasterSyncIsOn_clearsGlobalDismissal() = runTest {
        givenDismissed(KEY_GLOBAL_DISMISSES)

        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertFalse(preferences.contains(KEY_GLOBAL_DISMISSES))
    }

    @Test
    fun observeSyncOff_whenAccountSyncIsOn_clearsAccountDismissal() = runTest {
        givenDismissed(KEY_ACCOUNT_A_DISMISSES)

        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertFalse(preferences.contains(KEY_ACCOUNT_A_DISMISSES))
    }

    @Test
    fun observeSyncOff_whenAccountSyncIsOff_keepsAccountDismissal() = runTest {
        givenAccountSync(SYNC_ACCOUNT_A, enabled = false)
        givenDismissed(KEY_ACCOUNT_A_DISMISSES)

        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).first()

        assertTrue(preferences.contains(KEY_ACCOUNT_A_DISMISSES))
    }

    @Test
    fun observeSyncOff_whenSyncSettingsChange_emitsNewValue() = runTest {
        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).test {
            assertNull(awaitItem())

            givenMasterSync(enabled = false)
            statusObservers.single().onStatusChanged(ContentResolver.SYNC_OBSERVER_TYPE_SETTINGS)

            assertEquals(SyncOff.Global, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeSyncOff_whenDismissed_emitsNull() = runTest {
        givenMasterSync(enabled = false)

        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).test {
            assertEquals(SyncOff.Global, awaitItem())

            repository.dismissSyncOff(SyncOff.Global)

            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeSyncOff_whenCollectionStops_removesStatusListener() = runTest {
        repository.observeSyncOff(listOf(ACCOUNT_A), isSingleAccount = true).test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify { ContentResolver.removeStatusChangeListener(STATUS_HANDLE) }
    }

    @Test
    fun enableGlobalSync_enablesMasterSyncAndSyncForEachValidAccount() = runTest {
        repository.enableGlobalSync(listOf(ACCOUNT_A, ACCOUNT_B, ACCOUNT_WITHOUT_TYPE))

        verify { ContentResolver.setMasterSyncAutomatically(true) }
        verify {
            ContentResolver.setSyncAutomatically(SYNC_ACCOUNT_A, ContactsContract.AUTHORITY, true)
            ContentResolver.setSyncAutomatically(SYNC_ACCOUNT_B, ContactsContract.AUTHORITY, true)
        }
        verify(exactly = 2) { ContentResolver.setSyncAutomatically(any(), any(), any()) }
    }

    @Test
    fun enableAccountSync_enablesSyncForAccount() = runTest {
        repository.enableAccountSync(ACCOUNT_A)

        verify {
            ContentResolver.setSyncAutomatically(SYNC_ACCOUNT_A, ContactsContract.AUTHORITY, true)
        }
    }

    @Test
    fun enableAccountSync_withInvalidAccount_doesNothing() = runTest {
        repository.enableAccountSync(ACCOUNT_WITHOUT_TYPE)

        verify(exactly = 0) { ContentResolver.setSyncAutomatically(any(), any(), any()) }
    }

    @Test
    fun dismissSyncOff_withGlobal_storesGlobalDismissal() = runTest {
        repository.dismissSyncOff(SyncOff.Global)

        assertEquals(1, preferences.getInt(KEY_GLOBAL_DISMISSES, 0))
    }

    @Test
    fun dismissSyncOff_withAccount_storesAccountDismissal() = runTest {
        repository.dismissSyncOff(SyncOff.Account(ACCOUNT_A))

        assertEquals(1, preferences.getInt(KEY_ACCOUNT_A_DISMISSES, 0))
    }

    @Test
    fun dismissSyncOff_withAccountWithoutName_storesNothing() = runTest {
        repository.dismissSyncOff(SyncOff.Account(AccountModelFactory.build(name = null)))

        assertTrue(preferences.all.isEmpty())
    }

    private fun givenSyncable(account: Account, isSyncable: Int) {
        every { ContentResolver.getIsSyncable(account, ContactsContract.AUTHORITY) } returns
            isSyncable
    }

    private fun givenMasterSync(enabled: Boolean) {
        every { ContentResolver.getMasterSyncAutomatically() } returns enabled
    }

    private fun givenAccountSync(account: Account, enabled: Boolean) {
        every { ContentResolver.getSyncAutomatically(account, ContactsContract.AUTHORITY) } returns
            enabled
    }

    private fun givenDismissed(key: String) {
        preferences.edit(commit = true) { putInt(key, 1) }
    }

    private companion object {
        val STATUS_HANDLE = Any()

        val ACCOUNT_A = AccountModelFactory.build(name = "a@example.org", type = "com.example")
        val ACCOUNT_B = AccountModelFactory.build(name = "b@example.org", type = "com.example")
        val ACCOUNT_C = AccountModelFactory.build(name = "c@example.org", type = "com.example")
        val ACCOUNT_WITHOUT_TYPE = AccountModelFactory.build(name = "x@example.org", type = null)

        val SYNC_ACCOUNT_A = Account("a@example.org", "com.example")
        val SYNC_ACCOUNT_B = Account("b@example.org", "com.example")
        val SYNC_ACCOUNT_C = Account("c@example.org", "com.example")

        const val KEY_GLOBAL_DISMISSES = "num-of-dismisses-auto-sync-off"
        const val KEY_ACCOUNT_A_DISMISSES = "a@example.org-num-of-dismisses-account-sync-off"
    }
}
