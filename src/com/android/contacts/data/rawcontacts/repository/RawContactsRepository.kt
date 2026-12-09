package com.android.contacts.data.rawcontacts.repository

import com.android.contacts.data.rawcontacts.delegate.GetContactLookupUriRepositoryDelegate
import com.android.contacts.data.rawcontacts.delegate.GetContactLookupUriRepositoryDelegateImpl
import com.android.contacts.data.rawcontacts.delegate.LoadRawContactsRepositoryDelegate
import com.android.contacts.data.rawcontacts.delegate.LoadRawContactsRepositoryDelegateImpl
import com.android.contacts.data.rawcontacts.delegate.QueryDeletableRawContactsRepositoryDelegate
import com.android.contacts.data.rawcontacts.delegate.QueryDeletableRawContactsRepositoryDelegateImpl
import javax.inject.Inject

internal interface RawContactsRepository :
    GetContactLookupUriRepositoryDelegate,
    LoadRawContactsRepositoryDelegate,
    QueryDeletableRawContactsRepositoryDelegate

internal class RawContactsRepositoryImpl @Inject constructor(
    private val getContactLookupUri: GetContactLookupUriRepositoryDelegateImpl,
    private val loadRawContactsRepositoryDelegateImpl: LoadRawContactsRepositoryDelegateImpl,
    private val queryDeletableRawContacts: QueryDeletableRawContactsRepositoryDelegateImpl,
) : RawContactsRepository,
    GetContactLookupUriRepositoryDelegate by getContactLookupUri,
    LoadRawContactsRepositoryDelegate by loadRawContactsRepositoryDelegateImpl,
    QueryDeletableRawContactsRepositoryDelegate by queryDeletableRawContacts
