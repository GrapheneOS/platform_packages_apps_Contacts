package com.android.contacts.data.rawcontacts.delegate

import android.content.ContentResolver
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.RawContacts
import androidx.annotation.VisibleForTesting
import com.android.contacts.data.rawcontacts.model.DeletableRawContact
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

        val idsList = contactIds.joinToString(",")
        val contacts = queryContacts(idsList) ?: return@withContext null

        contentResolver.query(
            RawContacts.CONTENT_URI,
            PROJECTION,
            SELECTION_PREFIX + idsList + SELECTION_SUFFIX,
            null,
            null,
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(CONTACT_ID)
                    val contact = contacts[contactId]
                    add(
                        DeletableRawContact(
                            id = cursor.getLong(RAW_CONTACT_ID),
                            contactId = contactId,
                            lookupKey = contact?.lookupKey,
                            displayName = contact?.displayName,
                            displayNameAlt = contact?.displayNameAlt,
                            accountType = cursor.getString(ACCOUNT_TYPE),
                            accountDataSet = cursor.getString(DATA_SET),
                        ),
                    )
                }
            }
        }
    }

    private fun queryContacts(idsList: String): Map<Long, ContactRow>? {
        return contentResolver.query(
            Contacts.CONTENT_URI,
            CONTACTS_PROJECTION,
            CONTACTS_SELECTION_PREFIX + idsList + CONTACTS_SELECTION_SUFFIX,
            null,
            null,
        )?.use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(
                        cursor.getLong(CONTACTS_ID),
                        ContactRow(
                            lookupKey = cursor.getString(CONTACTS_LOOKUP_KEY),
                            displayName = cursor.getString(CONTACTS_DISPLAY_NAME),
                            displayNameAlt = cursor.getString(CONTACTS_DISPLAY_NAME_ALT),
                        ),
                    )
                }
            }
        }
    }

    private class ContactRow(
        val lookupKey: String?,
        val displayName: String?,
        val displayNameAlt: String?,
    )

    companion object {
        @VisibleForTesting
        val PROJECTION = arrayOf(
            RawContacts._ID,
            RawContacts.ACCOUNT_TYPE,
            RawContacts.DATA_SET,
            RawContacts.CONTACT_ID,
        )
        private const val RAW_CONTACT_ID = 0
        private const val ACCOUNT_TYPE = 1
        private const val DATA_SET = 2
        private const val CONTACT_ID = 3

        @VisibleForTesting
        val CONTACTS_PROJECTION = arrayOf(
            Contacts._ID,
            Contacts.LOOKUP_KEY,
            Contacts.DISPLAY_NAME_PRIMARY,
            Contacts.DISPLAY_NAME_ALTERNATIVE,
        )
        private const val CONTACTS_ID = 0
        private const val CONTACTS_LOOKUP_KEY = 1
        private const val CONTACTS_DISPLAY_NAME = 2
        private const val CONTACTS_DISPLAY_NAME_ALT = 3

        @VisibleForTesting
        const val CONTACTS_SELECTION_PREFIX = "${Contacts._ID} IN ("
        const val CONTACTS_SELECTION_SUFFIX = ")"

        @VisibleForTesting
        const val SELECTION_PREFIX =
            "${RawContacts.DELETED}=0 AND ${RawContacts.CONTACT_ID} IN ("
        const val SELECTION_SUFFIX = ")"
    }
}
