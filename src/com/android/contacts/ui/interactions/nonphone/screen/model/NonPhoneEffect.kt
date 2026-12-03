package com.android.contacts.ui.interactions.nonphone.screen.model

internal sealed interface NonPhoneEffect {
    data object Close : NonPhoneEffect

    data class AddToContacts(
        val phoneNumber: String,
    ) : NonPhoneEffect
}
