package com.android.contacts.ui.interactions.deletion.screen

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.domain.contacts.usecase.GetContactDeletionInfo
import com.android.contacts.tests.MainDispatcherRule
import com.android.contacts.ui.interactions.deletion.screen.mapper.ContactDeletionUiStateMapper
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionAction as Action
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionEffect as Effect
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class ContactDeletionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getContactDeletionInfo = mockk<GetContactDeletionInfo>()
    private val uiStateMapper = mockk<ContactDeletionUiStateMapper>()

    @Before
    fun setUp() {
        coEvery { getContactDeletionInfo(any()) } returns INFO
        every { uiStateMapper.map(INFO) } returns CONFIRMING
    }

    @Test
    fun whenContactIdsAreMissing_close() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel(contactIds = null)

        subject.effects.test {
            assertEquals(Effect.Close, awaitItem())
        }
        assertEquals(State.Loading, subject.uiState.value)
        coVerify(exactly = 0) { getContactDeletionInfo(any()) }
    }

    @Test
    fun whenContactIdsAreEmpty_close() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel(contactIds = longArrayOf())

        subject.effects.test {
            assertEquals(Effect.Close, awaitItem())
        }
        coVerify(exactly = 0) { getContactDeletionInfo(any()) }
    }

    @Test
    fun beforeLoading_isLoading() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()

        assertEquals(State.Loading, subject.uiState.value)
    }

    @Test
    fun whenLoaded_showsTheMappedConfirmation() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        advanceUntilIdle()

        assertEquals(CONFIRMING, subject.uiState.value)
        coVerify { getContactDeletionInfo(CONTACT_IDS.toList()) }
    }

    @Test
    fun whenNothingIsFound_close() = runTest(mainDispatcherRule.testDispatcher) {
        coEvery { getContactDeletionInfo(any()) } returns null
        val subject = createViewModel()

        subject.effects.test {
            advanceUntilIdle()
            assertEquals(Effect.Close, awaitItem())
        }
        assertEquals(State.Loading, subject.uiState.value)
    }

    @Test
    fun onConfirmClicked_deletesTheFoundContacts() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        advanceUntilIdle()

        subject.effects.test {
            subject.onAction(Action.ConfirmClicked)
            assertEquals(
                Effect.Delete(contactUris = INFO.contactUris, names = INFO.names),
                awaitItem(),
            )
        }
    }

    @Test
    fun onConfirmClickWithoutContactUris_close() = runTest(mainDispatcherRule.testDispatcher) {
        val info = INFO.copy(contactUris = emptyList())
        coEvery { getContactDeletionInfo(any()) } returns info
        every { uiStateMapper.map(info) } returns CONFIRMING
        val subject = createViewModel()
        advanceUntilIdle()

        subject.effects.test {
            subject.onAction(Action.ConfirmClicked)
            assertEquals(Effect.Close, awaitItem())
        }
    }

    @Test
    fun onConfirmClickBeforeLoading_doesNothing() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()

        subject.effects.test {
            subject.onAction(Action.ConfirmClicked)
            expectNoEvents()
        }
    }

    @Test
    fun onDismissed_close() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        advanceUntilIdle()

        subject.effects.test {
            subject.onAction(Action.Dismissed)
            assertEquals(Effect.Close, awaitItem())
        }
    }

    private fun createViewModel(contactIds: LongArray? = CONTACT_IDS) = ContactDeletionViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(ContactDeletionViewModel.EXTRA_CONTACT_IDS to contactIds),
        ),
        getContactDeletionInfo = getContactDeletionInfo,
        uiStateMapper = uiStateMapper,
    )

    private companion object {
        val CONTACT_IDS = longArrayOf(1L, 2L)
        val INFO = ContactDeletionInfo(
            contactUris = listOf(mockk<Uri>(), mockk<Uri>()),
            names = listOf("Ada", "Grace"),
            writableCount = 2,
            readOnlyCount = 0,
        )
        val CONFIRMING = State.Confirming(
            messageRes = R.string.batch_delete_confirmation,
            positiveButtonRes = R.string.deleteConfirmation_positive_button,
        )
    }
}
