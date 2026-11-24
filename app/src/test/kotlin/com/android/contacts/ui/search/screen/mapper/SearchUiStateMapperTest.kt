package com.android.contacts.ui.search.screen.mapper

import com.android.contacts.domain.contacts.model.ContactDirectory
import com.android.contacts.domain.contacts.model.ContactDirectoryResult
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.contacts.model.ContactSearchResult
import com.android.contacts.domain.contacts.model.ContactSearchResults
import com.android.contacts.tests.factory.ContactItemFactory
import com.android.contacts.ui.common.components.ContactAvatarImage
import com.android.contacts.ui.common.mapper.ContactDirectoryNameMapper
import com.android.contacts.ui.common.mapper.ContactUiModelMapper
import com.android.contacts.ui.common.model.ContactUiModel
import com.android.contacts.ui.common.model.HighlightedText
import com.android.contacts.ui.search.screen.model.SearchContentState as Content
import com.android.contacts.ui.search.screen.model.SearchDirectoryUiModel
import com.android.contacts.ui.search.screen.model.SearchResultUiModel
import com.android.contacts.ui.search.screen.model.SearchState as State
import com.android.contacts.ui.search.screen.model.SearchUiState as UiState
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

internal class SearchUiStateMapperTest {

    private val contactUiModelMapper = mockk<ContactUiModelMapper>()
    private val contactDirectoryNameMapper = mockk<ContactDirectoryNameMapper>()

    private val subject: SearchUiStateMapper = SearchUiStateMapperImpl(
        contactUiModelMapper = contactUiModelMapper,
        contactDirectoryNameMapper = contactDirectoryNameMapper,
    )

    @Before
    fun setUp() {
        every { contactUiModelMapper.map(any(), any()) } answers {
            val contact = firstArg<ContactItem>()
            ContactUiModel(key = contact.key, name = contact.name)
        }
        every { contactDirectoryNameMapper.map(any()) } answers {
            "Directory ${firstArg<ContactDirectory>().id}"
        }
    }

    // State

    @Test
    fun map_keepsQueryAndFocusFromState() {
        val uiState = subject.map(State(query = "ali ", requestInitialFocus = false), Content.Idle)

        assertEquals("ali ", uiState.query)
        assertFalse(uiState.requestInitialFocus)
    }

    // Content

    @Test
    fun map_whenIdle_hasNoResultsAndIsNotEmpty() {
        assertEquals(
            UiState(query = "", requestInitialFocus = true),
            subject.map(State(), Content.Idle),
        )
    }

    @Test
    fun map_whenSearching_isSearchingWithoutResults() {
        val uiState = subject.map(State(query = "ali"), Content.Searching)

        assertTrue(uiState.isSearching)
        assertFalse(uiState.isEmpty)
        assertEquals("", uiState.resultsQuery)
        assertTrue(uiState.results.isEmpty())
        assertTrue(uiState.directories.isEmpty())
    }

    @Test
    fun map_whenLoaded_isNotSearching() {
        val uiState = subject.map(State(query = "ali"), loaded(contacts = listOf(result(ALICE))))

        assertFalse(uiState.isSearching)
        assertFalse(uiState.isEmpty)
    }

    @Test
    fun map_whenRefreshing_isSearchingAndKeepsPreviousResults() {
        val content = loaded(query = "ali", contacts = listOf(result(ALICE)), isRefreshing = true)

        val uiState = subject.map(State(query = "alic"), content)

        assertTrue(uiState.isSearching)
        assertEquals("ali", uiState.resultsQuery)
        assertEquals(listOf(ALICE.key), uiState.results.map { it.key })
    }

    @Test
    fun map_usesTheQueryOfTheResults() {
        val uiState = subject.map(State(query = "alice"), loaded(query = "ali"))

        assertEquals("alice", uiState.query)
        assertEquals("ali", uiState.resultsQuery)
    }

    // Empty

    @Test
    fun map_whenLoadedWithoutResults_isEmpty() {
        assertTrue(subject.map(State(query = "zed"), loaded()).isEmpty)
    }

    @Test
    fun map_whenRefreshingWithoutResults_isNotEmpty() {
        assertFalse(subject.map(State(query = "zed"), loaded(isRefreshing = true)).isEmpty)
    }

    @Test
    fun map_withOnlyEmptyDirectories_isEmptyAndHidesThem() {
        val content = loaded(directories = listOf(ContactDirectoryResult(directory = DIRECTORY)))

        val uiState = subject.map(State(query = "zed"), content)

        assertTrue(uiState.isEmpty)
        assertTrue(uiState.directories.isEmpty())
    }

    @Test
    fun map_withLoadingDirectory_isNotEmpty() {
        val content = loaded(
            directories = listOf(ContactDirectoryResult(directory = DIRECTORY, isLoading = true)),
        )

        val uiState = subject.map(State(query = "zed"), content)

        assertFalse(uiState.isEmpty)
        assertEquals(
            listOf(
                SearchDirectoryUiModel(
                    id = DIRECTORY.id,
                    name = "Directory ${DIRECTORY.id}",
                    isLoading = true,
                    results = persistentListOf(),
                ),
            ),
            uiState.directories,
        )
    }

