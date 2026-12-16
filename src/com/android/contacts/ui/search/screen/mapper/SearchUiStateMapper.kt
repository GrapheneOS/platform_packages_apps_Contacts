package com.android.contacts.ui.search.screen.mapper

import com.android.contacts.domain.contacts.model.ContactDirectoryResult
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactSearchResult
import com.android.contacts.ui.common.mapper.ContactDirectoryNameMapper
import com.android.contacts.ui.common.mapper.ContactUiModelMapper
import com.android.contacts.ui.common.text.highlightSearch
import com.android.contacts.ui.search.screen.model.SearchContentState as Content
import com.android.contacts.ui.search.screen.model.SearchDirectoryUiModel
import com.android.contacts.ui.search.screen.model.SearchResultUiModel
import com.android.contacts.ui.search.screen.model.SearchState as State
import com.android.contacts.ui.search.screen.model.SearchUiState as UiState
import javax.inject.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal fun interface SearchUiStateMapper {
    fun map(state: State, content: Content): UiState
}

internal class SearchUiStateMapperImpl @Inject constructor(
    private val contactUiModelMapper: ContactUiModelMapper,
    private val contactDirectoryNameMapper: ContactDirectoryNameMapper,
) : SearchUiStateMapper {

    override fun map(state: State, content: Content): UiState {
        val loaded = content as? Content.Loaded
        val directories = loaded?.results?.directories
            ?.filter { it.isLoading || it.contacts.any() }
            .orEmpty()
        return UiState(
            query = state.query,
            requestInitialFocus = state.requestInitialFocus,
            isSearching = when (content) {
                Content.Idle -> false
                Content.Searching -> true
                is Content.Loaded -> content.isRefreshing
            },
            resultsQuery = loaded?.query.orEmpty(),
            results = loaded?.results?.contacts
                ?.map { it.toUiModel(loaded.query) }
                ?.toImmutableList()
                ?: persistentListOf(),
            directories = directories
                .map { it.toUiModel(loaded?.query.orEmpty()) }
                .toImmutableList(),
            isEmpty = loaded != null &&
                !loaded.isRefreshing &&
                loaded.results.contacts.isEmpty() &&
                directories.isEmpty(),
        )
    }

    private fun ContactSearchResult.toUiModel(query: String): SearchResultUiModel {
        return contact.toUiModel(query, matchedData)
    }

    private fun ContactDirectoryResult.toUiModel(query: String): SearchDirectoryUiModel {
        return SearchDirectoryUiModel(
            id = directory.id,
            name = contactDirectoryNameMapper.map(directory),
            isLoading = isLoading,
            results = contacts
                .map { it.toUiModel(query) }
                .toImmutableList(),
        )
    }

    private fun ContactItem.toUiModel(
        query: String,
        matchedData: String? = null,
    ): SearchResultUiModel {
        val contactUiModel = contactUiModelMapper.map(this)
        return SearchResultUiModel(
            key = key,
            name = contactUiModel.name.highlightSearch(query),
            matchedData = matchedData?.highlightSearch(query),
            avatarImage = contactUiModel.avatarImage,
        )
    }
}
