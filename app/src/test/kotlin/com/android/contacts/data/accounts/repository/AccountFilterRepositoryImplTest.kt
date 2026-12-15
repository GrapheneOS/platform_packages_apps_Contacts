package com.android.contacts.data.accounts.repository

import app.cash.turbine.test
import com.android.contacts.domain.accounts.mapper.ContactsAccountFilterMapper
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.list.ContactListFilter
import com.android.contacts.list.ContactListFilterController
import com.android.contacts.list.ContactListFilterController.ContactListFilterListener
import com.android.contacts.model.AccountTypeManager
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.util.core.BuildBroadcastReceiverFlow
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountFilterRepositoryImplTest {

    private val controller = mockk<ContactListFilterController>(relaxed = true)
    private val mapper = mockk<ContactsAccountFilterMapper>()
    private val accountsChanged = MutableSharedFlow<Unit>()
    private val observedActions = mutableListOf<String>()
    private val buildBroadcastReceiverFlow = BuildBroadcastReceiverFlow { intentFilter ->
        observedActions += intentFilter.actionsIterator().asSequence()
        flow {
            emit(Unit) // It always emits once first
            emitAll(accountsChanged)
        }
    }

    private val repository = AccountFilterRepositoryImpl(
        controller = controller,
        mapper = mapper,
        buildBroadcastReceiverFlow = buildBroadcastReceiverFlow,
        ioDispatcher = UnconfinedTestDispatcher(),
        mainDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun get_validatesFilterAndEmitsCurrentFilter() = runTest {
        givenCurrentFilter(LEGACY_ACCOUNT_FILTER)

        val result = repository.get().first()

        assertEquals(ACCOUNT_FILTER, result)
        verifyOrder {
            controller.checkFilterValidity(false)
            controller.filter
        }
    }

    @Test
    fun get_whenFilterChanges_emitsNewFilter() = runTest {
        val listenerSlot = givenListener()
        givenCurrentFilter(LEGACY_ALL_FILTER)

        repository.get().test {
            assertEquals(ContactsAccountFilter.All, awaitItem())

            givenCurrentFilter(LEGACY_ACCOUNT_FILTER)
            listenerSlot.captured.onContactListFilterChanged()

            assertEquals(ACCOUNT_FILTER, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenFilterIsUnchanged_doesNotEmitAgain() = runTest {
        val listenerSlot = givenListener()
        givenCurrentFilter(LEGACY_ALL_FILTER)

        repository.get().test {
            assertEquals(ContactsAccountFilter.All, awaitItem())

            listenerSlot.captured.onContactListFilterChanged()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenCollectionStops_removesListener() = runTest {
        val listenerSlot = givenListener()
        givenCurrentFilter(LEGACY_ALL_FILTER)

        repository.get().test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify { controller.removeListener(listenerSlot.captured) }
    }

    @Test
    fun get_observesAccountsChangedBroadcast() = runTest {
        givenCurrentFilter(LEGACY_ALL_FILTER)

        repository.get().test {
            awaitItem()

            assertEquals(listOf(AccountTypeManager.BROADCAST_ACCOUNTS_CHANGED), observedActions)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_beforeAccountsChange_doesNotRevalidateAgain() = runTest {
        givenCurrentFilter(LEGACY_ACCOUNT_FILTER)

        repository.get().test {
            awaitItem()

            verify(exactly = 1) { controller.checkFilterValidity(any()) }
            verify(exactly = 0) { controller.checkFilterValidity(true) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenAccountsChange_revalidatesFilterAndNotifiesListeners() = runTest {
        givenCurrentFilter(LEGACY_ACCOUNT_FILTER)

        repository.get().test {
            awaitItem()

            emitAccountsChanged()

            verify(exactly = 1) { controller.checkFilterValidity(true) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenFilterAccountIsRemoved_emitsAllFilter() = runTest {
        val listenerSlot = givenListener()
        givenCurrentFilter(LEGACY_ACCOUNT_FILTER)
        every { controller.checkFilterValidity(true) } answers {
            givenCurrentFilter(LEGACY_ALL_FILTER)
            listenerSlot.captured.onContactListFilterChanged()
        }

        repository.get().test {
            assertEquals(ACCOUNT_FILTER, awaitItem())

            emitAccountsChanged()

            assertEquals(ContactsAccountFilter.All, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenFilterAccountStillExists_doesNotEmitAgain() = runTest {
        givenListener()
        givenCurrentFilter(LEGACY_ACCOUNT_FILTER)

        repository.get().test {
            assertEquals(ACCOUNT_FILTER, awaitItem())

            emitAccountsChanged()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun get_whenCollectionStops_stopsObservingAccountsChanges() = runTest {
        givenCurrentFilter(LEGACY_ALL_FILTER)

        repository.get().test {
            awaitItem()
            assertEquals(1, accountsChanged.subscriptionCount.value)
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(0, accountsChanged.subscriptionCount.value)
    }

    @Test
    fun save_persistsMappedLegacyFilter() = runTest {
        every { mapper.map(ACCOUNT_FILTER) } returns LEGACY_ACCOUNT_FILTER

        repository.save(ACCOUNT_FILTER)

        verify { controller.setContactListFilter(LEGACY_ACCOUNT_FILTER, true) }
    }

    private fun givenCurrentFilter(legacyFilter: ContactListFilter) {
        every { controller.filter } returns legacyFilter
        every { mapper.map(legacyFilter) } returns when (legacyFilter) {
            LEGACY_ACCOUNT_FILTER -> ACCOUNT_FILTER
            else -> ContactsAccountFilter.All
        }
    }

    private suspend fun emitAccountsChanged() {
        assertEquals(1, accountsChanged.subscriptionCount.value)
        accountsChanged.emit(Unit)
    }

    private fun givenListener() = slot<ContactListFilterListener>().also { listenerSlot ->
        every { controller.addListener(capture(listenerSlot)) } returns Unit
    }

    private companion object {
        val LEGACY_ALL_FILTER: ContactListFilter =
            ContactListFilter.createFilterWithType(ContactListFilter.FILTER_TYPE_ALL_ACCOUNTS)
        val LEGACY_ACCOUNT_FILTER: ContactListFilter = ContactListFilter.createAccountFilter(
            "com.example",
            "user@example.org",
            null,
            null,
        )
        val ACCOUNT_FILTER = ContactsAccountFilter.One(
            AccountModelFactory.build(name = "user@example.org", type = "com.example"),
        )
    }
}
