package com.android.contacts.domain.contacts.usecase

import com.android.contacts.data.contacts.model.DirectoryColumn
import com.android.contacts.data.contacts.model.DirectoryFilter
import com.android.contacts.data.contacts.repository.ContactsRepository
import com.android.contacts.data.contacts.repository.DirectoriesRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.domain.contacts.mapper.ContactDirectoryMapper
import com.android.contacts.domain.contacts.mapper.ContactItemMapper
import com.android.contacts.domain.contacts.model.ContactDirectoryResult
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

internal fun interface SearchDirectoryContacts {
    operator fun invoke(
        query: String,
        displayOrder: DisplayOrder,
        filter: DirectoryFilter,
    ): Flow<List<ContactDirectoryResult>>
}

internal class SearchDirectoryContactsImpl @Inject constructor(
    private val contactsRepository: ContactsRepository,
    private val directoriesRepository: DirectoriesRepository,
    private val contactItemMapper: ContactItemMapper,
    private val contactDirectoryMapper: ContactDirectoryMapper,
) : SearchDirectoryContacts {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(
        query: String,
        displayOrder: DisplayOrder,
        filter: DirectoryFilter,
    ): Flow<List<ContactDirectoryResult>> {
        return directoriesRepository.observe(filter).flatMapLatest { directories ->
            when {
                directories.isEmpty() -> {
                    flowOf(emptyList())
                }
                else -> {
                    combine(
                        directories.map { queryDirectory(it, query, displayOrder) },
                    ) { it.toList() }
                }
            }
        }
    }

    private fun queryDirectory(
        directory: DirectoryColumn,
        query: String,
        displayOrder: DisplayOrder,
    ): Flow<ContactDirectoryResult> {
        val contactDirectory = contactDirectoryMapper.map(directory)
        return contactsRepository
            .queryDirectoryContacts(directory.id, query)
            .map { columns ->
                ContactDirectoryResult(
                    directory = contactDirectory,
                    contacts = columns.map { contactItemMapper.map(it, displayOrder) },
                )
            }
            .onStart { emit(ContactDirectoryResult(contactDirectory, isLoading = true)) }
    }
}
