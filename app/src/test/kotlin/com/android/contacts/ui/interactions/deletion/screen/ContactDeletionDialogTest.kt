package com.android.contacts.ui.interactions.deletion.screen

import android.content.Context
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.android.contacts.R
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_CANCEL_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_CONFIRM_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_DIALOG_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_MESSAGE_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionAction as Action
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionEffect as Effect
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class ContactDeletionDialogTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fakeUiStateFlow = MutableStateFlow<State>(CONFIRMING)
    private val fakeEffects = MutableSharedFlow<Effect>(extraBufferCapacity = 1)
    private val screenModel = mockk<ContactDeletionScreenModel>(relaxed = true)
    private val effectHandler = mockk<ContactDeletionEffectHandler>(relaxed = true)

    @Before
    fun setUp() {
        every { screenModel.uiState } returns fakeUiStateFlow
        every { screenModel.effects } returns fakeEffects
    }

    @Test
    fun whenConfirming_showsMessageAndButtons() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(CONTACT_DELETION_DIALOG_TEST_TAG).assertIsDisplayed()
        onNodeWithTag(CONTACT_DELETION_MESSAGE_TEST_TAG)
            .assertIsDisplayed()
            .assertTextEquals(context.getString(R.string.readOnlyContactWarning))
        onNodeWithTag(CONTACT_DELETION_CONFIRM_BUTTON_TEST_TAG)
            .assertIsDisplayed()
        onNodeWithTag(CONTACT_DELETION_CANCEL_BUTTON_TEST_TAG)
            .assertIsDisplayed()
    }

    @Test
    fun whenLoading_showsNothing() = runComposeUiTest {
        fakeUiStateFlow.value = State.Loading
        setScreenContent()

        onNodeWithTag(CONTACT_DELETION_DIALOG_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun clickingConfirm_sendsConfirmClickAction() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(CONTACT_DELETION_CONFIRM_BUTTON_TEST_TAG).performClick()

        verify { screenModel.onAction(Action.ConfirmClicked) }
    }

    @Test
    fun clickingCancel_sendsDismissAction() = runComposeUiTest {
        setScreenContent()

        onNodeWithTag(CONTACT_DELETION_CANCEL_BUTTON_TEST_TAG).performClick()

        verify { screenModel.onAction(Action.Dismissed) }
    }

    @Test
    fun effects_areSentToTheEffectHandler() = runComposeUiTest {
        setScreenContent()
        waitForIdle()

        fakeEffects.tryEmit(Effect.Close)
        waitForIdle()

        verify { effectHandler.handle(Effect.Close) }
    }

    private fun ComposeUiTest.setScreenContent() {
        setContent {
            ContactDeletionDialog(
                effectHandler = effectHandler,
                screenModel = screenModel,
            )
        }
    }

    private companion object {
        val CONFIRMING = State.Confirming(
            messageRes = R.string.readOnlyContactWarning,
            positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
        )
    }
}
