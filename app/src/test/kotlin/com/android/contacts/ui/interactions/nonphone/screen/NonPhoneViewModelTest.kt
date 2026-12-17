package com.android.contacts.ui.interactions.nonphone.screen

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneAction
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneEffect
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneUiState
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class NonPhoneViewModelTest {

    @Before
    fun setUp() {
        mockkStatic(Uri::class)
        val uriStringSlot = slot<String>()
        every { Uri.parse(capture(uriStringSlot)) } returns
            mockk<Uri>(relaxed = true) {
                every { scheme } answers {
                    uriStringSlot.captured.split(":").firstOrNull()
                }
                every { schemeSpecificPart } answers {
                    uriStringSlot.captured.split(":").getOrNull(1)
                }
            }
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun whenTheDataIsMissing_close() = runTest {
        val subject = createViewModel(data = null)

        assertEquals(NonPhoneUiState.Hidden, subject.uiState.value)
        subject.effects.test {
            assertEquals(NonPhoneEffect.Close, awaitItem())
        }
    }

    @Test
    fun whenTheSchemeIsNotTel_close() = runTest {
        val subject = createViewModel(data = "mailto:user@example.org".toUri())

        assertEquals(NonPhoneUiState.Hidden, subject.uiState.value)
        subject.effects.test {
            assertEquals(NonPhoneEffect.Close, awaitItem())
        }
    }

    @Test
    fun whenThePhoneNumberIsBlank_close() = runTest {
        val subject = createViewModel(data = "tel: ".toUri())

        assertEquals(NonPhoneUiState.Hidden, subject.uiState.value)
        subject.effects.test {
            assertEquals(NonPhoneEffect.Close, awaitItem())
        }
    }

    @Test
    fun whenThePhoneNumberIsValid_showIt() = runTest {
        val subject = createViewModel(data = "tel:$PHONE_NUMBER".toUri())

        assertEquals(NonPhoneUiState.Showing(PHONE_NUMBER), subject.uiState.value)
        subject.effects.test {
            expectNoEvents()
        }
    }

    @Test
    fun onAddToContactsClicked_addToContacts() = runTest {
        val subject = createViewModel(data = "tel:$PHONE_NUMBER".toUri())

        subject.effects.test {
            subject.onAction(NonPhoneAction.AddToContactsClicked)
            assertEquals(NonPhoneEffect.AddToContacts(PHONE_NUMBER), awaitItem())
        }
    }

    @Test
    fun onAddToContactsClickWithoutPhoneNumber_doNothing() = runTest {
        val subject = createViewModel(data = null)

        subject.effects.test {
            assertEquals(NonPhoneEffect.Close, awaitItem())
            subject.onAction(NonPhoneAction.AddToContactsClicked)
            expectNoEvents()
        }
    }

    @Test
    fun onDismissed_close() = runTest {
        val subject = createViewModel(data = "tel:$PHONE_NUMBER".toUri())

        subject.effects.test {
            subject.onAction(NonPhoneAction.Dismissed)
            assertEquals(NonPhoneEffect.Close, awaitItem())
        }
    }

    private fun createViewModel(data: Uri?) = NonPhoneViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(NonPhoneViewModel.EXTRA_DATA to data),
        ),
    )

    private companion object {
        const val PHONE_NUMBER = "+15550100"
    }
}