    @Test
    fun map_withOnlyDirectoryResults_isNotEmpty() {
        val content = loaded(
            directories = listOf(
                ContactDirectoryResult(directory = DIRECTORY, contacts = listOf(REMOTE)),
            ),
        )

        assertFalse(subject.map(State(query = "rem"), content).isEmpty)
    }

    // Results

    @Test
    fun map_highlightsTheResultsQueryInNames() {
        val content = loaded(query = "smi", contacts = listOf(result(ALICE)))

        val uiState = subject.map(State(query = "smi"), content)

        assertEquals(
            listOf(
                SearchResultUiModel(
                    key = ALICE.key,
                    name = HighlightedText("Alice Smith", persistentListOf(6..8)),
                ),
            ),
            uiState.results,
        )
    }

    @Test
    fun map_highlightsTheResultsQueryInMatchedData() {
        val content = loaded(
            query = "555 12",
            contacts = listOf(result(ALICE, matchedData = "+1 555-1234")),
        )

        val result = subject.map(State(query = "555 12"), content).results.single()

        assertEquals(
            HighlightedText("+1 555-1234", persistentListOf(3..5, 7..8)),
            result.matchedData,
        )
        assertEquals(HighlightedText("Alice Smith"), result.name)
    }

    @Test
    fun map_withoutMatchedData_hasNone() {
        val result = subject.map(State(), loaded(contacts = listOf(result(ALICE)))).results.single()

        assertNull(result.matchedData)
    }

    @Test
    fun map_usesTheNameAndAvatarOfTheContactUiModel() {
        val avatar = ContactAvatarImage.Uri("content://photo/1")
        every { contactUiModelMapper.map(ALICE, any()) } returns
            ContactUiModel(key = ALICE.key, name = "Mapped name", avatarImage = avatar)

        val result = subject.map(State(), loaded(query = "map", contacts = listOf(result(ALICE))))
            .results
            .single()

        assertEquals(HighlightedText("Mapped name", persistentListOf(0..2)), result.name)
        assertEquals(avatar, result.avatarImage)
    }

    @Test
    fun map_keepsTheResultsOrder() {
        val content = loaded(contacts = listOf(result(BOB), result(ALICE)))

        val uiState = subject.map(State(), content)

        assertEquals(listOf(BOB.key, ALICE.key), uiState.results.map { it.key })
    }

    // Directories

    @Test
    fun map_mapsDirectoriesInOrderWithTheirNamesAndHighlightedResults() {
        val other = ContactDirectory(id = 20L)
        val content = loaded(
            query = "rem",
            directories = listOf(
                ContactDirectoryResult(directory = DIRECTORY, contacts = listOf(REMOTE)),
                ContactDirectoryResult(directory = other, isLoading = true),
            ),
        )

        val uiState = subject.map(State(query = "rem"), content)

        assertEquals(
            listOf(
                SearchDirectoryUiModel(
                    id = DIRECTORY.id,
                    name = "Directory ${DIRECTORY.id}",
                    isLoading = false,
                    results = persistentListOf(
                        SearchResultUiModel(
                            key = REMOTE.key,
                            name = HighlightedText("Remote Contact", persistentListOf(0..2)),
                        ),
                    ),
                ),
                SearchDirectoryUiModel(
                    id = 20L,
                    name = "Directory 20",
                    isLoading = true,
                    results = persistentListOf(),
                ),
            ),
            uiState.directories,
        )
    }

    @Test
    fun map_dropsEmptyDirectoriesBetweenOthers() {
        val content = loaded(
            directories = listOf(
                ContactDirectoryResult(directory = ContactDirectory(id = 1L), isLoading = true),
                ContactDirectoryResult(directory = ContactDirectory(id = 2L)),
                ContactDirectoryResult(
                    directory = ContactDirectory(id = 3L),
                    contacts = listOf(REMOTE),
                ),
            ),
        )

        val uiState = subject.map(State(), content)

        assertEquals(listOf(1L, 3L), uiState.directories.map { it.id })
    }

    private fun loaded(
        query: String = "ali",
        contacts: List<ContactSearchResult> = emptyList(),
        directories: List<ContactDirectoryResult> = emptyList(),
        isRefreshing: Boolean = false,
    ) = Content.Loaded(
        query = query,
        results = ContactSearchResults(contacts = contacts, directories = directories),
        isRefreshing = isRefreshing,
    )

    private fun result(contact: ContactItem, matchedData: String? = null) =
        ContactSearchResult(contact = contact, matchedData = matchedData)

    private companion object {
        val ALICE = ContactItemFactory.build(key = ContactItemKey.Local(1L), name = "Alice Smith")
        val BOB = ContactItemFactory.build(key = ContactItemKey.Local(2L), name = "Bob Brown")
        val DIRECTORY = ContactDirectory(id = 10L, displayName = "Corp")
        val REMOTE = ContactItemFactory.build(
            key = ContactItemKey.Directory(directoryId = 10L, id = 7L, lookupKey = "remote"),
            name = "Remote Contact",
        )
    }
}
