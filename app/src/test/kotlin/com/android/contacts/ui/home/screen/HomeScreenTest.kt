package com.android.contacts.ui.home.screen

import android.view.KeyEvent
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.common.model.ContactListSection
import com.android.contacts.ui.common.model.ContactSectionedList
import com.android.contacts.ui.common.model.ContactUiModel
import com.android.contacts.ui.home.screen.model.HomeAccountUiState
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeEffect as Effect
import com.android.contacts.ui.home.screen.model.HomeUiState as State
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeScreenTest {

    private val actions = mutableListOf<Action>()

    // Loading

    @Test
    fun whenLoading_showsOnlyTheSearchBar() = runComposeUiTest {
        setContent(State.Loading)

        onNodeWithText(string(R.string.hint_findContacts)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.home_filters)).assertDoesNotExist()
        onNodeWithText(string(R.string.noContacts)).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.action_menu_add_new_contact_button))
            .assertDoesNotExist()
    }

    // Content

    @Test
    fun whenLoaded_showsTheFiltersAndContacts() = runComposeUiTest {
        setContent(content())

        onNodeWithText(string(R.string.hint_findContacts)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.home_filters)).assertIsDisplayed()
        onNodeWithText(string(R.string.local_search_label)).assertIsDisplayed()
        onNodeWithText(ALICE.name).assertIsDisplayed()
        onNodeWithText(BOB.name).assertIsDisplayed()
        onNodeWithText(string(R.string.noContacts)).assertDoesNotExist()
    }

    @Test
    fun contactClick_sendsContactClick() = runComposeUiTest {
        setContent(content())

        onNodeWithText(BOB.name).performClick()

        assertEquals(listOf(Action.ContactClicked(BOB.key)), actions)
    }

    @Test
    fun contactLongClick_sendsContactLongClick() = runComposeUiTest {
        setContent(content())

        onNodeWithText(ALICE.name).performTouchInput { longClick() }

        assertEquals(listOf(Action.Selection.ContactLongClicked(ALICE.key)), actions)
    }

    @Test
    fun searchBarClick_sendsSearchClick() = runComposeUiTest {
        setContent(content())

        onNodeWithText(string(R.string.hint_findContacts)).performClick()

        assertEquals(listOf(Action.Navigation.SearchClicked), actions)
    }

    @Test
    fun filtersClick_expandsTheFilterChips() = runComposeUiTest {
        setContent(content(activeFilters = persistentSetOf(HomeContactsFilter.EMAIL_CONTACTS)))

        onNodeWithText(string(R.string.home_filter_phone_contacts)).assertDoesNotExist()

        onNodeWithContentDescription(filtersDescription(activeCount = 1)).performClick()

        onNodeWithText(string(R.string.home_filter_email_contacts)).assertIsSelected()
        onNodeWithText(string(R.string.home_filter_phone_contacts)).performClick()

        assertEquals(listOf(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS)), actions)
    }

    // Floating action button

    @Test
    fun whenCreateIsVisible_fabSendsCreateClick() = runComposeUiTest {
        setContent(content(isCreateVisible = true))

        onNodeWithContentDescription(string(R.string.action_menu_add_new_contact_button))
            .performClick()

        assertEquals(listOf(Action.Navigation.CreateClicked), actions)
    }

    @Test
    fun whenCreateIsNotVisible_fabIsHidden() = runComposeUiTest {
        setContent(content(isCreateVisible = false))

        onNodeWithContentDescription(string(R.string.action_menu_add_new_contact_button))
            .assertDoesNotExist()
    }

    // Empty

    @Test
    fun whenEmpty_showsTheEmptyMessageWithActions() = runComposeUiTest {
        setContent(empty(isCreateVisible = true, isImportVisible = true))

        onNodeWithText(string(R.string.noContacts)).assertIsDisplayed()
        onNodeWithText(string(R.string.action_menu_add_new_contact_button)).assertIsDisplayed()
        onNodeWithText(string(R.string.contacts_unavailable_import_contacts)).assertIsDisplayed()
    }

    @Test
    fun whenEmpty_withoutActions_showsOnlyTheEmptyMessage() = runComposeUiTest {
        setContent(empty(isCreateVisible = false, isImportVisible = false))

        onNodeWithText(string(R.string.noContacts)).assertIsDisplayed()
        onNodeWithText(string(R.string.action_menu_add_new_contact_button)).assertDoesNotExist()
        onNodeWithText(string(R.string.contacts_unavailable_import_contacts))
            .assertDoesNotExist()
    }

    @Test
    fun whenEmpty_createButtonSendsCreateClick() = runComposeUiTest {
        setContent(empty(isCreateVisible = true, isImportVisible = false))

        onNodeWithText(string(R.string.action_menu_add_new_contact_button)).performClick()

        assertEquals(listOf(Action.Navigation.CreateClicked), actions)
    }

    @Test
    fun whenEmpty_importButtonSendsImportClick() = runComposeUiTest {
        setContent(empty(isCreateVisible = false, isImportVisible = true))

        onNodeWithText(string(R.string.contacts_unavailable_import_contacts)).performClick()

        assertEquals(listOf(Action.Navigation.ImportClicked), actions)
    }

    // Selection

    @Test
    fun whenSelecting_replacesTheSearchBarAndHidesTheFilters() = runComposeUiTest {
        setContent(selecting())

        onNodeWithText(SELECTION_TITLE).assertIsDisplayed()
        onNodeWithText(string(R.string.hint_findContacts)).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.home_filters)).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.action_menu_add_new_contact_button))
            .assertDoesNotExist()
    }

    @Test
    fun whenSelecting_contactsReflectTheSelection() = runComposeUiTest {
        setContent(selecting())

        onNodeWithText(ALICE.name).assertIsOn()
        onNodeWithText(BOB.name).assertIsOff()
    }

    @Test
    fun whenSelecting_cancelSendsCancelClick() = runComposeUiTest {
        setContent(selecting())

        onNodeWithContentDescription(string(R.string.cancel_button_content_description))
            .performClick()

        assertEquals(listOf(Action.Selection.CancelClicked), actions)
    }

    // Delete confirmation

    @Test
    fun whenDeleteConfirmationMessageIsSet_showsTheDialog() = runComposeUiTest {
        setContent(selecting(deleteConfirmationMessage = DELETE_MESSAGE))

        onNodeWithText(DELETE_MESSAGE).assertIsDisplayed()
        onNodeWithText(string(R.string.deleteConfirmation_positive_button)).assertIsDisplayed()
    }

    @Test
    fun whenDeleteConfirmationMessageIsNull_dialogIsHidden() = runComposeUiTest {
        setContent(selecting(deleteConfirmationMessage = null))

        onNodeWithText(DELETE_MESSAGE).assertDoesNotExist()
        onNodeWithText(string(R.string.deleteConfirmation_positive_button)).assertDoesNotExist()
    }

    @Test
    fun deleteDialogConfirm_sendsDeleteConfirmed() = runComposeUiTest {
        setContent(selecting(deleteConfirmationMessage = DELETE_MESSAGE))

        onNodeWithText(string(R.string.deleteConfirmation_positive_button)).performClick()

        assertEquals(listOf(Action.Selection.DeleteConfirmed), actions)
    }

    @Test
    fun deleteDialogCancel_sendsDeleteDismissed() = runComposeUiTest {
        setContent(selecting(deleteConfirmationMessage = DELETE_MESSAGE))

        onNodeWithText(string(android.R.string.cancel)).performClick()

        assertEquals(listOf(Action.Selection.DeleteDismissed), actions)
    }

    // Sync

    @Test
    fun whenSyncIsOff_showsTheBanner() = runComposeUiTest {
        setContent(content(syncOffMessage = SYNC_OFF_MESSAGE))

        onNodeWithText(SYNC_OFF_MESSAGE).assertIsDisplayed()
    }

    @Test
    fun whenSyncIsOn_hidesTheBanner() = runComposeUiTest {
        setContent(content(syncOffMessage = null))

        onNodeWithText(SYNC_OFF_MESSAGE).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.dismiss_sync_alert)).assertDoesNotExist()
    }

    @Test
    fun syncOffBannerClick_sendsSyncOffClick() = runComposeUiTest {
        setContent(content(syncOffMessage = SYNC_OFF_MESSAGE))

        onNodeWithText(SYNC_OFF_MESSAGE).performClick()

        assertEquals(listOf(Action.Sync.EnableSyncClicked), actions)
    }

    @Test
    fun syncOffBannerDismiss_sendsSyncOffDismissClick() = runComposeUiTest {
        setContent(content(syncOffMessage = SYNC_OFF_MESSAGE))

        onNodeWithContentDescription(string(R.string.dismiss_sync_alert)).performClick()

        assertEquals(listOf(Action.Sync.SyncOffDismissClicked), actions)
    }

    @Test
    fun whenEnableSyncConfirmationIsVisible_showsTheDialog() = runComposeUiTest {
        setContent(content(isEnableSyncConfirmationVisible = true))

        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_title)).assertIsDisplayed()
    }

    @Test
    fun whenEnableSyncConfirmationIsNotVisible_dialogIsHidden() = runComposeUiTest {
        setContent(content(isEnableSyncConfirmationVisible = false))

        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_title)).assertDoesNotExist()
    }

    @Test
    fun enableSyncDialogConfirm_sendsEnableSyncConfirmed() = runComposeUiTest {
        setContent(content(isEnableSyncConfirmationVisible = true))

        onNodeWithText(string(R.string.turn_auto_sync_on_dialog_confirm_btn)).performClick()

        assertEquals(listOf(Action.Sync.EnableSyncConfirmed), actions)
    }

    @Test
    fun enableSyncDialogCancel_sendsEnableSyncDismissed() = runComposeUiTest {
        setContent(content(isEnableSyncConfirmationVisible = true))

        onNodeWithText(string(android.R.string.cancel)).performClick()

        assertEquals(listOf(Action.Sync.EnableSyncDismissed), actions)
    }

    // Pull to refresh

    @Test
    fun whenRefreshIsEnabled_pullingDownSendsRefresh() = runComposeUiTest {
        setContent(content(isRefreshEnabled = true))

        pullDown()

        assertTrue(Action.Sync.Refreshed in actions)
    }

    @Test
    fun whenRefreshIsDisabled_pullingDownDoesNotRefresh() = runComposeUiTest {
        setContent(content(isRefreshEnabled = false))

        pullDown()

        assertFalse(Action.Sync.Refreshed in actions)
    }

    // Screen

    @Test
    fun screen_whenStarted_sendsScreenStarted() = runComposeUiTest {
        val screenModel = FakeScreenModel(content())
        setScreenContent(screenModel)

        assertEquals(listOf(Action.ScreenStarted), screenModel.actions)
    }

    @Test
    fun screen_whenDisposed_sendsScreenStopped() = runComposeUiTest {
        val screenModel = FakeScreenModel(content())
        var isShown by mutableStateOf(true)
        setContent {
            if (isShown) {
                HomeScreen(
                    effectHandler = mockk(relaxed = true),
                    snackbarHostState = SnackbarHostState(),
                    screenModel = screenModel,
                )
            }
        }
        waitForIdle()

        runOnIdle { isShown = false }
        waitForIdle()

        assertEquals(listOf(Action.ScreenStarted, Action.ScreenStopped), screenModel.actions)
    }

    @Test
    fun screen_rendersStateAndForwardsActions() = runComposeUiTest {
        val screenModel = FakeScreenModel(content())
        setScreenContent(screenModel)

        onNodeWithText(ALICE.name).performClick()

        assertEquals(Action.ContactClicked(ALICE.key), screenModel.actions.last())
    }

    @Test
    fun screen_updatesWhenStateChanges() = runComposeUiTest {
        val screenModel = FakeScreenModel(State.Loading)
        setScreenContent(screenModel)

        screenModel.uiState.value = content()

        onNodeWithText(ALICE.name).assertIsDisplayed()
    }

    @Test
    fun screen_passesEffectsToHandler() = runComposeUiTest {
        val effectHandler = mockk<HomeEffectHandler>(relaxed = true)
        val screenModel = FakeScreenModel(State.Loading)
        setScreenContent(screenModel, effectHandler)

        screenModel.effectsChannel.trySend(Effect.OpenSettings)
        waitForIdle()

        verify { effectHandler.handle(Effect.OpenSettings) }
    }

    @Test
    fun screen_whenSelecting_backSendsCancelClick() = runComposeUiTest {
        val screenModel = FakeScreenModel(selecting())
        val dispatcher = setScreenContent(screenModel)

        runOnIdle { dispatcher.onBackPressed() }

        assertEquals(Action.Selection.CancelClicked, screenModel.actions.last())
    }

    @Test
    fun screen_whenNotSelecting_backIsNotIntercepted() = runComposeUiTest {
        val screenModel = FakeScreenModel(content())
        val dispatcher = setScreenContent(screenModel)

        runOnIdle { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun screen_whenLoading_backIsNotIntercepted() = runComposeUiTest {
        val screenModel = FakeScreenModel(State.Loading)
        val dispatcher = setScreenContent(screenModel)

        runOnIdle { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    private fun ComposeUiTest.setContent(state: State) {
        setContent {
            HomeContent(uiState = state, onAction = { actions += it })
        }
    }

    private fun ComposeUiTest.setScreenContent(
        screenModel: FakeScreenModel,
        effectHandler: HomeEffectHandler = mockk(relaxed = true),
    ): OnBackPressedDispatcher {
        lateinit var dispatcher: OnBackPressedDispatcher
        setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            HomeScreen(
                effectHandler = effectHandler,
                snackbarHostState = SnackbarHostState(),
                screenModel = screenModel,
            )
        }
        waitForIdle()
        return dispatcher
    }

    // Drags the list well past the refresh threshold
    private fun ComposeUiTest.pullDown() {
        onNodeWithText(ALICE.name).performTouchInput {
            swipe(start = center, end = center + Offset(0f, PULL_DISTANCE), durationMillis = 300)
        }
        waitForIdle()
    }

    private fun filtersDescription(activeCount: Int): String {
        return targetContext.resources.getQuantityString(
            R.plurals.home_filters_active,
            activeCount,
            activeCount,
        )
    }

    private fun string(id: Int): String = targetContext.getString(id)

    private class FakeScreenModel(
        initialState: State,
    ) : HomeScreenModel {
        val actions = mutableListOf<Action>()
        val effectsChannel = Channel<Effect>(Channel.UNLIMITED)
        override val effects: Flow<Effect> = effectsChannel.receiveAsFlow()
        override val uiState = MutableStateFlow(initialState)

        override fun onAction(action: Action) {
            actions += action
        }

        override fun onKeyDown(event: KeyEvent): Boolean = false
    }

    private companion object {
        const val SELECTION_TITLE = "1 selected"
        const val DELETE_MESSAGE = "Delete selected contacts?"
        const val SYNC_OFF_MESSAGE = "Auto-sync is off. Tap to turn on."
        const val PULL_DISTANCE = 1500f
        val ALICE = ContactUiModel(key = ContactItemKey.Local(1L), name = "Alice Smith")
        val BOB = ContactUiModel(key = ContactItemKey.Local(2L), name = "Bob Brown")

        fun contacts(vararg contacts: ContactUiModel): ContactSectionedList {
            return persistentMapOf(ContactListSection.Undefined to persistentListOf(*contacts))
        }

        @Suppress("LongParameterList")
        fun content(
            contacts: ContactSectionedList = contacts(ALICE, BOB),
            activeFilters: ImmutableSet<HomeContactsFilter> = persistentSetOf(),
            isCreateVisible: Boolean = true,
            syncOffMessage: String? = null,
            isEnableSyncConfirmationVisible: Boolean = false,
            isRefreshEnabled: Boolean = false,
        ) = State.Content(
            accountState = HomeAccountUiState.AllAccounts,
            activeFilters = activeFilters,
            contacts = contacts,
            isCreateVisible = isCreateVisible,
            syncOffMessage = syncOffMessage,
            isEnableSyncConfirmationVisible = isEnableSyncConfirmationVisible,
            isRefreshEnabled = isRefreshEnabled,
        )

        fun empty(isCreateVisible: Boolean, isImportVisible: Boolean) = State.Content(
            accountState = HomeAccountUiState.AllAccounts,
            contacts = persistentMapOf(),
            isCreateVisible = isCreateVisible,
            isImportVisible = isImportVisible,
        )

        fun selecting(deleteConfirmationMessage: String? = null) = State.Content(
            accountState = HomeAccountUiState.AllAccounts,
            contacts = contacts(ALICE.copy(isSelected = true), BOB),
            selectionTitle = SELECTION_TITLE,
            isSelecting = true,
            deleteConfirmationMessage = deleteConfirmationMessage,
        )
    }
}
