package com.android.contacts.ui.search.screen

import android.content.ContentUris
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.DIRECTORY_PARAM_KEY
import android.provider.ContactsContract.Directory
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.contacts.model.ContactSearchResult
import com.android.contacts.domain.contacts.model.ContactSearchResults
import com.android.contacts.domain.contacts.usecase.SearchContacts
import com.android.contacts.tests.MainDispatcherRule
import com.android.contacts.tests.factory.ContactItemFactory
import com.android.contacts.ui.search.SearchActivity
import com.android.contacts.ui.search.screen.SearchViewModel.Companion.KEY_STATE
import com.android.contacts.ui.search.screen.SearchViewModel.Companion.SEARCH_DEBOUNCE_MILLIS
import com.android.contacts.ui.search.screen.mapper.SearchUiStateMapper
import com.android.contacts.ui.search.screen.model.SearchAction as Action
import com.android.contacts.ui.search.screen.model.SearchContentState as Content
import com.android.contacts.ui.search.screen.model.SearchEffect as Effect
import com.android.contacts.ui.search.screen.model.SearchState as State
import com.android.contacts.ui.search.screen.model.SearchUiState as UiState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchContacts = mockk<SearchContacts>()

    private val mapperCalls = mutableListOf<Pair<State, Content>>()
    private val uiStateMapper = SearchUiStateMapper { state, content ->
        mapperCalls += state to content
        MAPPED_UI_STATE
    }
    private val lastState get() = mapperCalls.last().first
    private val lastContent get() = mapperCalls.last().second

    @Before
    fun setUp() {
        every { searchContacts(any()) } answers { flowOf(resultsFor(firstArg())) }
    }

    // Initial state

    @Test
    fun uiState_isMapped() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        collectUiState(subject)

        assertEquals(MAPPED_UI_STATE, subject.uiState.value)
    }

    @Test
    fun initialState_withoutExtras_hasEmptyQueryAndRequestsFocus() =
        runTest(mainDispatcherRule.testDispatcher) {
            collectUiState(createViewModel())

            assertEquals(State(query = "", requestInitialFocus = true), lastState)
            assertEquals(Content.Idle, lastContent)
            verify(exactly = 0) { searchContacts(any()) }
        }

    @Test
    fun initialState_beforeCollecting_isMappedAsIdle() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel(query = "john")

            assertEquals(MAPPED_UI_STATE, subject.uiState.value)
            assertEquals(
                State(query = "john", requestInitialFocus = false) to Content.Idle,
                mapperCalls.single(),
            )
        }

    @Test
    fun initialState_withQuery_doesNotRequestFocus() =
        runTest(mainDispatcherRule.testDispatcher) {
            collectUiState(createViewModel(query = "john"))

            assertEquals(State(query = "john", requestInitialFocus = false), lastState)
        }

    @Test
    fun initialState_withBlankQuery_requestsFocus() = runTest(mainDispatcherRule.testDispatcher) {
        collectUiState(createViewModel(query = "  "))

        assertEquals(State(query = "  ", requestInitialFocus = true), lastState)
    }

    @Test
    fun initialState_withExplicitFocusRequest_overridesTheDefault() =
        runTest(mainDispatcherRule.testDispatcher) {
            collectUiState(createViewModel(query = "john", requestFocus = true))
            assertTrue(lastState.requestInitialFocus)

            collectUiState(createViewModel(query = null, requestFocus = false))
            assertEquals(State(query = "", requestInitialFocus = false), lastState)
        }

    @Test
    fun initialState_withSavedState_ignoresTheExtras() =
        runTest(mainDispatcherRule.testDispatcher) {
            val savedStateHandle = SavedStateHandle(
                mapOf(
                    SearchActivity.EXTRA_QUERY to "john",
                    KEY_STATE to State(query = "jane", requestInitialFocus = false),
                ),
            )

            collectUiState(createViewModel(savedStateHandle))

            assertEquals(State(query = "jane", requestInitialFocus = false), lastState)
        }

    @Test
    fun initialState_withQuery_searchesRightAway() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel(query = "john")
        backgroundScope.launch { subject.uiState.collect {} }
        runCurrent()

        verify(exactly = 1) { searchContacts("john") }
        assertEquals(Content.Loaded(query = "john", results = resultsFor("john")), lastContent)
    }

    @Test
    fun initialState_withBlankQuery_doesNotSearch() = runTest(mainDispatcherRule.testDispatcher) {
        collectUiState(createViewModel(query = "  "))

        verify(exactly = 0) { searchContacts(any()) }
        assertEquals(Content.Idle, lastContent)
    }

    // Query changes

    @Test
    fun queryChanged_updatesStateRightAway() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        collectUiState(subject)

        subject.onAction(Action.QueryChanged("jo"))
        runCurrent()

        assertEquals("jo", lastState.query)
    }

    @Test
    fun queryChanged_updatesSavedState() = runTest(mainDispatcherRule.testDispatcher) {
        val savedStateHandle = SavedStateHandle()
        val subject = createViewModel(savedStateHandle)

        subject.onAction(Action.QueryChanged("jo"))

        assertEquals("jo", savedStateHandle.get<State>(KEY_STATE)?.query)
    }

    @Test
    fun queryChanged_isDebounced() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        collectUiState(subject)

        subject.onAction(Action.QueryChanged("john"))
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS - 1)
        runCurrent()

        verify(exactly = 0) { searchContacts(any()) }

        advanceTimeBy(2)
        runCurrent()

        verify(exactly = 1) { searchContacts("john") }
    }

    @Test
    fun queryChanged_whileTyping_onlySearchesTheLastQuery() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel()
            collectUiState(subject)

            subject.onAction(Action.QueryChanged("j"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            subject.onAction(Action.QueryChanged("jo"))
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            subject.onAction(Action.QueryChanged("joh"))
            advanceUntilIdle()

            verify(exactly = 1) { searchContacts(any()) }
            verify(exactly = 1) { searchContacts("joh") }
        }

    @Test
    fun queryChanged_searchesTheTrimmedQuery() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()
        collectUiState(subject)

        subject.onAction(Action.QueryChanged("  john  "))
        advanceUntilIdle()

        verify(exactly = 1) { searchContacts("john") }
        assertEquals("  john  ", lastState.query)
    }

    @Test
    fun queryChanged_withSameTrimmedQuery_doesNotSearchAgain() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel(query = "john")
            collectUiState(subject)

            subject.onAction(Action.QueryChanged("john "))
            advanceUntilIdle()

            verify(exactly = 1) { searchContacts(any()) }
        }

    @Test
    fun queryChanged_toEmpty_becomesIdleRightAway() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel(query = "john")
        collectUiState(subject)

        subject.onAction(Action.QueryChanged(""))
        runCurrent()

        assertEquals(Content.Idle, lastContent)
    }

    @Test
    fun queryChanged_toBlank_becomesIdle() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel(query = "john")
            collectUiState(subject)

            subject.onAction(Action.QueryChanged("   "))
            advanceUntilIdle()

            assertEquals(Content.Idle, lastContent)
            verify(exactly = 1) { searchContacts(any()) }
        }

    // Search content

    @Test
    fun search_beforeResults_isSearching() = runTest(mainDispatcherRule.testDispatcher) {
        every { searchContacts(any()) } returns flow { awaitCancellation() }

        collectUiState(createViewModel(query = "john"))

        assertEquals(Content.Searching, lastContent)
    }

    @Test
    fun search_withResults_isLoaded() = runTest(mainDispatcherRule.testDispatcher) {
        collectUiState(createViewModel(query = "john"))

        assertEquals(Content.Loaded(query = "john", results = resultsFor("john")), lastContent)
    }

    @Test
    fun search_withNewResults_updatesTheContent() = runTest(mainDispatcherRule.testDispatcher) {
        val results = MutableSharedFlow<ContactSearchResults>(replay = 1)
        every { searchContacts(any()) } returns results
        collectUiState(createViewModel(query = "john"))

        results.emit(resultsFor("john"))
        runCurrent()
        results.emit(resultsFor("johnny"))
        runCurrent()

        assertEquals(Content.Loaded(query = "john", results = resultsFor("johnny")), lastContent)
    }

    @Test
    fun search_whileSearchingAgain_keepsPreviousResultsAsRefreshing() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel(query = "john")
            collectUiState(subject)
            every { searchContacts("johnny") } returns flow { awaitCancellation() }

            subject.onAction(Action.QueryChanged("johnny"))
            advanceUntilIdle()

            assertEquals(
                Content.Loaded(query = "john", results = resultsFor("john"), isRefreshing = true),
                lastContent,
            )
        }

    @Test
    fun search_afterRefreshing_replacesTheResults() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel(query = "john")
        collectUiState(subject)

        subject.onAction(Action.QueryChanged("johnny"))
        advanceUntilIdle()

        assertEquals(
            Content.Loaded(query = "johnny", results = resultsFor("johnny")),
            lastContent,
        )
    }

    @Test
    fun search_withNewQuery_ignoresThePreviousSearch() =
        runTest(mainDispatcherRule.testDispatcher) {
            val previousResults = MutableSharedFlow<ContactSearchResults>()
            every { searchContacts("john") } returns previousResults
            val subject = createViewModel(query = "john")
            collectUiState(subject)

            subject.onAction(Action.QueryChanged("jane"))
            advanceUntilIdle()
            previousResults.emit(resultsFor("late"))
            runCurrent()

            assertEquals(Content.Loaded(query = "jane", results = resultsFor("jane")), lastContent)
            assertEquals(0, previousResults.subscriptionCount.value)
        }

    @Test
    fun search_afterClearing_doesNotKeepPreviousResults() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel(query = "john")
            collectUiState(subject)
            subject.onAction(Action.QueryChanged(""))
            runCurrent()
            every { searchContacts("jane") } returns flow { awaitCancellation() }

            subject.onAction(Action.QueryChanged("jane"))
            advanceUntilIdle()

            assertEquals(Content.Searching, lastContent)
        }

    // Effects

    @Test
    fun backClick_closes() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()

        subject.effects.test {
            subject.onAction(Action.BackClick)

            assertEquals(Effect.Close, awaitItem())
        }
    }

    @Test
    fun resultClick_withLocalContact_opensIt() = runTest(mainDispatcherRule.testDispatcher) {
        val subject = createViewModel()

        subject.effects.test {
            subject.onAction(Action.ResultClick(ContactItemKey.Local(5L)))

            assertEquals(
                Effect.OpenContact(ContentUris.withAppendedId(Contacts.CONTENT_URI, 5L)),
                awaitItem(),
            )
        }
    }

    @Test
    fun resultClick_withDirectoryContact_opensItsLookupUri() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel()
            val key = ContactItemKey.Directory(directoryId = 10L, id = 7L, lookupKey = "remote")

            subject.effects.test {
                subject.onAction(Action.ResultClick(key))

                val effect = awaitItem() as Effect.OpenContact
                assertEquals("10", effect.contactUri.getQueryParameter(DIRECTORY_PARAM_KEY))
                assertEquals(
                    Contacts.getLookupUri(7L, "remote").pathSegments,
                    effect.contactUri.pathSegments,
                )
            }
        }

    @Test
    fun resultClick_withWorkProfileDirectoryContact_opensItAsEnterpriseContact() =
        runTest(mainDispatcherRule.testDispatcher) {
            val subject = createViewModel()
            val key = ContactItemKey.Directory(
                directoryId = Directory.ENTERPRISE_DEFAULT,
                id = 7L,
                lookupKey = "remote",
            )

            subject.effects.test {
                subject.onAction(Action.ResultClick(key))

                val effect = awaitItem() as Effect.OpenEnterpriseContact
                assertEquals(
                    Directory.ENTERPRISE_DEFAULT.toString(),
                    effect.contactUri.getQueryParameter(DIRECTORY_PARAM_KEY),
                )
            }
        }

    private fun TestScope.collectUiState(subject: SearchViewModel) {
        backgroundScope.launch { subject.uiState.collect {} }
        advanceUntilIdle()
    }

    private fun createViewModel(
        query: String? = null,
        requestFocus: Boolean? = null,
    ): SearchViewModel {
        val extras = buildMap<String, Any> {
            query?.let { put(SearchActivity.EXTRA_QUERY, it) }
            requestFocus?.let { put(SearchActivity.EXTRA_REQUEST_FOCUS, it) }
        }
        return createViewModel(SavedStateHandle(extras))
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle): SearchViewModel {
        return SearchViewModel(
            savedStateHandle = savedStateHandle,
            searchContacts = searchContacts,
            uiStateMapper = uiStateMapper,
        )
    }

    private companion object {
        val MAPPED_UI_STATE = UiState(query = "mapped")

        fun resultsFor(query: String) = ContactSearchResults(
            contacts = listOf(
                ContactSearchResult(contact = ContactItemFactory.build(name = "Result $query")),
            ),
        )
    }
}
