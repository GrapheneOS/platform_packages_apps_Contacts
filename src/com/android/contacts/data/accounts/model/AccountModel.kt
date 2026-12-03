package com.android.contacts.data.accounts.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
internal data class AccountModel(
    val name: String?,
    val type: String? = null,
    val dataSet: String? = null,
) : Parcelable {
    val isNullAccount
        get() = this == NULL

    companion object {
        val NULL = AccountModel(null, null, null)
    }
}
