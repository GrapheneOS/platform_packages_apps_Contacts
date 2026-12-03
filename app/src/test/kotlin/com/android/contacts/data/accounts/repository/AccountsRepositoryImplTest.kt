package com.android.contacts.data.accounts.repository

import android.content.IntentFilter
import app.cash.turbine.test
import com.android.contacts.domain.accounts.mapper.AccountDisplayModelMapper
import com.android.contacts.domain.accounts.mapper.AccountFilterMapper
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.model.AccountTypeManager
import com.android.contacts.model.account.AccountInfo
import com.android.contacts.model.account.AccountWithDataSet
import com.android.contacts.preference.ContactsPreferences
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.util.core.BuildBroadcastReceiverFlow
import com.google.common.base.Predicate
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountsRepositoryImplTest {

    private val contactsPreferences = mockk<ContactsPreferences>()
    private val accountTypeManager = mockk<AccountTypeManager>()
    private val buildBroadcastReceiverFlow = mockk<BuildBroadcastReceiverFlow>()
    private val accountFilterMapper = mockk<AccountFilterMapper>()
    private val accountDisplayModelMapper = mockk<AccountDisplayModelMapper>()

    private val repository = AccountsRepositoryImpl(
        contactsPreferences = contactsPreferences,
        accountTypeManager = accountTypeManager,
        buildBroadcastReceiverFlow = buildBroadcastReceiverFlow,
        accountFilterMapper = accountFilterMapper,
        accountDisplayModelMapper = accountDisplayModelMapper,
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun observeAccounts_listensForAccountChangeBroadcasts() = runTest {
        val intentFilterSlot = slot<IntentFilter>()
        every { buildBroadcastReceiverFlow(capture(intentFilterSlot)) } returns flowOf(Unit)
        givenAccountFilter(AccountFilter.ALL)
        givenWritableAccounts()

        repository.observeAccounts(AccountFilter.ALL).first()

        assertEquals(
            AccountTypeManager.BROADCAST_ACCOUNTS_CHANGED,
            intentFilterSlot.captured.getAction(0),
        )
    }

    @Test
    fun observeAccounts_loadsAccountsMatchingMappedFilterAndMapsThem() = runTest {
        every { buildBroadcastReceiverFlow(any()) } returns flowOf(Unit)
        val predicate = givenAccountFilter(AccountFilter.DRAWER_DISPLAYABLE)
        val defaultInfo = accountInfo(DEFAULT_ACCOUNT, label = "Device")
        val otherInfo = accountInfo(OTHER_ACCOUNT, label = "other@example.org")
        givenWritableAccounts(defaultInfo, otherInfo)
        val defaultModel = AccountDisplayModelFactory.build(name = "Device")
        val otherModel = AccountDisplayModelFactory.build(name = "other@example.org")
        every { accountDisplayModelMapper.map(defaultInfo) } returns defaultModel
        every { accountDisplayModelMapper.map(otherInfo) } returns otherModel

        val result = repository.observeAccounts(AccountFilter.DRAWER_DISPLAYABLE).first()

        assertEquals(listOf(defaultModel, otherModel), result)
        verify { accountTypeManager.filterAccountsAsync(predicate) }
    }

    @Test
    fun observeAccounts_withNullFilter_passesNullToFilterMapper() = runTest {
        every { buildBroadcastReceiverFlow(any()) } returns flowOf(Unit)
        givenAccountFilter(null)
        givenWritableAccounts()

        repository.observeAccounts(null).first()

        verify { accountFilterMapper.map(null) }
    }

    @Test
    fun observeAccounts_whenAccountsChange_reloadsAccounts() = runTest {
        val broadcasts = MutableSharedFlow<Unit>(replay = 1)
        broadcasts.tryEmit(Unit)
        every { buildBroadcastReceiverFlow(any()) } returns broadcasts
        givenAccountFilter(AccountFilter.ALL)
        val defaultInfo = accountInfo(DEFAULT_ACCOUNT, label = "Device")
        val otherInfo = accountInfo(OTHER_ACCOUNT, label = "other@example.org")
        val defaultModel = AccountDisplayModelFactory.build(name = "Device")
        val otherModel = AccountDisplayModelFactory.build(name = "other@example.org")
        every { accountDisplayModelMapper.map(defaultInfo) } returns defaultModel
        every { accountDisplayModelMapper.map(otherInfo) } returns otherModel
        givenWritableAccounts(defaultInfo)

        repository.observeAccounts(AccountFilter.ALL).test {
            assertEquals(listOf(defaultModel), awaitItem())

            givenWritableAccounts(defaultInfo, otherInfo)
            broadcasts.emit(Unit)

            assertEquals(listOf(defaultModel, otherModel), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeAccounts_whenLoadingAccountsFails_emitsEmptyList() = runTest {
        every { buildBroadcastReceiverFlow(any()) } returns flowOf(Unit)
        givenAccountFilter(AccountFilter.ALL)
        every { accountTypeManager.filterAccountsAsync(any()) } returns
            Futures.immediateFailedFuture(IllegalStateException("accounts unavailable"))

        val result = repository.observeAccounts(AccountFilter.ALL).first()

        assertEquals(emptyList<Any>(), result)
    }

    @Test
    fun getDefaultAccountLabel_whenDefaultAccountIsWritable_returnsItsNameLabel() = runTest {
        givenDefaultAccount(DEFAULT_ACCOUNT)
        givenWritableAccounts(
            accountInfo(OTHER_ACCOUNT, label = "other@example.org"),
            accountInfo(DEFAULT_ACCOUNT, label = "Device"),
        )

        assertEquals("Device", repository.getDefaultAccountLabel())
    }

    @Test
    fun getDefaultAccountLabel_whenThereIsNoDefaultAccount_returnsNull() = runTest {
        givenDefaultAccount(null)

        assertNull(repository.getDefaultAccountLabel())
    }

    @Test
    fun getDefaultAccountLabel_whenDefaultAccountIsNotWritable_returnsNull() = runTest {
        givenDefaultAccount(DEFAULT_ACCOUNT)
        givenWritableAccounts(accountInfo(OTHER_ACCOUNT, label = "other@example.org"))

        assertNull(repository.getDefaultAccountLabel())
    }

    @Test
    fun getDefaultAccountLabel_whenThereAreNoWritableAccounts_returnsNull() = runTest {
        givenDefaultAccount(DEFAULT_ACCOUNT)
        givenWritableAccounts()

        assertNull(repository.getDefaultAccountLabel())
    }

    @Test
    fun getDefaultAccountLabel_whenLoadingAccountsFails_returnsNull() = runTest {
        givenDefaultAccount(DEFAULT_ACCOUNT)
        every { accountTypeManager.filterAccountsAsync(any()) } returns
            Futures.immediateFailedFuture(IllegalStateException("accounts unavailable"))

        assertNull(repository.getDefaultAccountLabel())
    }

    @Test
    fun getDefaultAccountLabel_whenLoadingAccountsIsInterrupted_returnsNull() = runTest {
        val future = mockk<ListenableFuture<List<AccountInfo>>>()
        every { future.get() } throws InterruptedException()
        givenDefaultAccount(DEFAULT_ACCOUNT)
        every { accountTypeManager.filterAccountsAsync(any()) } returns future

        assertNull(repository.getDefaultAccountLabel())
    }

    private fun givenAccountFilter(filter: AccountFilter?): Predicate<AccountInfo> {
        val predicate = Predicate<AccountInfo> { true }
        every { accountFilterMapper.map(filter) } returns predicate
        return predicate
    }

    private fun givenDefaultAccount(account: AccountWithDataSet?) {
        every { contactsPreferences.defaultAccount } returns account
    }

    private fun givenWritableAccounts(vararg accounts: AccountInfo) {
        every { accountTypeManager.filterAccountsAsync(any()) } returns
            Futures.immediateFuture(accounts.toList())
    }

    private fun accountInfo(
        account: AccountWithDataSet,
        label: String,
    ): AccountInfo {
        val accountInfo = mockk<AccountInfo>()
        every { accountInfo.account } returns account
        every { accountInfo.nameLabel } returns label
        return accountInfo
    }

    private companion object {
        val DEFAULT_ACCOUNT = AccountWithDataSet("default@example.org", "com.example", null)
        val OTHER_ACCOUNT = AccountWithDataSet("other@example.org", "com.example", null)
    }
}
