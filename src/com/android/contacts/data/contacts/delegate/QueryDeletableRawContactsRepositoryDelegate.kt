package com.android.contacts.data.contacts.delegate

import android.content.ContentResolver
import android.provider.ContactsContract.RawContacts
import androidx.annotation.VisibleForTesting
import com.android.contacts.data.contacts.model.DeletableRawContact
import com.android.contacts.di.core.IoDispatcher
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal interface QueryDeletableRawContactsRepositoryDelegate {
    suspend fun queryDeletableRawContacts(contactIds: Collection<Long>): List<DeletableRawContact>?
}

internal class QueryDeletableRawContactsRepositoryDelegateImpl @Inject constructor(
    private val contentResolver: ContentResolver,
    @param:IoDispatcher private val coroutineDispatcher: CoroutineDispatcher,
) : QueryDeletableRawContactsRepositoryDelegate {

    override suspend fun queryDeletableRawContacts(
        contactIds: Collection<Long>,
    ): List<DeletableRawContact>? = withContext(coroutineDispatcher) {
        if (contactIds.isEmpty()) return@withContext emptyList()

        contentResolver.query(
            RawContacts.CONTENT_URI,
            PROJECTION,
            SELECTION_PREFIX + contactIds.joinToString(",") + ")",
            null,
            null,
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        DeletableRawContact(
                            id = cursor.getLong(RAW_CONTACT_ID),
                            contactId = cursor.getLong(CONTACT_ID),
                            displayName = cursor.getString(DISPLAY_NAME),
                            displayNameAlt = cursor.getString(DISPLAY_NAME_ALT),
                            accountType = cursor.getString(ACCOUNT_TYPE),
                            accountDataSet = cursor.getString(DATA_SET),
                        ),
                    )
                }
            }
        }
    }

    companion object {
        @VisibleForTesting
        val PROJECTION = arrayOf(
            RawContacts._ID,
            RawContacts.ACCOUNT_TYPE,
            RawContacts.DATA_SET,
            RawContacts.CONTACT_ID,
            RawContacts.DISPLAY_NAME_PRIMARY,
            RawContacts.DISPLAY_NAME_ALTERNATIVE,
        )
        private const val RAW_CONTACT_ID = 0
        private const val ACCOUNT_TYPE = 1
        private const val DATA_SET = 2
        private const val CONTACT_ID = 3
        private const val DISPLAY_NAME = 4
        private const val DISPLAY_NAME_ALT = 5

        @VisibleForTesting
        const val SELECTION_PREFIX =
            "${RawContacts.DELETED}=0 AND ${RawContacts.CONTACT_ID} IN ("
    }
}
