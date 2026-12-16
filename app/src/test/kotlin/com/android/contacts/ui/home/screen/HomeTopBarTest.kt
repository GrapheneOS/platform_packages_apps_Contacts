package com.android.contacts.ui.home.screen

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.R
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeUiState as State
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeTopBarTest {

    private val actions = mutableListOf<Action>()

    // Search bar

    @Test
    fun withoutContent_showsTheSearchBar() = runComposeUiTest {
        setContent(content = null)

        onNodeWithText(string(R.string.hint_findContacts)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.menu_settings)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.cancel_button_content_description))
            .assertDoesNotExist()
    }

    @Test
    fun whenNotSelecting_showsTheSearchBar() = runComposeUiTest {
        setContent(State.Content(isSelecting = false))

        onNodeWithText(string(R.string.hint_findContacts)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.menu_share)).assertDoesNotExist()
    }

    @Test
    fun searchBarClick_sendsSearchClick() = runComposeUiTest {
        setContent(State.Content())

        onNodeWithText(string(R.string.hint_findContacts)).performClick()

        assertEquals(listOf(Action.Navigation.SearchClicked), actions)
    }

    @Test
    fun settingsClick_sendsSettingsClick() = runComposeUiTest {
        setContent(State.Content())

        onNodeWithContentDescription(string(R.string.menu_settings)).performClick()

        assertEquals(listOf(Action.Navigation.SettingsClicked), actions)
    }

    // Selection top app bar

    @Test
    fun whenSelecting_showsTheSelectionTitleAndActions() = runComposeUiTest {
        setContent(selecting())

        onNodeWithText(SELECTION_TITLE).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.cancel_button_content_description))
            .assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.menu_share)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.menu_deleteContact)).assertIsDisplayed()
        onNodeWithText(string(R.string.hint_findContacts)).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.menu_settings)).assertDoesNotExist()
    }

    @Test
    fun cancelClick_sendsCancelClick() = runComposeUiTest {
        setContent(selecting())

        onNodeWithContentDescription(string(R.string.cancel_button_content_description))
            .performClick()

        assertEquals(listOf(Action.Selection.CancelClicked), actions)
    }

    @Test
    fun shareClick_sendsShareClick() = runComposeUiTest {
        setContent(selecting())

        onNodeWithContentDescription(string(R.string.menu_share)).performClick()

        assertEquals(listOf(Action.Selection.ShareClicked), actions)
    }

    @Test
    fun deleteClick_sendsDeleteClick() = runComposeUiTest {
        setContent(selecting())

        onNodeWithContentDescription(string(R.string.menu_deleteContact)).performClick()

        assertEquals(listOf(Action.Selection.DeleteClicked), actions)
    }

    // Overflow menu

    @Test
    fun withoutLinkOrSelectAll_overflowMenuIsHidden() = runComposeUiTest {
        setContent(selecting(isLinkVisible = false, isSelectAllVisible = false))

        onNodeWithContentDescription(string(R.string.more_options)).assertDoesNotExist()
    }

    @Test
    fun overflowMenu_withAllActions_showsLinkAndSelectAll() = runComposeUiTest {
        setContent(selecting(isLinkVisible = true, isSelectAllVisible = true))

        openOverflowMenu()

        onNodeWithText(string(R.string.menu_joinAggregate)).assertIsDisplayed()
        onNodeWithText(string(R.string.menu_select_all)).assertIsDisplayed()
    }

    @Test
    fun overflowMenu_withOnlyLink_showsOnlyLink() = runComposeUiTest {
        setContent(selecting(isLinkVisible = true, isSelectAllVisible = false))

        openOverflowMenu()

        onNodeWithText(string(R.string.menu_joinAggregate)).assertIsDisplayed()
        onNodeWithText(string(R.string.menu_select_all)).assertDoesNotExist()
    }

    @Test
    fun overflowMenu_withOnlySelectAll_showsOnlySelectAll() = runComposeUiTest {
        setContent(selecting(isLinkVisible = false, isSelectAllVisible = true))

        openOverflowMenu()

        onNodeWithText(string(R.string.menu_joinAggregate)).assertDoesNotExist()
        onNodeWithText(string(R.string.menu_select_all)).assertIsDisplayed()
    }

    @Test
    fun overflowLink_sendsLinkClickAndDismisses() = runComposeUiTest {
        setContent(selecting(isLinkVisible = true, isSelectAllVisible = true))

        openOverflowMenu()
        onNodeWithText(string(R.string.menu_joinAggregate)).performClick()

        assertEquals(listOf(Action.Selection.LinkClicked), actions)
        onNodeWithText(string(R.string.menu_joinAggregate)).assertDoesNotExist()
    }

    @Test
    fun overflowSelectAll_sendsSelectAllClickAndDismisses() = runComposeUiTest {
        setContent(selecting(isLinkVisible = true, isSelectAllVisible = true))

        openOverflowMenu()
        onNodeWithText(string(R.string.menu_select_all)).performClick()

        assertEquals(listOf(Action.Selection.SelectAllClicked), actions)
        onNodeWithText(string(R.string.menu_select_all)).assertDoesNotExist()
    }

    private fun ComposeUiTest.setContent(content: State.Content?) {
        setContent {
            HomeTopBar(content = content, onAction = { actions += it })
        }
    }

    private fun ComposeUiTest.openOverflowMenu() {
        onNodeWithContentDescription(string(R.string.more_options)).performClick()
    }

    private fun string(id: Int): String = targetContext.getString(id)

    private companion object {
        const val SELECTION_TITLE = "2 selected"

        fun selecting(
            isLinkVisible: Boolean = true,
            isSelectAllVisible: Boolean = true,
        ) = State.Content(
            selectionTitle = SELECTION_TITLE,
            isSelecting = true,
            isLinkVisible = isLinkVisible,
            isSelectAllVisible = isSelectAllVisible,
        )
    }
}
