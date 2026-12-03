package com.android.contacts.domain.contacts.usecase

import app.cash.turbine.test
import com.android.contacts.data.contacts.model.DirectoryColumn
import com.android.contacts.data.contacts.model.DirectoryContactColumn
import com.android.contacts.data.contacts.model.DirectoryFilter
import com.android.contacts.data.contacts.repository.ContactsRepository
import com.android.contacts.data.contacts.repository.DirectoriesRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.domain.contacts.mapper.ContactDirectoryMapperImpl
import com.android.contacts.domain.contacts.mapper.ContactItemMapperImpl
import com.android.contacts.domain.contacts.model.ContactDirectory
import com.android.contacts.domain.contacts.model.ContactDirectoryResult
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class SearchDirectoryContactsTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val contactsRepository = mockk<ContactsRepository>()
    private val directoriesRepository = mockk<DirectoriesRepository>()

    private val subject: SearchDirectoryContacts = SearchDirectoryContactsImpl(
        contactsRepository = contactsRepository,
        directoriesRepository = directoriesRepository,
        contactItemMapper = ContactItemMapperImpl(),
        contactDirectoryMapper = ContactDirectoryMapperImpl(),
    )

    @Before
    fun setUp() {
        every { directoriesRepository.observe(any()) } returns flowOf(emptyList())
        every { contactsRepository.queryDirectoryContacts(any(), any()) } returns
            flowOf(emptyList())
    }

    @Test
    fun observesDirectoriesWithFilter() = runTest(dispatcher) {
        DirectoryFilter.entries.forEach { filter ->
            subject(QUERY, DisplayOrder.GIVEN_NAME_FIRST, filter).first()

            verify { directoriesRepository.observe(filter) }
        }
    }

    @Test
    fun withoutDirectories_returnsEmptyListWithoutQuerying() = runTest(dispatcher) {
        val result = subject(QUERY, DisplayOrder.GIVEN_NAME_FIRST, DirectoryFilter.ALL).first()

        assertEquals(emptyList<ContactDirectoryResult>(), result)
        verify(exactly = 0) { contactsRepository.queryDirectoryContacts(any(), any()) }
    }

    @Test
    fun emitsLoadingStateBeforeTheContacts() = runTest(dispatcher) {
        every { directoriesRepository.observe(any()) } returns flowOf(listOf(DIRECTORY_COLUMN))
        val contacts = MutableSharedFlow<List<DirectoryContactColumn>>(replay = 1)
        every { contactsRepository.queryDirectoryContacts(DIRECTORY_ID, QUERY) } returns contacts

        subject(QUERY, DisplayOrder.GIVEN_NAME_FIRST, DirectoryFilter.ALL).test {
            assertEquals(
                listOf(ContactDirectoryResult(directory = DIRECTORY, isLoading = true)),
                awaitItem(),
            )

            contacts.emit(listOf(directoryContactColumn(DIRECTORY_ID, 7L)))

            assertEquals(
                listOf(
                    ContactDirectoryResult(
                        directory = DIRECTORY,
                        contacts = listOf(directoryContactItem(DIRECTORY_ID, 7L)),
                    ),
                ),
                awaitItem(),
            )
        }
    }

    @Test
    fun mapsContactsWithDisplayOrder() = runTest(dispatcher) {
        every { directoriesRepository.observe(any()) } returns flowOf(listOf(DIRECTORY_COLUMN))
        every {
            contactsRepository.queryDirectoryContacts(DIRECTORY_ID, QUERY)
        } returns flowOf(listOf(directoryContactColumn(DIRECTORY_ID, 7L)))

        val result = subject(QUERY, DisplayOrder.FAMILY_NAME_FIRST, DirectoryFilter.ALL).last()

        assertEquals(
            listOf(directoryContactItem(DIRECTORY_ID, 7L, DisplayOrder.FAMILY_NAME_FIRST)),
            result.single().contacts,
        )
    }

    @Test
    fun withMultipleDirectories_combinesResultsInDirectoryOrder() = runTest(dispatcher) {
        val other = DirectoryColumn(id = 20L, displayName = "Enterprise", isEnterprise = true)
        every {
            directoriesRepository.observe(any())
        } returns flowOf(listOf(DIRECTORY_COLUMN, other))
        every {
            contactsRepository.queryDirectoryContacts(DIRECTORY_ID, QUERY)
        } returns flowOf(listOf(directoryContactColumn(DIRECTORY_ID, 7L)))
        every {
            contactsRepository.queryDirectoryContacts(other.id, QUERY)
        } returns flowOf(listOf(directoryContactColumn(other.id, 8L)))

        val result = subject(QUERY, DisplayOrder.GIVEN_NAME_FIRST, DirectoryFilter.ALL).last()

        assertEquals(
            listOf(
                ContactDirectoryResult(
                    directory = DIRECTORY,
                    contacts = listOf(directoryContactItem(DIRECTORY_ID, 7L)),
                ),
                ContactDirectoryResult(
                    directory = ContactDirectory(
                        id = other.id,
                        displayName = "Enterprise",
                        isEnterprise = true,
                    ),
                    contacts = listOf(directoryContactItem(other.id, 8L)),
                ),
            ),
            result,
        )
    }

    @Test
    fun whenDirectoriesChange_queriesTheNewDirectories() = runTest(dispatcher) {
        val directories = MutableStateFlow(emptyList<DirectoryColumn>())
        every { directoriesRepository.observe(any()) } returns directories
        every {
            contactsRepository.queryDirectoryContacts(DIRECTORY_ID, QUERY)
        } returns flowOf(listOf(directoryContactColumn(DIRECTORY_ID, 7L)))

        subject(QUERY, DisplayOrder.GIVEN_NAME_FIRST, DirectoryFilter.ALL).test {
            assertEquals(emptyList<ContactDirectoryResult>(), awaitItem())

            directories.value = listOf(DIRECTORY_COLUMN)

            assertEquals(
                listOf(ContactDirectoryResult(directory = DIRECTORY, isLoading = true)),
                awaitItem(),
            )
            assertEquals(
                listOf(
                    ContactDirectoryResult(
                        directory = DIRECTORY,
                        contacts = listOf(directoryContactItem(DIRECTORY_ID, 7L)),
                    ),
                ),
                awaitItem(),
            )
        }
    }

    private fun directoryContactColumn(directoryId: Long, id: Long) = DirectoryContactColumn(
        directoryId = directoryId,
        id = id,
        lookupKey = "lookup-$id",
        displayNamePrimary = "Contact $id",
        displayNameAlternative = "$id, Contact",
    )

    private fun directoryContactItem(
        directoryId: Long,
        id: Long,
        displayOrder: DisplayOrder = DisplayOrder.GIVEN_NAME_FIRST,
    ) = ContactItem(
        key = ContactItemKey.Directory(
            directoryId = directoryId,
            id = id,
            lookupKey = "lookup-$id",
        ),
        name = when (displayOrder) {
            DisplayOrder.GIVEN_NAME_FIRST -> "Contact $id"
            DisplayOrder.FAMILY_NAME_FIRST -> "$id, Contact"
        },
    )

    private companion object {
        const val QUERY = "john"
        const val DIRECTORY_ID = 10L

        val DIRECTORY_COLUMN = DirectoryColumn(
            id = DIRECTORY_ID,
            displayName = "Work Directory",
            packageName = "com.example.directory",
            typeResourceId = 42,
        )

        val DIRECTORY = ContactDirectory(
            id = DIRECTORY_ID,
            displayName = "Work Directory",
            packageName = "com.example.directory",
            typeResourceId = 42,
        )
    }
}
