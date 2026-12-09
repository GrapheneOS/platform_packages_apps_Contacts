package com.android.contacts.domain.contacts.usecase

import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract.Contacts
import android.util.Log
import com.android.contacts.data.rawcontacts.model.DeletableRawContact
import com.android.contacts.data.rawcontacts.repository.RawContactsRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.repository.DisplaySettingsRepository
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.model.AccountTypeManager
import javax.inject.Inject
import kotlinx.coroutines.flow.first

internal fun interface GetContactDeletionInfo {
    suspend operator fun invoke(contactIds: List<Long>): ContactDeletionInfo?
}

internal class GetContactDeletionInfoImpl @Inject constructor(
    private val rawContactsRepository: RawContactsRepository,
    private val displaySettingsRepository: DisplaySettingsRepository,
    private val accountTypeManager: AccountTypeManager,
) : GetContactDeletionInfo {

    override suspend fun invoke(contactIds: List<Long>): ContactDeletionInfo? {
        val rawContacts = rawContactsRepository.queryDeletableRawContacts(contactIds)
        if (rawContacts.isNullOrEmpty()) {
            Log.e(TAG, "Failed to load contacts")
            return null
        }

        val displayOrder = displaySettingsRepository.observeDisplaySettings()
            .first()
            .displayOrder
        val (writable, readOnly) = rawContacts.partition(::isWritable)
        val rawContactsByContact = rawContacts.groupBy { it.contactId }

        return ContactDeletionInfo(
            contactUris = rawContactsByContact.map { (contactId, contactRawContacts) ->
                contactUri(contactId, contactRawContacts.firstNotNullOfOrNull { it.lookupKey })
            },
            names = rawContactsByContact.values.mapNotNull { contactRawContacts ->
                contactRawContacts.firstNotNullOfOrNull { it.preferredName(displayOrder) }
            },
            writableCount = writable.distinctBy { it.id }.size,
            readOnlyCount = readOnly.distinctBy { it.id }.size,
        )
    }

    private fun isWritable(rawContact: DeletableRawContact): Boolean {
        val type = accountTypeManager.getAccountType(
            rawContact.accountType,
            rawContact.accountDataSet,
        )
        return type == null || type.areContactsWritable()
    }

    private fun contactUri(contactId: Long, lookupKey: String?): Uri {
        return lookupKey?.takeIf { it.isNotEmpty() }
            ?.let { Contacts.getLookupUri(contactId, it) }
            ?: ContentUris.withAppendedId(Contacts.CONTENT_URI, contactId)
    }

    private fun DeletableRawContact.preferredName(displayOrder: DisplayOrder): String? {
        val preferred = when (displayOrder) {
            DisplayOrder.GIVEN_NAME_FIRST -> displayName
            DisplayOrder.FAMILY_NAME_FIRST -> displayNameAlt
        }
        return preferred?.takeIf { it.isNotEmpty() } ?: displayName?.takeIf { it.isNotEmpty() }
    }

    companion object {
        private const val TAG = "GetContactDeletionInfo"
    }
}
