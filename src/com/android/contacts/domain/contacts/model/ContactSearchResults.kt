package com.android.contacts.domain.contacts.model

internal data class ContactSearchResults(
    val contacts: List<ContactSearchResult> = emptyList(),
    val directories: List<ContactDirectoryResult> = emptyList(),
)
