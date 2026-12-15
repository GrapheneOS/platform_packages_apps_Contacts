package com.android.contacts.data.contacts.delegate

import android.content.ContentResolver
import android.provider.ContactsContract.Contacts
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

        val idsList = contactIds.joinToString(",")
        val contactNames = queryContactNames(idsList) ?: return@withContext null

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
                    val names = contactNames[contactId]
                    add(
                        DeletableRawContact(
                            id = cursor.getLong(RAW_CONTACT_ID),
                            contactId = contactId,
                            displayName = names?.first,
                            displayNameAlt = names?.second,
                            accountType = cursor.getString(ACCOUNT_TYPE),
                            accountDataSet = cursor.getString(DATA_SET),
                        ),
                    )
                }
            }
        }
    }

    private fun queryContactNames(idsList: String): Map<Long, Pair<String?, String?>>? {
        return contentResolver.query(
            Contacts.CONTENT_URI,
            CONTACT_NAMES_PROJECTION,
            CONTACT_NAMES_SELECTION_PREFIX + idsList + CONTACT_NAMES_SELECTION_SUFFIX,
            null,
            null,
        )?.use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(
                        cursor.getLong(CONTACT_NAMES_ID),
                        cursor.getString(CONTACT_NAMES_DISPLAY_NAME) to
                            cursor.getString(CONTACT_NAMES_DISPLAY_NAME_ALT),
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
        )
        private const val RAW_CONTACT_ID = 0
        private const val ACCOUNT_TYPE = 1
        private const val DATA_SET = 2
        private const val CONTACT_ID = 3

        @VisibleForTesting
        val CONTACT_NAMES_PROJECTION = arrayOf(
            Contacts._ID,
            Contacts.DISPLAY_NAME_PRIMARY,
            Contacts.DISPLAY_NAME_ALTERNATIVE,
        )
        private const val CONTACT_NAMES_ID = 0
        private const val CONTACT_NAMES_DISPLAY_NAME = 1
        private const val CONTACT_NAMES_DISPLAY_NAME_ALT = 2

        @VisibleForTesting
        const val CONTACT_NAMES_SELECTION_PREFIX = "${Contacts._ID} IN ("
        const val CONTACT_NAMES_SELECTION_SUFFIX = ")"

        @VisibleForTesting
        const val SELECTION_PREFIX =
            "${RawContacts.DELETED}=0 AND ${RawContacts.CONTACT_ID} IN ("
        const val SELECTION_SUFFIX = ")"
    }
}
