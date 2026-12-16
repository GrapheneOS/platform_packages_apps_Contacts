package com.android.contacts.data.editor.repository

import android.net.Uri
import com.android.contacts.data.editor.source.ContactEditorLoaderSource
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.model.Contact
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal interface ContactEditorRepository {
    suspend fun loadContact(lookupUri: Uri): Contact?
}

internal class ContactEditorRepositoryImpl @Inject constructor(
    private val contactLoaderSource: ContactEditorLoaderSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ContactEditorRepository {

    override suspend fun loadContact(lookupUri: Uri): Contact? {
        return withContext(ioDispatcher) {
            contactLoaderSource
                .create(lookupUri)
                .loadInBackground()
                ?.takeIf { it.isLoaded }
        }
    }
}
