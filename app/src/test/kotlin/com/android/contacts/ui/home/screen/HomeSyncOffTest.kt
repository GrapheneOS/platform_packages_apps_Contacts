package com.android.contacts.ui.home.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.R
import com.android.contacts.tests.targetContext
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeSyncOffTest {

    private val events = mutableListOf<String>()

    // Banner

    @Test
    fun banner_showsTheMessage() = runComposeUiTest {
        setContent { TestBanner() }

        onNodeWithText(MESSAGE).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.dismiss_sync_alert)).assertIsDisplayed()
    }

    @Test
    fun bannerClick_callsOnClick() = runComposeUiTest {
        setContent { TestBanner() }

        onNodeWithText(MESSAGE).performClick()

        assertEquals(listOf(CLICK), events)
    }

    @Test
    fun bannerDismiss_callsOnDismissClickOnly() = runComposeUiTest {
        setContent { TestBanner() }

        onNodeWithContentDescription(string(R.string.dismiss_sync_alert)).performClick()

        assertEquals(listOf(DISMISS), events)
    }

    // Enable sync dialog

    @Test
    fun enableSyncDialog_showsTheTitleAndBody() = runComposeUiTest {
        setContent { TestDialog() }

        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_body)).assertIsDisplayed()
    }

    @Test
    fun enableSyncDialogConfirm_callsOnConfirm() = runComposeUiTest {
        setContent { TestDialog() }

        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_confirm_btn)).performClick()

        assertEquals(listOf(CONFIRM), events)
    }

    @Test
    fun enableSyncDialogCancel_callsOnDismiss() = runComposeUiTest {
        setContent { TestDialog() }

        onNodeWithText(string(android.R.string.cancel)).performClick()

        assertEquals(listOf(DISMISS), events)
    }

    @Composable
    private fun TestBanner() {
        SyncOffBanner(
            message = MESSAGE,
            onClick = { events += CLICK },
            onDismissClick = { events += DISMISS },
        )
    }

    @Composable
    private fun TestDialog() {
        EnableSyncDialog(
            onConfirm = { events += CONFIRM },
            onDismiss = { events += DISMISS },
        )
    }

    private fun string(id: Int): String = targetContext.getString(id)

    private companion object {
        const val MESSAGE = "Auto-sync is off. Tap to turn on."
        const val CLICK = "click"
        const val DISMISS = "dismiss"
        const val CONFIRM = "confirm"
    }
}
