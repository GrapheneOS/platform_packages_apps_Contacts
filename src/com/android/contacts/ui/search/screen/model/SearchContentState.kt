package com.android.contacts.ui.search.screen.model

import com.android.contacts.domain.contacts.model.ContactSearchResults

internal sealed interface SearchContentState {

    data object Idle : SearchContentState

    data object Searching : SearchContentState

    data class Loaded(
        val query: String,
        val results: ContactSearchResults,
        val isRefreshing: Boolean = false,
    ) : SearchContentState
}
