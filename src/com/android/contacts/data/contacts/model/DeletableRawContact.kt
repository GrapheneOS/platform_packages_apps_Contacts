package com.android.contacts.data.contacts.model

internal data class DeletableRawContact(
    val id: Long,
    val contactId: Long,
    val displayName: String?,
    val displayNameAlt: String?,
    val accountType: String?,
    val accountDataSet: String?,
)
