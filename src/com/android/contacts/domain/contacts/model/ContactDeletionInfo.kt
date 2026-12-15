package com.android.contacts.domain.contacts.model

import android.net.Uri

internal data class ContactDeletionInfo(
    val contactUris: List<Uri>,
    val names: List<String>,
    val writableCount: Int,
    val readOnlyCount: Int,
)
