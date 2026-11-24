package com.android.contacts.data.accounts.model

internal sealed interface SyncOff {

    data object Global : SyncOff

    data class Account(
        val account: AccountModel,
    ) : SyncOff
}
