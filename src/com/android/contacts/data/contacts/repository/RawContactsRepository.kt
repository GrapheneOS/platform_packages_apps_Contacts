package com.android.contacts.data.contacts.repository

import com.android.contacts.data.contacts.delegate.QueryDeletableRawContactsRepositoryDelegate
import com.android.contacts.data.contacts.delegate.QueryDeletableRawContactsRepositoryDelegateImpl
import javax.inject.Inject

internal interface RawContactsRepository : QueryDeletableRawContactsRepositoryDelegate

internal class RawContactsRepositoryImpl @Inject constructor(
    private val queryDeletableRawContactsRepositoryDelegateImpl:
    QueryDeletableRawContactsRepositoryDelegateImpl,
) : RawContactsRepository,
    QueryDeletableRawContactsRepositoryDelegate by queryDeletableRawContactsRepositoryDelegateImpl
