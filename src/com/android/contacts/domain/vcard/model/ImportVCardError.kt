package com.android.contacts.domain.vcard.model

internal enum class ImportVCardError {
    OutOfMemory,
    Io,
    NotSupported,
    Rejected,
    Unknown,
}
