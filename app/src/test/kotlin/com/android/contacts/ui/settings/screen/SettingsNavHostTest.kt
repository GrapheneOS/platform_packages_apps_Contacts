package com.android.contacts.ui.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.model.ABOUT_BUILD_VERSION_TEST_TAG
import com.android.contacts.ui.settings.screen.model.ABOUT_LICENSES_SCREEN_TEST_TAG
import com.android.contacts.ui.settings.screen.model.ABOUT_LICENSES_TEST_TAG
import com.android.contacts.ui.settings.screen.model.SETTINGS_ITEM_TEST_TAG_PREFIX
import com.android.contacts.ui.settings.screen.model.SettingsAction as Action
import com.android.contacts.ui.settings.screen.model.SettingsGroupId
import com.android.contacts.ui.settings.screen.model.SettingsGroupUiModel
import com.android.contacts.ui.settings.screen.model.SettingsItemId
import com.android.contacts.ui.settings.screen.model.SettingsItemUiModel
import com.android.contacts.ui.settings.screen.model.SettingsUiState
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class SettingsNavHostTest {

    private fun ComposeUiTest.openAbout() {
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.ABOUT.name).performClick()
    }

    private fun ComposeUiTest.openDebug() {
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.DEBUG.name).performClick()
    }

    @Test
    fun startsOnTheMainScreen() = runComposeUiTest {
        setContent {
            Content()
        }

        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertIsDisplayed()
        onNodeWithTag(ABOUT_BUILD_VERSION_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun whenAboutIsClicked_showsTheAboutScreen() = runComposeUiTest {
        setContent {
            Content()
        }

        openAbout()

        onNodeWithTag(ABOUT_BUILD_VERSION_TEST_TAG).assertIsDisplayed()
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertDoesNotExist()
    }

    @Test
    fun whenLicensesIsClicked_showLicenses() = runComposeUiTest {
        val actions = mutableListOf<Action>()
        setContent {
            Content(onAction = actions::add)
        }
        openAbout()

        onNodeWithTag(ABOUT_LICENSES_TEST_TAG).performClick()

        onNodeWithTag(ABOUT_LICENSES_SCREEN_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun whenBuildVersionIsLongPressedOnAbout_reportsTheAction() = runComposeUiTest {
        val actions = mutableListOf<Action>()
        setContent {
            Content(onAction = actions::add)
        }
        openAbout()

        onNodeWithTag(ABOUT_BUILD_VERSION_TEST_TAG).performTouchInput { longClick() }

        assertEquals(listOf(Action.BuildVersionLongClicked), actions)
    }

    @Test
    fun whenBackIsPressedOnAbout_returnsToTheMainScreen() = runComposeUiTest {
        var backClicks = 0
        setContent {
            Content(onNavigateBack = { backClicks++ })
        }
        openAbout()

        onNodeWithContentDescription(BACK_DESCRIPTION).performClick()

        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertIsDisplayed()
        assertEquals(0, backClicks)
    }

    @Test
    fun whenBackIsPressedOnTheMainScreen_leavesTheSettings() = runComposeUiTest {
        var backClicks = 0
        setContent {
            Content(onNavigateBack = { backClicks++ })
        }

        onNodeWithContentDescription(BACK_DESCRIPTION).performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun whenReturningFromAbout_keepsTheScrollPosition() = runComposeUiTest {
        setContent {
            Content(uiState = SCROLLABLE_UI_STATE)
        }
        onNode(hasScrollToIndexAction())
            .performScrollToIndex(SCROLLABLE_UI_STATE.groups.lastIndex)
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertDoesNotExist()

        openAbout()
        onNodeWithContentDescription(BACK_DESCRIPTION).performClick()

        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.ABOUT.name)
            .assertIsDisplayed()
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertDoesNotExist()
    }

    @Test
    fun whenDebugIsClicked_showsTheDebugOptions() = runComposeUiTest {
        setContent {
            Content(uiState = DEBUG_UI_STATE)
        }

        openDebug()

        onNodeWithText(string(DebugOption.SeedTestData.titleId)).assertIsDisplayed()
        onNodeWithText(string(DebugOption.ExportDatabase.titleId)).assertDoesNotExist()
        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertDoesNotExist()
    }

    @Test
    fun whenDebugOptionIsClicked_reportsTheAction() = runComposeUiTest {
        val actions = mutableListOf<Action>()
        setContent {
            Content(onAction = actions::add, uiState = DEBUG_UI_STATE)
        }
        openDebug()

        onNodeWithText(string(DebugOption.ClearSeededTestData.titleId)).performClick()

        assertEquals(
            listOf(Action.DebugOptionClicked(DebugOption.ClearSeededTestData)),
            actions,
        )
    }

    @Test
    fun whenBackIsPressedOnDebug_returnsToTheMainScreen() = runComposeUiTest {
        var backClicks = 0
        setContent {
            Content(onNavigateBack = { backClicks++ }, uiState = DEBUG_UI_STATE)
        }
        openDebug()

        onNodeWithContentDescription(BACK_DESCRIPTION).performClick()

        onNodeWithTag(SETTINGS_ITEM_TEST_TAG_PREFIX + SettingsItemId.MY_INFO.name)
            .assertIsDisplayed()
        onNodeWithText(string(DebugOption.SeedTestData.titleId)).assertDoesNotExist()
        assertEquals(0, backClicks)
    }

    private fun string(id: Int): String = targetContext.getString(id)

    @Composable
    private fun Content(
        onAction: (Action) -> Unit = {},
        onNavigateBack: () -> Unit = {},
        uiState: SettingsUiState = UI_STATE,
    ) {
        SettingsNavHost(
            uiState = uiState,
            onAction = onAction,
            onNavigateBack = onNavigateBack,
        )
    }

    private companion object {
        const val BACK_DESCRIPTION = "Back"

        val UI_STATE = SettingsUiState(
            groups = persistentListOf(
                SettingsGroupUiModel(
                    id = SettingsGroupId.PROFILE,
                    items = persistentListOf(
                        SettingsItemUiModel(
                            id = SettingsItemId.MY_INFO,
                            title = "My info",
                        ),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.ABOUT,
                    items = persistentListOf(
                        SettingsItemUiModel(
                            id = SettingsItemId.ABOUT,
                            title = "About Contacts",
                        ),
                    ),
                ),
            ),
            buildVersion = "1.7.40",
        )

        val DEBUG_UI_STATE = SettingsUiState(
            groups = persistentListOf(
                SettingsGroupUiModel(
                    id = SettingsGroupId.PROFILE,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.MY_INFO, title = "My info"),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.ABOUT,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.ABOUT, title = "About Contacts"),
                        SettingsItemUiModel(id = SettingsItemId.DEBUG, title = "Debug"),
                    ),
                ),
            ),
            debugOptions = persistentListOf(
                DebugOption.SeedTestData,
                DebugOption.ClearSeededTestData,
            ),
        )

        val SCROLLABLE_UI_STATE = SettingsUiState(
            groups = persistentListOf(
                SettingsGroupUiModel(
                    id = SettingsGroupId.PROFILE,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.MY_INFO, title = "My info"),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.ACCOUNTS,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.ACCOUNTS, title = "Accounts"),
                        SettingsItemUiModel(
                            id = SettingsItemId.DEFAULT_ACCOUNT,
                            title = "Default account for new contacts",
                        ),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.DISPLAY,
                    title = "Display options",
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.SORT_ORDER, title = "Sort by"),
                        SettingsItemUiModel(
                            id = SettingsItemId.DISPLAY_ORDER,
                            title = "Name format",
                        ),
                        SettingsItemUiModel(
                            id = SettingsItemId.PHONETIC_NAME_DISPLAY,
                            title = "Phonetic name",
                        ),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.DATA,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.IMPORT, title = "Import"),
                        SettingsItemUiModel(id = SettingsItemId.EXPORT, title = "Export"),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.PERMISSIONS,
                    items = persistentListOf(
                        SettingsItemUiModel(
                            id = SettingsItemId.BLOCKED_NUMBERS,
                            title = "Blocked numbers",
                        ),
                        SettingsItemUiModel(
                            id = SettingsItemId.CALL_LOG_PERMISSION,
                            title = "Call log permission",
                        ),
                    ),
                ),
                SettingsGroupUiModel(
                    id = SettingsGroupId.ABOUT,
                    items = persistentListOf(
                        SettingsItemUiModel(id = SettingsItemId.ABOUT, title = "About Contacts"),
                    ),
                ),
            ),
            buildVersion = "1.7.40",
        )
    }
}
