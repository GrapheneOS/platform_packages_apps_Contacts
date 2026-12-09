package com.android.contacts.data.rawcontacts.model

internal data class RawContactsMetadata(
    val contactId: Long,
    val isUserProfile: Boolean,
    val rawContacts: List<RawContact>,
)
