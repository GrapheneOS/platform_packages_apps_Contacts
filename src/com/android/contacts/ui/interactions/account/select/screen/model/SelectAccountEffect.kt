package com.android.contacts.ui.interactions.account.select.screen.model

import com.android.contacts.data.accounts.model.AccountModel

internal sealed interface SelectAccountEffect {
    data class Close(
        val account: AccountModel?,
    ) : SelectAccountEffect
}
