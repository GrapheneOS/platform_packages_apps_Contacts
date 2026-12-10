package com.android.contacts.domain.contacts.model

internal data class ContactDeletionInfo(
    val contactIds: List<Long>,
    val names: List<String>,
    val writableCount: Int,
    val readOnlyCount: Int,
)
