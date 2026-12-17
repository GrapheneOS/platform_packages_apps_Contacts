package com.android.contacts.ui.interactions.importing.screen.model

import com.android.contacts.domain.accounts.model.AccountModel

internal sealed interface ImportAction {
    data object Dismissed : ImportAction
    data object VCardClicked : ImportAction
    data class SimOptionClicked(
        val simCardOption: SimCardOption,
    ) : ImportAction
    data class AccountChosen(
        val account: AccountModel,
    ) : ImportAction
}
