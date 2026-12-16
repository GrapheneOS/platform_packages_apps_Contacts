package com.android.contacts.data.editor.repository

import android.net.Uri
import com.android.contacts.data.contactdetails.source.ContactLoaderSource
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.model.Contact
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal interface ContactEditorRepository {
    suspend fun loadContact(lookupUri: Uri): Contact?
}

internal class ContactEditorRepositoryImpl @Inject constructor(
    private val contactLoaderSource: ContactLoaderSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ContactEditorRepository {

    override suspend fun loadContact(lookupUri: Uri): Contact? {
        return withContext(ioDispatcher) {
            contactLoaderSource
                .create(
                    lookupUri = lookupUri,
                    loadGroupMetaData = true,
                    postViewNotification = false,
                    computeFormattedPhoneNumber = false,
                )
                .loadInBackground()
                ?.takeIf { it.isLoaded }
        }
    }
}
