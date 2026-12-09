package com.android.contacts.domain.vcard.model

import android.net.Uri

internal sealed interface ImportNfcVCardResult {

    data class Imported(
        val contactLookupUri: Uri?,
    ) : ImportNfcVCardResult

    data class Failed(
        val error: ImportVCardError,
    ) : ImportNfcVCardResult

    data object Canceled : ImportNfcVCardResult
}
