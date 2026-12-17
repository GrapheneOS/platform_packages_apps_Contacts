package com.android.contacts.ui.contactdetails.screen.contactdetailsviewmodel

import android.os.Bundle
import app.cash.turbine.test
import com.android.contacts.data.contactdetails.model.ContactDetailsResult
import com.android.contacts.data.contactdetails.model.ContactLinkOperation
import com.android.contacts.data.contactdetails.model.DirectoryContactPrefill
import com.android.contacts.data.telecom.model.PhoneAccountId
import com.android.contacts.domain.contactdetails.model.ContactEntryAction
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.tests.factory.contactCapabilities
import com.android.contacts.tests.factory.contactDetails
import com.android.contacts.ui.contactdetails.ContactDetailsActivity
import com.android.contacts.ui.contactdetails.screen.model.CallingSimSelection
import com.android.contacts.ui.contactdetails.screen.model.ContactDetailsAction
import com.android.contacts.ui.contactdetails.screen.model.ContactDetailsEffect
import com.android.contacts.ui.contactdetails.screen.model.ContactDetailsNavEvent
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ContactDetailsViewModelActionTest : BaseContactDetailsViewModelTest() {

    @Test
    fun onAction_withBackClicked_closesTheScreen() = runTest {
        val viewModel = createViewModel()

        viewModel.navigationEvents.test {
            viewModel.onAction(ContactDetailsAction.BackClicked)

            assertEquals(ContactDetailsNavEvent.Close, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withStarClicked_starsTheContact() = runTest {
        val viewModel = createViewModel().bindContact()
        viewModel.uiState.test {
            awaitItem()
            emitLoaded()
            awaitItem()

            viewModel.onAction(ContactDetailsAction.StarClicked)
            advanceUntilIdle()

            coVerify { contactActionsRepository.setStarred(LOOKUP_URI, true) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withStarClickOnAStarredContact_removesTheStar() = runTest {
        val viewModel = loadedViewModel(contactDetails(isStarred = true))

        viewModel.onAction(ContactDetailsAction.StarClicked)
        advanceUntilIdle()

        coVerify { contactActionsRepository.setStarred(LOOKUP_URI, false) }
    }

    @Test
    fun onAction_withStarClickBeforeTheContactLoads_doesNothing() = runTest {
        val viewModel = createViewModel().bindContact()

        viewModel.onAction(ContactDetailsAction.StarClicked)
        advanceUntilIdle()

        coVerify(exactly = 0) { contactActionsRepository.setStarred(any(), any()) }
    }

    @Test
    fun onAction_withEditClicked_cachesTheContactAndOpensTheEditor() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.EditClicked)

            assertEquals(editContactEffect(), awaitItem())
            verify { contactDetailsRepository.cacheContact(loadedContact) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withAddDetailsClicked_opensTheEditor() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.AddDetailsClicked)

            assertEquals(editContactEffect(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withMenuClicks_emitsTheMatchingHostEffects() = runTest {
        val viewModel = loadedViewModel(
            details = contactDetails(
                contactId = 7L,
                lookupUri = LOOKUP_URI,
                customRingtone = "content://tone/1",
            ),
        )

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.DeleteClicked)
            assertEquals(ContactDetailsEffect.ConfirmDelete(7L), awaitItem())

            viewModel.onAction(ContactDetailsAction.ShareClicked)
            assertEquals(ContactDetailsEffect.ShareContact("lookup-key"), awaitItem())

            viewModel.onAction(ContactDetailsAction.RingtoneClicked)
            assertEquals(ContactDetailsEffect.PickRingtone("content://tone/1"), awaitItem())

            viewModel.onAction(ContactDetailsAction.JoinClicked)
            assertEquals(ContactDetailsEffect.PickJoinTarget(CONTACT_ID_UNDER_TEST), awaitItem())

            viewModel.onAction(ContactDetailsAction.LinkedContactsClicked)
            assertEquals(ContactDetailsEffect.ViewLinkedContacts(LOOKUP_URI), awaitItem())

            viewModel.onAction(ContactDetailsAction.GroupClicked(11L))
            assertEquals(ContactDetailsEffect.ViewGroupMembers(11L), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withShortcutClicked_asksForAPinnedShortcut() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(ContactDetailsAction.ShortcutClicked)
        advanceUntilIdle()

        verify {
            contactShortcutRepository.requestPinShortcut(
                contactId = CONTACT_ID_UNDER_TEST,
                lookupKey = "lookup-key",
                displayName = any(),
            )
        }
    }

    @Test
    fun onAction_forADirectoryContact_asksTheHostToCopyIt() = runTest {
        val prefill = DirectoryContactPrefill(
            name = "Alex Doe",
            values = emptyList(),
            account = null,
            dataSet = null,
        )
        every { contactDetailsRepository.getDirectoryContactPrefill(loadedContact) } returns prefill
        val viewModel = loadedViewModel(
            details = contactDetails(
                lookupUri = LOOKUP_URI,
                capabilities = contactCapabilities(isDirectoryEntry = true),
            ),
        )

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.EditClicked)

            assertEquals(ContactDetailsEffect.AddDirectoryContact(prefill), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_forAnInvisibleContact_addsItToTheDefaultGroup() = runTest {
        val viewModel = loadedViewModel(
            details = contactDetails(
                lookupUri = LOOKUP_URI,
                capabilities = contactCapabilities(isInvisibleAndAddable = true),
            ),
        )

        viewModel.onAction(ContactDetailsAction.EditClicked)
        advanceUntilIdle()

        verify {
            contactDetailsRepository.addToDefaultGroup(
                loadedContact,
                ContactDetailsActivity::class.java,
            )
        }
    }

    @Test
    fun onAction_withEditClickAfterAFailedReload_usesTheLastLoadedContact() = runTest {
        val viewModel = loadedViewModel()

        results.tryEmit(ContactDetailsResult.Error)
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.EditClicked)

            assertEquals(editContactEffect(), awaitItem())
            verify { contactDetailsRepository.cacheContact(loadedContact) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withEntryClicked_asksTheHostToPerformTheAction() = runTest {
        val action = ContactEntryAction.Call("4155551212")
        val viewModel = createViewModel().bindContact()

        viewModel.effects.test {
            viewModel.onAction(ContactDetailsAction.EntryClicked(action))

            assertEquals(ContactDetailsEffect.PerformEntryAction(action), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withCopyClicked_asksTheHostToCopyTheText() = runTest {
        val viewModel = createViewModel().bindContact()

        viewModel.effects.test {
            viewModel.onAction(
                ContactDetailsAction.CopyClicked(label = "Phone", text = "4155551212")
            )

            assertEquals(
                ContactDetailsEffect.CopyToClipboard(label = "Phone", text = "4155551212"),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withSetDefaultClicked_marksTheDataItemAsDefault() = runTest {
        val viewModel = createViewModel().bindContact()

        viewModel.onAction(ContactDetailsAction.SetDefaultClicked(42L))
        advanceUntilIdle()

        coVerify { contactActionsRepository.setSuperPrimary(42L) }
    }

    @Test
    fun onAction_withClearDefaultClicked_clearsTheDefault() = runTest {
        val viewModel = createViewModel().bindContact()

        viewModel.onAction(ContactDetailsAction.ClearDefaultClicked(42L))
        advanceUntilIdle()

        coVerify { contactActionsRepository.clearPrimary(42L) }
    }

    @Test
    fun onAction_withARingtonePicked_savesIt() = runTest {
        val viewModel = createViewModel().bindContact()

        viewModel.onAction(ContactDetailsAction.RingtonePicked("content://media/ringtone/7"))
        advanceUntilIdle()

        coVerify {
            contactActionsRepository.setRingtone(LOOKUP_URI, "content://media/ringtone/7")
        }
    }

    @Test
    fun onAction_withARingtonePickedBeforeBinding_doesNothing() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(ContactDetailsAction.RingtonePicked(null))
        advanceUntilIdle()

        coVerify(exactly = 0) { contactActionsRepository.setRingtone(any(), any()) }
    }

    @Test
    fun onAction_withACallingSimPicked_writesEveryChoice() = runTest {
        val viewModel = loadedViewModel()
        val first = PhoneAccountId(componentName = "phone/Sim", id = "1")
        val second = PhoneAccountId(componentName = "phone/Sim", id = "2")

        viewModel.onAction(
            ContactDetailsAction.CallingSimPicked(
                listOf(
                    CallingSimSelection(dataId = 1L, accountId = first),
                    CallingSimSelection(dataId = 2L, accountId = second),
                ),
            ),
        )
        advanceUntilIdle()

        coVerify { contactActionsRepository.setPreferredPhoneAccount(1L, first) }
        coVerify { contactActionsRepository.setPreferredPhoneAccount(2L, second) }
    }

    @Test
    fun onAction_withTheCallingSimPickerDismissed_writesNothing() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(ContactDetailsAction.CallingSimClicked)
        viewModel.onAction(ContactDetailsAction.CallingSimDismissed)
        advanceUntilIdle()

        coVerify(exactly = 0) {
            contactActionsRepository.setPreferredPhoneAccount(any(), any())
        }
    }

    @Test
    fun onAction_withSendToVoicemailClicked_togglesTheFlag() = runTest {
        val viewModel = loadedViewModel(contactDetails(isSendToVoicemail = false))

        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        advanceUntilIdle()

        coVerify { contactActionsRepository.setSendToVoicemail(LOOKUP_URI, true) }
    }

    @Test
    fun onAction_withSendToVoicemailClickWhenEnabled_turnsTheFlagOff() = runTest {
        val viewModel = loadedViewModel(contactDetails(isSendToVoicemail = true))

        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        advanceUntilIdle()

        coVerify { contactActionsRepository.setSendToVoicemail(LOOKUP_URI, false) }
    }

    @Test
    fun onAction_withRepeatedStarClicks_togglesFromThePendingValue() = runTest {
        val viewModel = loadedViewModel(contactDetails(isStarred = false))

        viewModel.onAction(ContactDetailsAction.StarClicked)
        viewModel.onAction(ContactDetailsAction.StarClicked)
        advanceUntilIdle()

        coVerifyOrder {
            contactActionsRepository.setStarred(LOOKUP_URI, true)
            contactActionsRepository.setStarred(LOOKUP_URI, false)
        }
    }

    @Test
    fun onAction_withRepeatedSendToVoicemailClicks_togglesFromThePendingValue() = runTest {
        val viewModel = loadedViewModel(contactDetails(isSendToVoicemail = false))

        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        advanceUntilIdle()

        coVerifyOrder {
            contactActionsRepository.setSendToVoicemail(LOOKUP_URI, true)
            contactActionsRepository.setSendToVoicemail(LOOKUP_URI, false)
        }
    }

    @Test
    fun onAction_whenStarringFails_rollsBackThePendingStar() = runTest {
        coEvery {
            contactActionsRepository.setStarred(any(), any())
        } throws SecurityException("not permitted")
        val viewModel = loadedViewModel(contactDetails(isStarred = false))

        viewModel.onAction(ContactDetailsAction.StarClicked)
        advanceUntilIdle()
        viewModel.onAction(ContactDetailsAction.StarClicked)
        advanceUntilIdle()

        coVerify(exactly = 2) { contactActionsRepository.setStarred(LOOKUP_URI, true) }
    }

    @Test
    fun onAction_whenSendToVoicemailFails_rollsBackThePendingFlag() = runTest {
        coEvery {
            contactActionsRepository.setSendToVoicemail(any(), any())
        } throws IllegalStateException("no writable raw contact")
        val viewModel = loadedViewModel(contactDetails(isSendToVoicemail = false))

        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        advanceUntilIdle()
        viewModel.onAction(ContactDetailsAction.SendToVoicemailClicked)
        advanceUntilIdle()

        coVerify(exactly = 2) { contactActionsRepository.setSendToVoicemail(LOOKUP_URI, true) }
    }

    @Test
    fun onAction_withAJoinTargetPicked_joinsTheContacts() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(ContactDetailsAction.JoinTargetPicked(11L))
        advanceUntilIdle()

        coVerify {
            contactActionsRepository.joinContacts(
                contactId = CONTACT_ID_UNDER_TEST,
                otherContactId = 11L,
                callbackActivity = ContactDetailsActivity::class.java,
            )
        }
    }

    @Test
    fun onProcessRestart_withAJoinTargetPicked_waitsForLoadAndJoinsTheContacts() = runTest {
        val viewModel = createViewModel().bindContact()
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onAction(ContactDetailsAction.JoinTargetPicked(11L))
        advanceUntilIdle()

        coVerify(exactly = 0) {
            contactActionsRepository.joinContacts(any(), any(), any())
        }

        emitContactDetailsResult()

        coVerify {
            contactActionsRepository.joinContacts(
                contactId = CONTACT_ID_UNDER_TEST,
                otherContactId = 11L,
                callbackActivity = ContactDetailsActivity::class.java,
            )
        }
    }

    @Test
    fun onAction_withAJoinTargetPicked_showsTheLinkingProgress() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            awaitItem()
            viewModel.onAction(ContactDetailsAction.JoinTargetPicked(11L))

            assertEquals(ContactLinkOperation.LINK, awaitItem().linkProgress)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenAGroupIsDeleted_showsTheGroupDeletedMessage() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(ContactDetailsAction.ScreenStarted)
        advanceUntilIdle()

        viewModel.effects.test {
            groupEvents.notifyDeleted(GROUP_DELETION)
            advanceUntilIdle()

            assertEquals(ContactDetailsEffect.ShowGroupDeleted(GROUP_DELETION), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenAGroupIsDeletedBeforeTheScreenStarts_showsTheMessageOnceStarted() = runTest {
        val viewModel = createViewModel()

        viewModel.effects.test {
            groupEvents.notifyDeleted(GROUP_DELETION)
            advanceUntilIdle()
            expectNoEvents()

            viewModel.onAction(ContactDetailsAction.ScreenStarted)
            advanceUntilIdle()

            assertEquals(ContactDetailsEffect.ShowGroupDeleted(GROUP_DELETION), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenAGroupIsDeletedAfterTheScreenStops_leavesTheDeletionForOthers() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(ContactDetailsAction.ScreenStarted)
        advanceUntilIdle()
        viewModel.onAction(ContactDetailsAction.ScreenStopped)
        advanceUntilIdle()

        viewModel.effects.test {
            groupEvents.notifyDeleted(GROUP_DELETION)
            advanceUntilIdle()

            expectNoEvents()
        }
        groupEvents.deleted.test {
            assertEquals(GROUP_DELETION, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onAction_withUndoGroupDeletionClicked_restoresTheGroup() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(ContactDetailsAction.UndoGroupDeletionClicked(GROUP_DELETION))
        advanceUntilIdle()

        coVerify { groupsRepository.restoreGroup(GROUP_DELETION) }
    }

    private fun editContactEffect(): ContactDetailsEffect {
        return ContactDetailsEffect.EditContact(lookupUri = LOOKUP_URI, photoId = 0L)
    }

    private companion object {
        const val CONTACT_ID_UNDER_TEST = 7L
        val GROUP_DELETION = GroupDeletion(undoData = Bundle())
    }
}
