package com.android.contacts.ui.settings.screen.mapper.settingsuistatemapper

import com.android.contacts.R
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.model.SettingsGroupId
import com.android.contacts.ui.settings.screen.model.SettingsItemId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class SettingsUiStateMapperDebugTest : BaseSettingsUiStateMapperTest() {

    @Test
    fun map_whenDebugIsDisabled_hasNoDebugItemOrOptions() {
        val uiState = mapper.map(
            settingsData = settingsData(isDebugEnabled = false, isExportDatabaseAvailable = true),
            profile = null,
        )

        assertTrue(allItems(uiState).none { it.id == SettingsItemId.DEBUG })
        assertTrue(uiState.debugOptions.isEmpty())
    }

    @Test
    fun map_whenDebugIsEnabled_addsDebugAfterAbout() {
        val uiState = mapper.map(settingsData = settingsData(isDebugEnabled = true), profile = null)

        val aboutGroup = uiState.groups.first { it.id == SettingsGroupId.ABOUT }
        assertEquals(listOf(SettingsItemId.ABOUT, SettingsItemId.DEBUG), itemIds(aboutGroup.items))
        assertEquals(
            "string-${R.string.menu_debug}",
            aboutGroup.items.first { it.id == SettingsItemId.DEBUG }.title,
        )
    }

    @Test
    fun map_whenDebugIsEnabledWithoutAbout_keepsTheGroupForDebug() {
        val settingsData = settingsData(
            availability = AVAILABILITY.copy(isAboutAvailable = false),
            isDebugEnabled = true,
        )

        val uiState = mapper.map(settingsData = settingsData, profile = null)

        assertEquals(
            listOf(SettingsItemId.DEBUG),
            itemIds(uiState.groups.first { it.id == SettingsGroupId.ABOUT }.items),
        )
    }

    @Test
    fun map_whenDebugIsEnabled_offersEveryOption() {
        val uiState = mapper.map(
            settingsData = settingsData(isDebugEnabled = true, isExportDatabaseAvailable = true),
            profile = null,
        )

        assertEquals(DebugOption.entries.toList(), uiState.debugOptions)
    }

    @Test
    fun map_whenExportDatabaseIsUnavailable_dropsThatOption() {
        val uiState = mapper.map(
            settingsData = settingsData(isDebugEnabled = true, isExportDatabaseAvailable = false),
            profile = null,
        )

        assertEquals(
            listOf(
                DebugOption.SeedTestData,
                DebugOption.ClearSeededTestData,
                DebugOption.SimulateNfcVCard,
            ),
            uiState.debugOptions,
        )
    }
}
