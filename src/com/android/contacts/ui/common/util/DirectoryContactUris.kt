package com.android.contacts.ui.common.util

import android.net.Uri
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.DIRECTORY_PARAM_KEY
import android.provider.ContactsContract.Directory
import com.android.contacts.domain.contacts.model.ContactItemKey

internal fun ContactItemKey.Directory.toLookupUri(): Uri {
    return Contacts.getLookupUri(id, lookupKey)
        .buildUpon()
        .appendQueryParameter(DIRECTORY_PARAM_KEY, directoryId.toString())
        .build()
}

internal val ContactItemKey.Directory.isEnterprise: Boolean
    get() = Directory.isEnterpriseDirectoryId(directoryId)
