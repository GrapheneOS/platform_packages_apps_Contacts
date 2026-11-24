package com.android.contacts.ui.search.screen

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.common.model.HighlightedText
import com.android.contacts.ui.search.screen.model.SearchAction as Action
import com.android.contacts.ui.search.screen.model.SearchDirectoryUiModel
import com.android.contacts.ui.search.screen.model.SearchResultUiModel
import com.android.contacts.ui.search.screen.model.SearchUiState as UiState
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class SearchScreenTest {

    private val actions = mutableListOf<Action>()

    // Search field

    @Test
    fun searchField_showsTheInitialQuery() = runComposeUiTest {
        setContent(UiState(query = "ali", requestInitialFocus = false))

        searchField().assert(hasEditableText("ali"))
        assertEquals(emptyList<Action>(), actions)
    }

    @Test
    fun searchField_withoutQuery_showsHintAndNoClearButton() = runComposeUiTest {
        setContent(UiState(query = "", requestInitialFocus = false))

        onNodeWithText(string(R.string.hint_findContacts)).assertExists()
        onNodeWithContentDescription(string(R.string.description_clear_search))
            .assertDoesNotExist()
    }

    @Test
    fun searchField_whenTyping_sendsQueryChanged() = runComposeUiTest {
        setContent(UiState(query = "", requestInitialFocus = false))

        searchField().performTextInput("ali")
        waitForIdle()

        assertEquals(listOf(Action.QueryChanged("ali")), actions)
    }

    @Test
    fun clearButton_clearsTheQuery() = runComposeUiTest {
        setContent(UiState(query = "ali", requestInitialFocus = false))

        onNodeWithContentDescription(string(R.string.description_clear_search)).performClick()
        waitForIdle()

        searchField().assert(hasEditableText(""))
        onNodeWithContentDescription(string(R.string.description_clear_search))
            .assertDoesNotExist()
        assertEquals(listOf(Action.QueryChanged("")), actions)
    }

    @Test
    fun searchField_whenFocusIsRequested_isFocused() = runComposeUiTest {
        setContent(UiState(query = "", requestInitialFocus = true))
        waitForIdle()

        searchField().assertIsFocused()
    }

    @Test
    fun searchField_whenFocusIsNotRequested_isNotFocused() = runComposeUiTest {
        setContent(UiState(query = "ali", requestInitialFocus = false))
        waitForIdle()

        searchField().assertIsNotFocused()
    }

    // Back

    @Test
    fun backButton_sendsBackClickAfterClosing() = runComposeUiTest {
        setContent(UiState(requestInitialFocus = false))

        onNodeWithContentDescription(string(R.string.back_arrow_content_description))
            .performClick()
        waitForIdle()

        assertEquals(listOf(Action.BackClick), actions)
    }

    @Test
    fun backButton_whenClosing_sendsBackClickOnlyOnce() = runComposeUiTest {
        setContent(UiState(requestInitialFocus = false))
        val backButton =
            onNodeWithContentDescription(string(R.string.back_arrow_content_description))

        backButton.performClick()
        waitForIdle()
        backButton.performClick()
        waitForIdle()

        assertEquals(listOf(Action.BackClick), actions)
    }

    // Results

    @Test
    fun results_showNamesAndMatchedData() = runComposeUiTest {
        setContent(UiState(results = persistentListOf(ALICE, BOB)))

        onNodeWithText("Alice Smith").assertIsDisplayed()
        onNodeWithText("Bob Brown").assertIsDisplayed()
        onNodeWithText("+1 555-1234").assertIsDisplayed()
    }

    @Test
    fun result_whenClicked_sendsResultClick() = runComposeUiTest {
        setContent(UiState(results = persistentListOf(ALICE, BOB)))

        onNodeWithText("Bob Brown").performClick()

        assertEquals(listOf(Action.ResultClick(BOB.key)), actions)
    }

    @Test
    fun whenEmpty_showsNoContactsMessageInsteadOfResults() = runComposeUiTest {
        setContent(UiState(results = persistentListOf(ALICE), isEmpty = true))

        onNodeWithText(string(R.string.listFoundAllContactsZero)).assertIsDisplayed()
        onNodeWithText("Alice Smith").assertDoesNotExist()
    }

    @Test
    fun whenNotEmpty_showsNoEmptyMessage() = runComposeUiTest {
        setContent(UiState(results = persistentListOf(ALICE)))

        onNodeWithText(string(R.string.listFoundAllContactsZero)).assertDoesNotExist()
    }

    // Loading

    @Test
    fun whileSearching_showsProgress() = runComposeUiTest {
        setContent(UiState(isSearching = true))

        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun whenNotSearching_showsNoProgress() = runComposeUiTest {
        setContent(UiState(isSearching = false, results = persistentListOf(ALICE)))

        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    // Directories

    @Test
    fun directoryWithResults_showsHeaderAndResults() = runComposeUiTest {
        setContent(UiState(directories = persistentListOf(directory(results = listOf(REMOTE)))))

        onNodeWithText(DIRECTORY_NAME).assertIsDisplayed()
        onNodeWithText("Remote Contact").assertIsDisplayed()
    }

    @Test
    fun directoryResult_whenClicked_sendsResultClick() = runComposeUiTest {
        setContent(UiState(directories = persistentListOf(directory(results = listOf(REMOTE)))))

        onNodeWithText("Remote Contact").performClick()

        assertEquals(listOf(Action.ResultClick(REMOTE.key)), actions)
    }

    @Test
    fun loadingDirectoryWithResults_showsHeaderWithSearchingLabel() = runComposeUiTest {
        setContent(
            UiState(
                directories = persistentListOf(
                    directory(results = listOf(REMOTE), isLoading = true),
                ),
            ),
        )

        onNodeWithText(DIRECTORY_NAME).assertIsDisplayed()
        onNodeWithText(string(R.string.search_results_searching)).assertIsDisplayed()
    }

    @Test
    fun loadingDirectoryWithoutResults_isOnlyShownAfterADelay() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent(UiState(directories = persistentListOf(directory(isLoading = true))))

        mainClock.advanceTimeBy(DIRECTORY_LOADING_DELAY_MILLIS / 2)
        onNodeWithText(DIRECTORY_NAME).assertDoesNotExist()

        mainClock.advanceTimeBy(DIRECTORY_LOADING_DELAY_MILLIS)
        onNodeWithText(DIRECTORY_NAME).assertExists()
    }

    private fun ComposeUiTest.setContent(uiState: UiState) {
        setContent {
            SearchContent(uiState = uiState, onAction = { actions += it })
        }
    }

    private fun ComposeUiTest.searchField() = onNode(hasSetTextAction())

    private fun hasEditableText(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun string(id: Int): String = targetContext.getString(id)

    private companion object {
        const val DIRECTORY_NAME = "Corp directory"
        const val DIRECTORY_LOADING_DELAY_MILLIS = 1_000L

        val ALICE = SearchResultUiModel(
            key = ContactItemKey.Local(1L),
            name = HighlightedText("Alice Smith", persistentListOf(0..1)),
        )
        val BOB = SearchResultUiModel(
            key = ContactItemKey.Local(2L),
            name = HighlightedText("Bob Brown"),
            matchedData = HighlightedText("+1 555-1234", persistentListOf(3..5)),
        )
        val REMOTE = SearchResultUiModel(
            key = ContactItemKey.Directory(directoryId = 10L, id = 7L, lookupKey = "remote"),
            name = HighlightedText("Remote Contact"),
        )

        fun directory(
            results: List<SearchResultUiModel> = emptyList(),
            isLoading: Boolean = false,
        ) = SearchDirectoryUiModel(
            id = 10L,
            name = DIRECTORY_NAME,
            isLoading = isLoading,
            results = persistentListOf<SearchResultUiModel>().addAll(results),
        )
    }
}
