package com.android.contacts.domain.accounts.usecase

import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CanSwitchAccountsTest {

    private val loadAccounts = mockk<LoadAccounts>()

    private val subject: CanSwitchAccounts = CanSwitchAccountsImpl(
        loadAccounts = loadAccounts,
    )

    @Test
    fun whenThereAreMultipleAccounts_returnsTrue() = runTest {
        onAccounts(buildAccounts(count = 2))

        assertEquals(true, subject().first())
        verify { loadAccounts(AccountFilter.DRAWER_DISPLAYABLE) }
    }

    @Test
    fun whenThereIsASingleAccount_returnsFalse() = runTest {
        onAccounts(buildAccounts(count = 1))

        assertEquals(false, subject().first())
    }

    @Test
    fun whenThereAreNoAccounts_returnsFalse() = runTest {
        onAccounts(emptyList())

        assertEquals(false, subject().first())
    }

    @Test
    fun whenAccountsFailToLoad_returnsFalse() = runTest {
        onAccounts(null)

        assertEquals(false, subject().first())
    }

    @Test
    fun whenAccountsChangeWithoutChangingTheResult_doesNotEmitAgain() = runTest {
        every { loadAccounts(any()) } returns flowOf(
            buildAccounts(count = 2),
            buildAccounts(count = 3),
            null,
            buildAccounts(count = 1),
            buildAccounts(count = 2),
        )

        assertEquals(listOf(true, false, true), subject().toList())
    }

    private fun onAccounts(accounts: List<AccountDisplayModel>?) {
        every { loadAccounts(any()) } returns flowOf(accounts)
    }

    private fun buildAccounts(count: Int): List<AccountDisplayModel> {
        return List(count) { AccountDisplayModelFactory.build(name = "Account $it") }
    }
}
