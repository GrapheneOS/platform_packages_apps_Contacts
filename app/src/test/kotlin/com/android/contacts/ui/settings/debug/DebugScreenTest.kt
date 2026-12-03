package com.android.contacts.ui.settings.debug

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.R
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.settings.debug.model.DebugOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class DebugScreenTest {

    private val clickedOptions = mutableListOf<DebugOption>()
    private var backClicks = 0

    @Test
    fun showsTheTitle() = runComposeUiTest {
        setContent(DebugOption.entries.toImmutableList())

        onNodeWithText(string(R.string.menu_debug)).assertIsDisplayed()
    }

    @Test
    fun showsEveryOption() = runComposeUiTest {
        setContent(DebugOption.entries.toImmutableList())

        DebugOption.entries.forEach { option ->
            onNodeWithText(string(option.titleId)).assertIsDisplayed()
        }
    }

    @Test
    fun showsOnlyTheGivenOptions() = runComposeUiTest {
        setContent(persistentListOf(DebugOption.SeedTestData))

        onNodeWithText(string(DebugOption.SeedTestData.titleId)).assertIsDisplayed()
        onNodeWithText(string(DebugOption.ExportDatabase.titleId)).assertDoesNotExist()
        onNodeWithText(string(DebugOption.ClearSeededTestData.titleId)).assertDoesNotExist()
    }

    @Test
    fun whenOptionIsClicked_reportsIt() = runComposeUiTest {
        setContent(DebugOption.entries.toImmutableList())

        onNodeWithText(string(DebugOption.ClearSeededTestData.titleId)).performClick()
        onNodeWithText(string(DebugOption.ExportDatabase.titleId)).performClick()

        assertEquals(
            listOf(DebugOption.ClearSeededTestData, DebugOption.ExportDatabase),
            clickedOptions,
        )
    }

    @Test
    fun whenBackIsClicked_navigatesBack() = runComposeUiTest {
        setContent(DebugOption.entries.toImmutableList())

        onNodeWithContentDescription(string(R.string.back_arrow_content_description))
            .performClick()

        assertEquals(1, backClicks)
        assertEquals(emptyList<DebugOption>(), clickedOptions)
    }

    private fun ComposeUiTest.setContent(options: ImmutableList<DebugOption>) {
        setContent {
            DebugScreen(
                options = options,
                onOptionClick = { clickedOptions += it },
                onNavigateBack = { backClicks++ },
            )
        }
    }

    private fun string(id: Int): String = targetContext.getString(id)
}
