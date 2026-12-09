package com.android.contacts.ui.vcard.nfc.screen.model

import android.net.Uri
import com.android.contacts.domain.vcard.model.ImportVCardError

internal sealed interface NfcImportVCardEffect {

    data object SelectAccount : NfcImportVCardEffect

    data class OpenContact(
        val contactLookupUri: Uri,
    ) : NfcImportVCardEffect

    data class ShowImportError(
        val error: ImportVCardError,
    ) : NfcImportVCardEffect

    data object Close : NfcImportVCardEffect
}
