package com.android.contacts.ui.home.screen

import android.net.Uri
import android.os.Bundle
import android.view.KeyCharacterMap
import android.view.KeyEvent
import app.cash.turbine.test
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.ui.home.model.HomeRequest
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeEffect as Effect
import com.android.contacts.ui.home.screen.model.HomeState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelActionTest : BaseHomeViewModelTest() {

    // Navigation

    @Test
    fun onAction_withSearchClick_opensTheSearch() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.SearchClicked)

            assertEquals(Effect.OpenSearch(query = null, requestFocus = true), awaitItem())
        }
    }

    @Test
    fun onAction_withSettingsClick_opensTheSettings() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.SettingsClicked)

            assertEquals(Effect.OpenSettings, awaitItem())
        }
    }

    @Test
    fun onAction_withImportClick_opensTheImport() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.ImportClicked)

            assertEquals(Effect.OpenImport, awaitItem())
        }
    }

    @Test
    fun onAction_withAccountsClick_opensTheAccountFilterWithTheCurrentFilter() = runTest {
        accountFilter.value = ACCOUNT_FILTER
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.AccountsClicked)

            assertEquals(Effect.OpenAccountFilter(ACCOUNT_FILTER), awaitItem())
        }
    }

    @Test
    fun onAction_withAccountsClickBeforeTheFilterLoads_opensTheAccountFilterWithAll() = runTest {
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.AccountsClicked)

            assertEquals(Effect.OpenAccountFilter(ContactsAccountFilter.All), awaitItem())
        }
    }

    @Test
    fun onAction_withGroupsClickForAllAccounts_opensGroupsWithoutAnAccount() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.GroupsClicked)

            assertEquals(Effect.OpenGroups(account = null), awaitItem())
        }
    }

    @Test
    fun onAction_withGroupsClickForOneAccount_opensGroupsForThatAccount() = runTest {
        accountFilter.value = ACCOUNT_FILTER
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.GroupsClicked)

            assertEquals(Effect.OpenGroups(account = ACCOUNT), awaitItem())
        }
    }

    @Test
    fun onAction_withCreateClickForAllAccounts_createsAContactWithoutAnAccount() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.CreateClicked)

            assertEquals(Effect.CreateContact(account = null), awaitItem())
        }
    }

    @Test
    fun onAction_withCreateClickForOneAccount_createsAContactInThatAccount() = runTest {
        accountFilter.value = ACCOUNT_FILTER
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.Navigation.CreateClicked)

            assertEquals(Effect.CreateContact(account = ACCOUNT), awaitItem())
        }
    }

    // Requests

    @Test
    fun onAction_withShowAllContactsRequest_showsAllContactsWithoutFilters() = runTest {
        accountFilter.value = ACCOUNT_FILTER
        val viewModel = loadedViewModel()
        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.EMAIL_CONTACTS))

        viewModel.onAction(Action.RequestReceived(HomeRequest.Internal.ShowAllContacts))
        advanceUntilIdle()

        assertEquals(HomeState(), uiStateMapper.lastState)
        assertEquals(ContactsAccountFilter.All, uiStateMapper.lastAccountFilter)
        coVerify { accountFilterRepository.save(ContactsAccountFilter.All) }
        verify { selectionDelegate.clear() }
        verify { syncDelegate.cancel() }
    }

    @Test
    fun onAction_withShowContactsWithPhonesRequest_showsAllContactsWithPhones() = runTest {
        accountFilter.value = ACCOUNT_FILTER
        val viewModel = loadedViewModel()
        viewModel.onAction(Action.FilterToggled(HomeContactsFilter.EMAIL_CONTACTS))

        viewModel.onAction(Action.RequestReceived(HomeRequest.Internal.ShowContactsWithPhones))
        advanceUntilIdle()

        assertEquals(
            HomeState(activeFilters = setOf(HomeContactsFilter.PHONE_CONTACTS)),
            uiStateMapper.lastState,
        )
        assertEquals(ContactsAccountFilter.All, uiStateMapper.lastAccountFilter)
        coVerify { accountFilterRepository.save(ContactsAccountFilter.All) }
        verify { selectionDelegate.clear() }
        verify { syncDelegate.cancel() }
    }

    @Test
    fun onAction_withSearchRequest_opensTheSearchWithTheQuery() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.RequestReceived(HomeRequest.Internal.Search("ann")))

            assertEquals(Effect.OpenSearch(query = "ann", requestFocus = false), awaitItem())
        }
    }

    @Test
    fun onAction_withSearchRequestWithoutQuery_opensAFocusedSearch() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.RequestReceived(HomeRequest.Internal.Search(null)))

            assertEquals(Effect.OpenSearch(query = null, requestFocus = true), awaitItem())
        }
    }

    // Account filter

    @Test
    fun onAction_withAccountFilterPicked_savesTheFilter() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(Action.AccountFilterPicked(ACCOUNT_FILTER))
        advanceUntilIdle()

        coVerify { accountFilterRepository.save(ACCOUNT_FILTER) }
        assertEquals(ACCOUNT_FILTER, uiStateMapper.lastAccountFilter)
    }

    @Test
    fun onAction_withAccountFilterPicked_clearsTheSelectionAndCancelsTheRefresh() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(Action.AccountFilterPicked(ACCOUNT_FILTER))

        verifyOrder {
            selectionDelegate.clear()
            syncDelegate.cancel()
        }
    }

    // Contact clicks

    @Test
    fun onAction_withContactClick_opensTheContact() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.ContactClicked(CONTACT_2.key))

            assertEquals(
                Effect.OpenContact(Uri.parse("content://com.android.contacts/contacts/2")),
                awaitItem(),
            )
        }
    }

    @Test
    fun onAction_withContactClickWhileSelecting_doesNotOpenTheContact() = runTest {
        every { selectionDelegate.onContactClick(CONTACT_1.key) } returns true
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.ContactClicked(CONTACT_1.key))
            advanceUntilIdle()

            expectNoEvents()
        }
        verify { selectionDelegate.onContactClick(CONTACT_1.key) }
    }

    // Delegated actions

    @Test
    fun onAction_withSelectionActions_delegatesToTheSelection() = runTest {
        val viewModel = loadedViewModel()
        val actions = listOf(
            Action.Selection.ContactLongClicked(CONTACT_1.key),
            Action.Selection.CancelClicked,
            Action.Selection.SelectAllClicked,
            Action.Selection.ShareClicked,
            Action.Selection.DeleteClicked,
            Action.Selection.DeleteConfirmed,
            Action.Selection.DeleteDismissed,
            Action.Selection.LinkClicked,
        )

        actions.forEach(viewModel::onAction)

        actions.forEach { action -> verify { selectionDelegate.onAction(action) } }
    }

    @Test
    fun onAction_withGroupEventsAction_delegatesToTheGroupEvents() = runTest {
        val viewModel = loadedViewModel()
        val action = Action.GroupEvents.UndoGroupDeletionClicked(GroupDeletion(Bundle()))

        viewModel.onAction(action)

        verify { groupEventsDelegate.onAction(action) }
    }

    @Test
    fun onAction_withSyncActions_delegatesToTheSync() = runTest {
        val viewModel = loadedViewModel()
        val actions = listOf(
            Action.Sync.Refreshed,
            Action.Sync.EnableSyncClicked,
            Action.Sync.SyncOffDismissClicked,
            Action.Sync.EnableSyncConfirmed,
            Action.Sync.EnableSyncDismissed,
        )

        actions.forEach(viewModel::onAction)

        actions.forEach { action -> verify { syncDelegate.onAction(action) } }
    }

    // Key input

    @Test
    fun onKeyDown_withATypedCharacter_opensTheSearchWithIt() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code))

            assertTrue(handled)
            assertEquals(Effect.OpenSearch(query = "a", requestFocus = true), awaitItem())
        }
    }

    @Test
    fun onKeyDown_withTheSearchKey_opensAFocusedSearch() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_SEARCH))

            assertTrue(handled)
            assertEquals(Effect.OpenSearch(query = null, requestFocus = true), awaitItem())
        }
    }

    @Test
    fun onKeyDown_withCtrlF_opensAFocusedSearch() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(
                keyEvent(KeyEvent.KEYCODE_F, char = 'f'.code, ctrl = true),
            )

            assertTrue(handled)
            assertEquals(Effect.OpenSearch(query = null, requestFocus = true), awaitItem())
        }
    }

    @Test
    fun onKeyDown_withFurtherKeys_opensTheSearchOnlyOnce() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertTrue(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code)))
            assertTrue(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_B, char = 'b'.code)))

            assertEquals(Effect.OpenSearch(query = "a", requestFocus = true), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_afterTheScreenRestarts_opensTheSearchAgain() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code))
            assertEquals(Effect.OpenSearch(query = "a", requestFocus = true), awaitItem())

            viewModel.onAction(Action.ScreenStopped)
            viewModel.onAction(Action.ScreenStarted)
            viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_B, char = 'b'.code))

            assertEquals(Effect.OpenSearch(query = "b", requestFocus = true), awaitItem())
        }
    }

    @Test
    fun onKeyDown_withARepeatedKey_isHandledWithoutOpeningTheSearch() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(
                keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code, repeat = 1),
            )

            assertTrue(handled)
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_withCtrlShortcut_isNotHandled() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(
                keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code, ctrl = true),
            )

            assertFalse(handled)
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_withMetaShortcut_isNotHandled() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            val handled = viewModel.onKeyDown(
                keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code, meta = true),
            )

            assertFalse(handled)
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_withANonPrintingKey_isNotHandled() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_DPAD_DOWN)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_withWhitespace_isNotHandled() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_SPACE, char = ' '.code)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_withADeadKey_isNotHandled() = runTest {
        val viewModel = loadedViewModel()
        val deadKey = '`'.code or KeyCharacterMap.COMBINING_ACCENT

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_GRAVE, char = deadKey)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_whileSelecting_isNotHandled() = runTest {
        uiStateMapper.mappedContent = MAPPED_CONTENT.copy(isSelecting = true)
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code)))
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_SEARCH)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_whileTheDeleteConfirmationIsVisible_isNotHandled() = runTest {
        uiStateMapper.mappedContent = MAPPED_CONTENT.copy(deleteConfirmationMessage = "Delete?")
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_whileTheEnableSyncConfirmationIsVisible_isNotHandled() = runTest {
        uiStateMapper.mappedContent = MAPPED_CONTENT.copy(isEnableSyncConfirmationVisible = true)
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            assertFalse(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code)))
            expectNoEvents()
        }
    }

    @Test
    fun onKeyDown_whileLoading_opensTheSearch() = runTest {
        val viewModel = createViewModel()

        viewModel.effects.test {
            assertTrue(viewModel.onKeyDown(keyEvent(KeyEvent.KEYCODE_A, char = 'a'.code)))
            assertEquals(Effect.OpenSearch(query = "a", requestFocus = true), awaitItem())
        }
    }
}
