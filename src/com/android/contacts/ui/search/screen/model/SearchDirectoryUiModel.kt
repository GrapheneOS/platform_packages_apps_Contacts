package com.android.contacts.ui.search.screen.model

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

@Immutable
internal data class SearchDirectoryUiModel(
    val id: Long,
    val name: String,
    val isLoading: Boolean,
    val results: ImmutableList<SearchResultUiModel>,
)
