package com.android.contacts.data.rawcontacts.model

internal data class DeletableRawContact(
    val id: Long,
    val contactId: Long,
    val lookupKey: String?,
    val displayName: String?,
    val displayNameAlt: String?,
    val accountType: String?,
    val accountDataSet: String?,
)
