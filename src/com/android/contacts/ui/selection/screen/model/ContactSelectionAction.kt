package com.android.contacts.ui.selection.screen.model

import com.android.contacts.domain.contacts.model.ContactItemKey

internal sealed interface ContactSelectionAction {

    data object CloseClicked : ContactSelectionAction

    data object SearchClicked : ContactSelectionAction

    data object SubmitClicked : ContactSelectionAction

    data class SearchQueryChanged(
        val query: String,
    ) : ContactSelectionAction

    data class ContactClicked(
        val key: ContactItemKey,
    ) : ContactSelectionAction

    data object CreateClicked : ContactSelectionAction
}
