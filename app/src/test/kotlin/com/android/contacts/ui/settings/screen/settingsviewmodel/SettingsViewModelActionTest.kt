package com.android.contacts.ui.settings.screen.settingsviewmodel

import app.cash.turbine.test
import com.android.contacts.data.profile.model.ProfileData
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.model.SettingsAction as Action
import com.android.contacts.ui.settings.screen.model.SettingsEffect as Effect
import com.android.contacts.ui.settings.screen.model.SettingsItemId
import com.android.contacts.ui.settings.screen.model.SettingsUiState
import io.mockk.coVerify
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class SettingsViewModelActionTest : BaseSettingsViewModelTest() {

    @Test
    fun onAction_whenAccountsClicked_opensAddAccount() =
        assertItemClickEmits(SettingsItemId.ACCOUNTS, Effect.OpenAddAccount)

    @Test
    fun onAction_whenDefaultAccountClicked_opensPicker() =
        assertItemClickEmits(SettingsItemId.DEFAULT_ACCOUNT, Effect.OpenDefaultAccountPicker)

    @Test
    fun onAction_whenImportClicked_showsImportDialog() =
        assertItemClickEmits(SettingsItemId.IMPORT, Effect.ShowImportDialog)

    @Test
    fun onAction_whenExportClicked_showsExportDialog() =
        assertItemClickEmits(SettingsItemId.EXPORT, Effect.ShowExportDialog)

    @Test
    fun onAction_whenBlockedNumbersClicked_opensBlockedNumbers() =
        assertItemClickEmits(SettingsItemId.BLOCKED_NUMBERS, Effect.OpenBlockedNumbers)

    @Test
    fun onAction_whenCallLogPermissionClicked_opensAppPermissions() =
        assertItemClickEmits(SettingsItemId.CALL_LOG_PERMISSION, Effect.OpenAppPermissions)

    @Test
    fun onAction_whenBuildVersionLongClicked_copiesIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            every {
                settingsUiStateMapper.map(settingsData = settingsData, profile = any())
            } returns SettingsUiState(buildVersion = BUILD_VERSION)

            val viewModel = createViewModel()
            backgroundScope.launch { viewModel.uiState.collect { } }
            advanceUntilIdle()

            viewModel.effects.test {
                viewModel.onAction(Action.BuildVersionLongClicked)

                assertEquals(Effect.CopyBuildVersion(BUILD_VERSION), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun onAction_whenBuildVersionIsUnknown_emitsNoEffect() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.effects.test {
                viewModel.onAction(Action.BuildVersionLongClicked)
                advanceUntilIdle()

                expectNoEvents()
            }
        }

    @Test
    fun onAction_whenMyInfoClickedWithProfile_opensIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            profiles.value = ProfileData(hasProfile = true, contactId = 7L)

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.effects.test {
                viewModel.onAction(Action.ItemClicked(SettingsItemId.MY_INFO))

                assertEquals(Effect.OpenProfile(contactId = 7L), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun onAction_whenMyInfoClickedWithoutProfile_offersToCreateIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            profiles.value = ProfileData(hasProfile = false, contactId = 7L)

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.effects.test {
                viewModel.onAction(Action.ItemClicked(SettingsItemId.MY_INFO))

                assertEquals(Effect.CreateProfile, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun onAction_whenDialogRowsAreClicked_emitsNoEffect() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.effects.test {
                viewModel.onAction(Action.ItemClicked(SettingsItemId.SORT_ORDER))
                viewModel.onAction(Action.ItemClicked(SettingsItemId.DISPLAY_ORDER))
                viewModel.onAction(Action.ItemClicked(SettingsItemId.PHONETIC_NAME_DISPLAY))
                viewModel.onAction(Action.ItemClicked(SettingsItemId.ABOUT))
                advanceUntilIdle()

                expectNoEvents()
            }
        }

    @Test
    fun onAction_whenSortOrderSelected_storesIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(Action.SortOrderSelected(SortOrder.FAMILY_NAME_FIRST))
            advanceUntilIdle()

            coVerify(exactly = 1) {
                displaySettingsRepository.setSortOrder(SortOrder.FAMILY_NAME_FIRST)
            }
        }

    @Test
    fun onAction_whenDisplayOrderSelected_storesIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(Action.DisplayOrderSelected(DisplayOrder.FAMILY_NAME_FIRST))
            advanceUntilIdle()

            coVerify(exactly = 1) {
                displaySettingsRepository.setDisplayOrder(DisplayOrder.FAMILY_NAME_FIRST)
            }
        }

    @Test
    fun onAction_whenPhoneticNameDisplaySelected_storesIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(
                Action.PhoneticNameDisplaySelected(PhoneticNameDisplay.HIDE_IF_EMPTY),
            )
            advanceUntilIdle()

            coVerify(exactly = 1) {
                displaySettingsRepository.setPhoneticNameDisplay(PhoneticNameDisplay.HIDE_IF_EMPTY)
            }
        }

    @Test
    fun onAction_whenDebugClicked_emitsNoEffect() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.effects.test {
                viewModel.onAction(Action.ItemClicked(SettingsItemId.DEBUG))
                advanceUntilIdle()

                expectNoEvents()
            }
        }

    @Test
    fun onAction_whenExportDatabaseClicked_exportsIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(Action.DebugOptionClicked(DebugOption.ExportDatabase))
            advanceUntilIdle()

            verify(exactly = 1) { exportDatabase() }
            coVerify(exactly = 0) { seedTestData() }
            coVerify(exactly = 0) { clearSeededTestData() }
        }

    @Test
    fun onAction_whenSeedTestDataClicked_seedsIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(Action.DebugOptionClicked(DebugOption.SeedTestData))
            advanceUntilIdle()

            coVerify(exactly = 1) { seedTestData() }
            verify(exactly = 0) { exportDatabase() }
            coVerify(exactly = 0) { clearSeededTestData() }
        }

    @Test
    fun onAction_whenClearSeededTestDataClicked_clearsIt() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onAction(Action.DebugOptionClicked(DebugOption.ClearSeededTestData))
            advanceUntilIdle()

            coVerify(exactly = 1) { clearSeededTestData() }
            verify(exactly = 0) { exportDatabase() }
            coVerify(exactly = 0) { seedTestData() }
        }

    @Test
    fun onAction_whenSimulateNfcVCardClicked_showsTheNfcVCardSamples() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.effects.test {
                viewModel.onAction(Action.DebugOptionClicked(DebugOption.SimulateNfcVCard))
                advanceUntilIdle()

                assertEquals(Effect.ShowNfcVCardSamples, awaitItem())
            }
            verify(exactly = 0) { exportDatabase() }
            coVerify(exactly = 0) { seedTestData() }
            coVerify(exactly = 0) { clearSeededTestData() }
        }

    @Test
    fun onAction_whenDataDebugOptionClicked_emitsNoEffect() =
        runTest(context = mainDispatcherRule.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.effects.test {
                DebugOption.entries
                    .filter { it != DebugOption.SimulateNfcVCard }
                    .forEach { option ->
                        viewModel.onAction(Action.DebugOptionClicked(option))
                    }
                advanceUntilIdle()

                expectNoEvents()
            }
        }

    private fun assertItemClickEmits(
        id: SettingsItemId,
        expected: Effect,
    ) = runTest(context = mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onAction(Action.ItemClicked(id))

            assertEquals(expected, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private companion object {
        const val BUILD_VERSION = "1.7.40"
    }
}
