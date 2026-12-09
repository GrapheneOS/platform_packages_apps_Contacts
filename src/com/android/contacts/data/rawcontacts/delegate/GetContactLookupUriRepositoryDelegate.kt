package com.android.contacts.data.rawcontacts.delegate

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import com.android.contacts.di.core.IoDispatcher
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal interface GetContactLookupUriRepositoryDelegate {
    suspend fun getContactLookupUri(rawContactUri: Uri): Uri?
}

internal class GetContactLookupUriRepositoryDelegateImpl @Inject constructor(
    private val contentResolver: ContentResolver,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : GetContactLookupUriRepositoryDelegate {

    override suspend fun getContactLookupUri(rawContactUri: Uri): Uri? {
        return withContext(ioDispatcher) {
            contentResolver
                .query(
                    SINGLE_DATA_ROW_URI,
                    arrayOf(Data.CONTACT_ID, Data.LOOKUP_KEY),
                    "${Data.RAW_CONTACT_ID} = ?",
                    arrayOf(ContentUris.parseId(rawContactUri).toString()),
                    null,
                )
                ?.use { cursor ->
                    cursor.takeIf { it.moveToFirst() }?.let {
                        Contacts.getLookupUri(it.getLong(0), it.getString(1))
                    }
                }
        }
    }

    private companion object {
        val SINGLE_DATA_ROW_URI: Uri = Data.CONTENT_URI.buildUpon()
            .appendQueryParameter(ContactsContract.LIMIT_PARAM_KEY, "1")
            .build()
    }
}
