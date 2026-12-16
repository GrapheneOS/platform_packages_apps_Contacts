package com.android.contacts.ui.home.screen.delegate

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.tests.factory.ContactItemFactory
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.model.HomeAction.Selection as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeContentState
import com.android.contacts.ui.home.screen.model.HomeEffect as Effect
import com.android.contacts.ui.home.screen.model.HomeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class HomeSelectionDelegateTest {

    private val holder = HomeStateHolder(SavedStateHandle())
    private val content = MutableStateFlow<HomeContentState>(READY)

    private val subject = HomeSelectionDelegateImpl(holder)

    private val state: HomeState get() = holder.state.value

    @Before
    fun setUp() {
        subject.bind(content)
    }

    // Long click

    @Test
    fun onAction_withContactLongClick_selectsTheContact() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        assertEquals(setOf(CONTACT_1.key), state.selectedKeys)
    }

    @Test
    fun onAction_withSelectedContactLongClick_deselectsTheContact() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))

        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        assertEquals(setOf(CONTACT_2.key), state.selectedKeys)
    }

    // Click

    @Test
    fun onContactClick_withoutSelection_isNotASelectionClick() {
        val isSelectionClick = subject.onContactClick(CONTACT_1.key)

        assertFalse(isSelectionClick)
        assertEquals(HomeState(), state)
    }

    @Test
    fun onContactClick_whileSelecting_togglesTheContact() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        assertTrue(subject.onContactClick(CONTACT_2.key))
        assertEquals(setOf(CONTACT_1.key, CONTACT_2.key), state.selectedKeys)

        assertTrue(subject.onContactClick(CONTACT_1.key))
        assertEquals(setOf(CONTACT_2.key), state.selectedKeys)
    }

    @Test
    fun onContactClick_withOnlyRemovedContactsSelected_isNotASelectionClick() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        content.value = READY.copy(contacts = listOf(CONTACT_2, CONTACT_3))

        assertFalse(subject.onContactClick(CONTACT_2.key))
        assertEquals(setOf(CONTACT_1.key), state.selectedKeys)
    }

    @Test
    fun onContactClick_whileLoading_isNotASelectionClick() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        content.value = HomeContentState.Loading

        assertFalse(subject.onContactClick(CONTACT_2.key))
    }

    // Cancel and clear

    @Test
    fun onAction_withCancelClick_clearsTheSelection() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.DeleteClicked)

        subject.onAction(Action.CancelClicked)

        assertEquals(HomeState(), state)
    }

    @Test
    fun clear_clearsTheSelectionAndTheDeleteConfirmation() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.DeleteClicked)

        subject.clear()

        assertEquals(HomeState(), state)
    }

    @Test
    fun clear_keepsTheActiveFilters() {
        val filtered = HomeState(activeFilters = setOf(HomeContactsFilter.PHONE_CONTACTS))
        holder.update { filtered }
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        subject.clear()

        assertEquals(filtered, state)
    }

    // Select all

    @Test
    fun onAction_withSelectAllClick_selectsEveryContact() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        subject.onAction(Action.SelectAllClicked)

        assertEquals(CONTACTS.map { it.key }.toSet(), state.selectedKeys)
    }

    @Test
    fun onAction_withSelectAllClickWhileLoading_doesNothing() {
        content.value = HomeContentState.Loading

        subject.onAction(Action.SelectAllClicked)

        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withSelectAllClickWithoutContacts_doesNothing() {
        content.value = READY.copy(contacts = emptyList())

        subject.onAction(Action.SelectAllClicked)

        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withSelectAllClickBeforeBinding_doesNothing() {
        val unbound = HomeSelectionDelegateImpl(holder)

        unbound.onAction(Action.SelectAllClicked)

        assertEquals(HomeState(), state)
    }

    @Test
    fun bind_whenAlreadyBound_keepsTheFirstContent() {
        subject.bind(MutableStateFlow(READY.copy(contacts = emptyList())))

        subject.onAction(Action.SelectAllClicked)

        assertEquals(CONTACTS.map { it.key }.toSet(), state.selectedKeys)
    }

    // Share

    @Test
    fun onAction_withShareClick_sharesTheSelectedContactsWithLookupKeys() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_3.key))

        holder.effects.test {
            subject.onAction(Action.ShareClicked)

            assertEquals(Effect.ShareContacts(listOf("lookup-1", "lookup-3")), awaitItem())
        }
        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withShareClickWithoutLookupKeys_onlyClearsTheSelection() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))

        holder.effects.test {
            subject.onAction(Action.ShareClicked)

            expectNoEvents()
        }
        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withShareClickForRemovedContacts_onlyClearsTheSelection() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        content.value = READY.copy(contacts = listOf(CONTACT_2))

        holder.effects.test {
            subject.onAction(Action.ShareClicked)

            expectNoEvents()
        }
        assertEquals(HomeState(), state)
    }

    // Delete

    @Test
    fun onAction_withDeleteClick_confirmsTheSelection() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        subject.onAction(Action.DeleteClicked)

        assertEquals(
            HomeState(
                selectedKeys = setOf(CONTACT_1.key),
                deleteConfirmationKeys = setOf(CONTACT_1.key),
            ),
            state,
        )
    }

    @Test
    fun onAction_withDeleteClick_confirmsOnlyTheContactsStillInTheList() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))
        content.value = READY.copy(contacts = listOf(CONTACT_2, CONTACT_3))

        subject.onAction(Action.DeleteClicked)

        assertEquals(setOf(CONTACT_2.key), state.deleteConfirmationKeys)
    }

    @Test
    fun onAction_withDeleteClickWithOnlyRemovedContactsSelected_doesNothing() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        content.value = READY.copy(contacts = listOf(CONTACT_2, CONTACT_3))

        subject.onAction(Action.DeleteClicked)

        assertEquals(HomeState(selectedKeys = setOf(CONTACT_1.key)), state)
    }

    @Test
    fun onAction_withLongClickAfterTheConfirmedContactIsRemoved_doesNotConfirmTheNewSelection() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.DeleteClicked)
        content.value = READY.copy(contacts = listOf(CONTACT_2, CONTACT_3))

        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))

        // The removed contact is dropped from the selection too
        assertEquals(HomeState(selectedKeys = setOf(CONTACT_2.key)), state)
    }

    @Test
    fun onAction_withSelectAllClick_dismissesTheDeleteConfirmation() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.DeleteClicked)

        subject.onAction(Action.SelectAllClicked)

        assertEquals(HomeState(selectedKeys = CONTACTS.mapTo(mutableSetOf()) { it.key }), state)
    }

    @Test
    fun onAction_withDeleteDismissed_hidesTheDeleteConfirmationAndKeepsTheSelection() {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.DeleteClicked)

        subject.onAction(Action.DeleteDismissed)

        assertEquals(HomeState(selectedKeys = setOf(CONTACT_1.key)), state)
    }

    @Test
    fun onAction_withDeleteConfirmed_deletesTheSelectedLocalContacts() = runTest {
        content.value = READY.copy(contacts = CONTACTS + DIRECTORY_CONTACT)
        subject.onAction(Action.ContactLongClicked(CONTACT_3.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(DIRECTORY_CONTACT.key))
        subject.onAction(Action.DeleteClicked)

        holder.effects.test {
            subject.onAction(Action.DeleteConfirmed)

            assertEquals(
                Effect.DeleteContacts(
                    contactIds = listOf(1L, 3L),
                    names = listOf(CONTACT_1.name, CONTACT_3.name),
                ),
                awaitItem(),
            )
        }
        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withDeleteConfirmedAfterAConfirmedContactIsRemoved_deletesNothing() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))
        subject.onAction(Action.DeleteClicked)
        content.value = READY.copy(contacts = listOf(CONTACT_2, CONTACT_3))

        holder.effects.test {
            subject.onAction(Action.DeleteConfirmed)

            expectNoEvents()
        }
        assertEquals(HomeState(selectedKeys = setOf(CONTACT_1.key, CONTACT_2.key)), state)
    }

    @Test
    fun onAction_withDeleteConfirmedWithoutConfirmation_deletesNothing() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        holder.effects.test {
            subject.onAction(Action.DeleteConfirmed)

            expectNoEvents()
        }
        assertEquals(HomeState(selectedKeys = setOf(CONTACT_1.key)), state)
    }

    @Test
    fun onAction_withDeleteConfirmedForDirectoryContactsOnly_onlyClearsTheSelection() = runTest {
        content.value = READY.copy(contacts = CONTACTS + DIRECTORY_CONTACT)
        subject.onAction(Action.ContactLongClicked(DIRECTORY_CONTACT.key))
        subject.onAction(Action.DeleteClicked)

        holder.effects.test {
            subject.onAction(Action.DeleteConfirmed)

            expectNoEvents()
        }
        assertEquals(HomeState(), state)
    }

    // Link

    @Test
    fun onAction_withLinkClick_linksTheSelectedContacts() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
        subject.onAction(Action.ContactLongClicked(CONTACT_2.key))

        holder.effects.test {
            subject.onAction(Action.LinkClicked)

            assertEquals(Effect.LinkContacts(listOf(1L, 2L)), awaitItem())
        }
        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withLinkClickForOneContact_onlyClearsTheSelection() = runTest {
        subject.onAction(Action.ContactLongClicked(CONTACT_1.key))

        holder.effects.test {
            subject.onAction(Action.LinkClicked)

            expectNoEvents()
        }
        assertEquals(HomeState(), state)
    }

    @Test
    fun onAction_withLinkClickForOneLocalAndOneDirectoryContact_onlyClearsTheSelection() =
        runTest {
            content.value = READY.copy(contacts = CONTACTS + DIRECTORY_CONTACT)
            subject.onAction(Action.ContactLongClicked(CONTACT_1.key))
            subject.onAction(Action.ContactLongClicked(DIRECTORY_CONTACT.key))

            holder.effects.test {
                subject.onAction(Action.LinkClicked)

                expectNoEvents()
            }
            assertEquals(HomeState(), state)
        }

    private companion object {
        val CONTACT_1 = ContactItemFactory.build(key = ContactItemKey.Local(1L), name = "Ann")
            .copy(lookupKey = "lookup-1")
        val CONTACT_2 = ContactItemFactory.build(key = ContactItemKey.Local(2L), name = "Bob")
        val CONTACT_3 = ContactItemFactory.build(key = ContactItemKey.Local(3L), name = "Cid")
            .copy(lookupKey = "lookup-3")
        val CONTACTS = listOf(CONTACT_1, CONTACT_2, CONTACT_3)

        val DIRECTORY_CONTACT = ContactItemFactory.build(
            key = ContactItemKey.Directory(directoryId = 1L, id = 4L, lookupKey = "lookup-4"),
            name = "Dan",
        )

        val READY = HomeContentState.Ready(
            contacts = CONTACTS,
            accounts = emptyList(),
            canCreateContact = true,
        )
    }
}
