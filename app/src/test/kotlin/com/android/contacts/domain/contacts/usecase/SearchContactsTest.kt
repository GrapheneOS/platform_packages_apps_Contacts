package com.android.contacts.domain.contacts.usecase

import app.cash.turbine.test
import com.android.contacts.data.contacts.model.ContactColumn
import com.android.contacts.data.contacts.model.ContactSearchColumn
import com.android.contacts.data.contacts.model.DirectoryFilter
import com.android.contacts.data.contacts.repository.ContactsRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.DisplaySettings
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.data.settings.repository.DisplaySettingsRepository
import com.android.contacts.domain.contacts.mapper.ContactItemMapperImpl
import com.android.contacts.domain.contacts.mapper.ContactSnippetMapper
import com.android.contacts.domain.contacts.model.ContactDirectory
import com.android.contacts.domain.contacts.model.ContactDirectoryResult
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.contacts.model.ContactSearchResult
import com.android.contacts.domain.contacts.model.ContactSearchResults
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class SearchContactsTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val contactsRepository = mockk<ContactsRepository>()
    private val displaySettingsRepository = mockk<DisplaySettingsRepository>()
    private val contactSnippetMapper = mockk<ContactSnippetMapper>()
    private val searchDirectoryContacts = mockk<SearchDirectoryContacts>()
    private val displaySettings = MutableStateFlow(DISPLAY_SETTINGS)

    private val subject: SearchContacts = SearchContactsImpl(
        contactsRepository = contactsRepository,
        displaySettingsRepository = displaySettingsRepository,
        contactItemMapper = ContactItemMapperImpl(),
        contactSnippetMapper = contactSnippetMapper,
        searchDirectoryContacts = searchDirectoryContacts,
        defaultDispatcher = dispatcher,
    )

    @Before
    fun setUp() {
        every { displaySettingsRepository.observeDisplaySettings() } returns displaySettings
        every { contactsRepository.searchContacts(any(), any()) } returns flowOf(emptyList())
        every { searchDirectoryContacts(any(), any(), any()) } returns flowOf(emptyList())
        every { contactSnippetMapper.map(any(), any(), any(), any()) } returns null
    }

    @Test
    fun searchesContactsWithQueryAndSortOrder() = runTest(dispatcher) {
        displaySettings.update { it.copy(sortOrder = SortOrder.FAMILY_NAME_FIRST) }

        subject(QUERY).first()

        verify { contactsRepository.searchContacts(QUERY, SortOrder.FAMILY_NAME_FIRST) }
    }

    @Test
    fun searchesAllDirectoriesWithDisplayOrder() = runTest(dispatcher) {
        displaySettings.update { it.copy(displayOrder = DisplayOrder.FAMILY_NAME_FIRST) }

        subject(QUERY).first()

        verify {
            searchDirectoryContacts(QUERY, DisplayOrder.FAMILY_NAME_FIRST, DirectoryFilter.ALL)
        }
    }

    @Test
    fun mapsContactsWithDisplayOrderAndMatchedData() = runTest(dispatcher) {
        displaySettings.update { it.copy(displayOrder = DisplayOrder.FAMILY_NAME_FIRST) }
        every { contactsRepository.searchContacts(any(), any()) } returns flowOf(
            listOf(
                ContactSearchColumn(
                    contact = contactColumn(1L),
                    snippet = "john@example.com",
                    isSnippetDeferred = true,
                ),
            ),
        )
        every {
            contactSnippetMapper.map(
                snippet = "john@example.com",
                isSnippetDeferred = true,
                query = QUERY,
                displayName = "1, Contact",
            )
        } returns "matched"

        val result = subject(QUERY).first()

        assertEquals(
            ContactSearchResults(
                contacts = listOf(
                    ContactSearchResult(
                        contact = ContactItem(
                            key = ContactItemKey.Local(1L),
                            name = "1, Contact",
                            lookupKey = "lookup-1",
                        ),
                        matchedData = "matched",
                    ),
                ),
            ),
            result,
        )
    }

    @Test
    fun combinesLocalContactsWithDirectoryResults() = runTest(dispatcher) {
        every { contactsRepository.searchContacts(any(), any()) } returns flowOf(
            listOf(ContactSearchColumn(contact = contactColumn(1L))),
        )
        val directoryResults = MutableSharedFlow<List<ContactDirectoryResult>>(replay = 1)
        every { searchDirectoryContacts(any(), any(), any()) } returns directoryResults
        val loading = listOf(ContactDirectoryResult(directory = DIRECTORY, isLoading = true))
        val loaded = listOf(ContactDirectoryResult(directory = DIRECTORY))
        val contacts = listOf(
            ContactSearchResult(
                contact = ContactItem(
                    key = ContactItemKey.Local(1L),
                    name = "Contact 1",
                    lookupKey = "lookup-1",
                ),
            ),
        )

        subject(QUERY).test {
            directoryResults.emit(loading)
            assertEquals(ContactSearchResults(contacts, loading), awaitItem())

            directoryResults.emit(loaded)
            assertEquals(ContactSearchResults(contacts, loaded), awaitItem())
        }
    }

    @Test
    fun whenSortOrderChanges_searchesAgain() = runTest(dispatcher) {
        subject(QUERY).test {
            awaitItem()

            displaySettings.update { it.copy(sortOrder = SortOrder.FAMILY_NAME_FIRST) }
            awaitItem()

            verify(exactly = 1) {
                contactsRepository.searchContacts(QUERY, SortOrder.GIVEN_NAME_FIRST)
            }
            verify(exactly = 1) {
                contactsRepository.searchContacts(QUERY, SortOrder.FAMILY_NAME_FIRST)
            }
        }
    }

    @Test
    fun whenUnrelatedDisplaySettingsChange_doesNotSearchAgain() = runTest(dispatcher) {
        subject(QUERY).test {
            awaitItem()

            displaySettings.update {
                it.copy(phoneticNameDisplay = PhoneticNameDisplay.HIDE_IF_EMPTY)
            }

            expectNoEvents()
            verify(exactly = 1) { contactsRepository.searchContacts(any(), any()) }
        }
    }

    private fun contactColumn(id: Long) = ContactColumn(
        id = id,
        lookupKey = "lookup-$id",
        displayNamePrimary = "Contact $id",
        displayNameAlternative = "$id, Contact",
    )

    private companion object {
        const val QUERY = "john"

        val DISPLAY_SETTINGS = DisplaySettings(
            sortOrder = SortOrder.GIVEN_NAME_FIRST,
            isSortOrderChangeable = true,
            displayOrder = DisplayOrder.GIVEN_NAME_FIRST,
            isDisplayOrderChangeable = true,
            phoneticNameDisplay = PhoneticNameDisplay.SHOW_ALWAYS,
            isPhoneticNameDisplayChangeable = true,
        )

        val DIRECTORY = ContactDirectory(id = 10L, displayName = "Work Directory")
    }
}
