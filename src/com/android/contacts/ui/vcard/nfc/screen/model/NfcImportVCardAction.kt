package com.android.contacts.ui.vcard.nfc.screen.model

import com.android.contacts.data.accounts.model.AccountModel

internal sealed interface NfcImportVCardAction {
    data object ScreenResumed : NfcImportVCardAction
    data class AccountSelected(
        val account: AccountModel?,
    ) : NfcImportVCardAction
}
