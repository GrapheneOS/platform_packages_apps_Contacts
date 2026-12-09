package com.android.contacts.ui.vcard.nfc.screen.model

import com.android.contacts.domain.accounts.model.AccountModel

internal sealed interface NfcImportVCardAction {
    data object ScreenResumed : NfcImportVCardAction
    data class AccountSelected(
        val account: AccountModel?,
    ) : NfcImportVCardAction
}
