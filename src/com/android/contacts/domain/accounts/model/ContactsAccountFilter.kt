package com.android.contacts.domain.accounts.model

import android.os.Parcelable
import com.android.contacts.data.accounts.model.AccountModel
import kotlinx.parcelize.Parcelize

@Parcelize
internal sealed interface ContactsAccountFilter : Parcelable {

    data object All : ContactsAccountFilter

    data class One(
        val account: AccountModel,
    ) : ContactsAccountFilter
}
