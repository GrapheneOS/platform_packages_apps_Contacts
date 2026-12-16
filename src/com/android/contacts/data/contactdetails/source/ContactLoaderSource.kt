package com.android.contacts.data.contactdetails.source

import android.content.Context
import android.net.Uri
import com.android.contacts.model.ContactLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal interface ContactLoaderSource {
    fun create(
        lookupUri: Uri,
        loadGroupMetaData: Boolean = true,
        postViewNotification: Boolean = true,
        computeFormattedPhoneNumber: Boolean = true,
    ): ContactLoader
}

internal class ContactLoaderSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ContactLoaderSource {

    override fun create(
        lookupUri: Uri,
        loadGroupMetaData: Boolean,
        postViewNotification: Boolean,
        computeFormattedPhoneNumber: Boolean,
    ): ContactLoader {
        return ContactLoader(
            context,
            lookupUri,
            loadGroupMetaData,
            postViewNotification,
            computeFormattedPhoneNumber,
        )
    }
}
