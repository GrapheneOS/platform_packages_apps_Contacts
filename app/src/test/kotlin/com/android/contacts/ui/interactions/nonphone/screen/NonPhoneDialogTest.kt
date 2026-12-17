package com.android.contacts.ui.interactions.nonphone.screen

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_ADD_TO_CONTACTS_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_CLOSE_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_DIALOG_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_NUMBER_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneAction as Action
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneUiState as State
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class NonPhoneDialogTest {

    private val fakeUiStateFlow = MutableStateFlow<State>(State.Showing(PHONE_NUMBER))
    private val screenModel = mockk<NonPhoneScreenModel>(relaxed = true)
    private val effectHandler = mockk<NonPhoneEffectHandler>(relaxed = true)

    @Before
    fun setup() {
        every { screenModel.uiState } returns fakeUiStateFlow
    }

    @Test
    fun showsDialogWithPhoneNumber() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(NON_PHONE_DIALOG_TEST_TAG).assertIsDisplayed()
        onNodeWithTag(NON_PHONE_NUMBER_TEST_TAG)
            .assertIsDisplayed()
            .assertTextEquals(PHONE_NUMBER)
    }

    @Test
    fun whenHidden_showsNothing() = runComposeUiTest {
        fakeUiStateFlow.value = State.Hidden
        setScreenContent()

        onNodeWithTag(NON_PHONE_DIALOG_TEST_TAG).assertDoesNotExist()
        onNodeWithTag(NON_PHONE_NUMBER_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun clickingAddToContacts_sendsAction() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(NON_PHONE_ADD_TO_CONTACTS_BUTTON_TEST_TAG).performClick()

        verify { screenModel.onAction(Action.AddToContactsClicked) }
    }

    @Test
    fun clickingClose_sendsDismissAction() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(NON_PHONE_CLOSE_BUTTON_TEST_TAG).performClick()

        verify { screenModel.onAction(Action.Dismissed) }
    }

    private fun ComposeUiTest.setScreenContent() {
        setContent {
            NonPhoneDialog(
                effectHandler = effectHandler,
                screenModel = screenModel,
            )
        }
    }

    private companion object {
        const val PHONE_NUMBER = "+15550100"
    }
}
