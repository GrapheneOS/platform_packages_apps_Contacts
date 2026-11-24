package com.android.contacts.ui.vcard.nfc.screen

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportNfcVCardResult as Result
import com.android.contacts.domain.vcard.model.ImportVCardError
import com.android.contacts.domain.vcard.usecase.ImportNfcVCards
import com.android.contacts.tests.MainDispatcherRule
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardAction as Action
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardEffect as Effect
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class NfcImportVCardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val payload = "BEGIN:VCARD".toByteArray()

    @Test
    fun screenResumed_whenThereIsASingleAccount_importIntoItAndClose() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val account = AccountModelFactory.build()
            val accountsRepository = mockk<AccountsRepository> {
                every { observeAccounts(any()) } returns
                    flowOf(listOf(AccountDisplayModelFactory.build(account = account)))
            }
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                accountsRepository = accountsRepository,
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            verify { accountsRepository.observeAccounts(AccountFilter.CONTACTS_INSERTABLE) }
            verify { importNfcVCards(account, payload) }
        }

    @Test
    fun screenResumed_whenThereAreNoAccounts_importIntoTheNullAccount() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                accountsRepository = buildAccountsRepository(flowOf(emptyList())),
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            verify { importNfcVCards(AccountModel.NULL, payload) }
        }

    @Test
    fun screenResumed_whenThereAreMultipleAccounts_selectAccount() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val savedStateHandle = buildSavedStateHandle()
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = savedStateHandle,
                accountsRepository = buildAccountsRepository(flowOf(buildAccounts(count = 2))),
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.SelectAccount, awaitItem())
            }

            assertEquals(
                true,
                savedStateHandle.get<Boolean>(NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT),
            )
            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun screenResumed_whenAccountsFailToLoad_showErrorAndCloseWithoutImporting() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                accountsRepository = buildAccountsRepository(flowOf(null)),
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.ShowImportError(ImportVCardError.Unknown), awaitItem())
                assertEquals(Effect.Close, awaitItem())
            }

            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun screenResumed_whenResumedAgain_doNothing() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val accountsRepository = mockk<AccountsRepository> {
                every { observeAccounts(any()) } returns flowOf(buildAccounts(count = 2))
            }
            val viewModel = createViewModel(accountsRepository = accountsRepository)

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.SelectAccount, awaitItem())

                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                expectNoEvents()
            }

            verify(exactly = 1) { accountsRepository.observeAccounts(any()) }
        }

    @Test
    fun screenResumed_whenRecreatedWhileSelectingAnAccount_waitForTheSelection() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val accountsRepository = mockk<AccountsRepository>()
            val viewModel = createViewModel(
                savedStateHandle = buildSavedStateHandle(
                    NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT to true,
                ),
                accountsRepository = accountsRepository,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                expectNoEvents()
            }

            verify(exactly = 0) { accountsRepository.observeAccounts(any()) }
        }

    @Test
    fun screenResumed_whenRecreatedAfterTheImportStarted_closeWithoutImportingAgain() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = buildSavedStateHandle(
                    NfcImportVCardViewModel.KEY_IMPORT_STARTED to true,
                ),
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun screenResumed_whenThereIsNoPayload_close() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = SavedStateHandle(),
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun accountSelected_whenAccountIsNull_close() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val savedStateHandle = buildSavedStateHandle(
                NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT to true,
            )
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = savedStateHandle,
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.AccountSelected(null))
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            assertEquals(
                true,
                savedStateHandle.get<Boolean>(NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT),
            )
            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun accountSelected_whenAccountIsNullBeforeResumeAfterRecreation_closeWithoutResolvingAgain() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val accountsRepository = mockk<AccountsRepository>()
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = buildSavedStateHandle(
                    NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT to true,
                ),
                accountsRepository = accountsRepository,
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.AccountSelected(null))
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
                expectNoEvents()
            }

            verify(exactly = 0) { accountsRepository.observeAccounts(any()) }
            verify(exactly = 0) { importNfcVCards(any(), any()) }
        }

    @Test
    fun accountSelected_whenAccountIsNotNull_importIntoIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val account = AccountModelFactory.build(name = "Selected")
            val savedStateHandle = buildSavedStateHandle(
                NfcImportVCardViewModel.KEY_SELECTING_ACCOUNT to true,
            )
            val importNfcVCards = buildImportNfcVCards()
            val viewModel = createViewModel(
                savedStateHandle = savedStateHandle,
                importNfcVCards = importNfcVCards,
            )

            viewModel.effects.test {
                viewModel.onAction(Action.AccountSelected(account))
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }

            verify { importNfcVCards(account, payload) }
            assertEquals(
                true,
                savedStateHandle.get<Boolean>(NfcImportVCardViewModel.KEY_IMPORT_STARTED),
            )
        }

    @Test
    fun import_whenImportedWithAContact_openItAndClose() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val contactLookupUri = Uri.parse("content://com.android.contacts/contacts/lookup/k/1")
            val viewModel = createViewModel(
                importNfcVCards = { _, _ -> flowOf(Result.Imported(contactLookupUri)) },
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.OpenContact(contactLookupUri), awaitItem())
                assertEquals(Effect.Close, awaitItem())
            }
        }

    @Test
    fun import_whenImportedWithoutAContact_close() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel(
                importNfcVCards = { _, _ -> flowOf(Result.Imported(null)) },
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }
        }

    @Test
    fun import_whenFailed_showTheErrorAndClose() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val error = ImportVCardError.NotSupported
            val viewModel = createViewModel(
                importNfcVCards = { _, _ -> flowOf(Result.Failed(error)) },
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.ShowImportError(error), awaitItem())
                assertEquals(Effect.Close, awaitItem())
            }
        }

    @Test
    fun import_whenCanceled_close() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel(
                importNfcVCards = { _, _ -> flowOf(Result.Canceled) },
            )

            viewModel.effects.test {
                viewModel.onAction(Action.ScreenResumed)
                advanceUntilIdle()
                assertEquals(Effect.Close, awaitItem())
            }
        }

    private fun buildSavedStateHandle(vararg extra: Pair<String, Any?>): SavedStateHandle {
        return SavedStateHandle(
            mapOf(NfcImportVCardViewModel.KEY_PAYLOAD to payload) + extra,
        )
    }

    private fun buildAccounts(count: Int): List<AccountDisplayModel> {
        return List(count) {
            AccountDisplayModelFactory.build(name = "Account $it")
        }
    }

    private fun buildAccountsRepository(
        accounts: Flow<List<AccountDisplayModel>?>,
    ): AccountsRepository {
        return mockk {
            every { observeAccounts(any()) } returns accounts
        }
    }

    private fun buildImportNfcVCards(): ImportNfcVCards {
        return mockk<ImportNfcVCards> {
            every { this@mockk.invoke(any(), any()) } returns emptyFlow()
        }
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = buildSavedStateHandle(),
        accountsRepository: AccountsRepository =
            buildAccountsRepository(flowOf(buildAccounts(count = 1))),
        importNfcVCards: ImportNfcVCards = { _, _ -> emptyFlow() },
    ): NfcImportVCardViewModel {
        return NfcImportVCardViewModel(
            savedStateHandle = savedStateHandle,
            accountsRepository = accountsRepository,
            importNfcVCards = importNfcVCards,
        )
    }
}
