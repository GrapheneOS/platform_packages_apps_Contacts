package com.android.contacts.ui.debug.model

internal enum class NfcVCardSample(
    val label: String,
    val mimeType: String,
    val payload: String,
) {
    V21(
        label = "vCard 2.1",
        mimeType = "text/x-vcard",
        payload = """
            BEGIN:VCARD
            VERSION:2.1
            N:Nfc;Twentyone;;;
            FN:Twentyone Nfc
            TEL;CELL:+15550100021
            EMAIL:twentyone.nfc@example.com
            END:VCARD
        """,
    ),
    V30(
        label = "vCard 3.0",
        mimeType = "text/vcard",
        payload = """
            BEGIN:VCARD
            VERSION:3.0
            N:Nfc;Thirty;;;
            FN:Thirty Nfc
            TEL;TYPE=CELL:+15550100030
            EMAIL:thirty.nfc@example.com
            END:VCARD
        """,
    ),
    V40(
        label = "vCard 4.0",
        mimeType = "text/vcard",
        payload = """
            BEGIN:VCARD
            VERSION:4.0
            N:Nfc;Forty;;;
            FN:Forty Nfc
            TEL;TYPE=cell:+15550100040
            EMAIL:forty.nfc@example.com
            END:VCARD
        """,
    ),
    TwoContacts(
        label = "Two contacts (vCard 3.0)",
        mimeType = "text/vcard",
        payload = """
            BEGIN:VCARD
            VERSION:3.0
            N:Nfc;First;;;
            FN:First Nfc
            TEL;TYPE=CELL:+15550100001
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            N:Nfc;Second;;;
            FN:Second Nfc
            TEL;TYPE=CELL:+15550100002
            END:VCARD
        """,
    ),
    Invalid(
        label = "Invalid payload",
        mimeType = "text/vcard",
        payload = "This is not a vCard",
    ),
    ;

    // vCard requires CRLF line endings
    val bytes: ByteArray
        get() = payload.trimIndent().replace("\n", "\r\n").plus("\r\n").toByteArray()
}
