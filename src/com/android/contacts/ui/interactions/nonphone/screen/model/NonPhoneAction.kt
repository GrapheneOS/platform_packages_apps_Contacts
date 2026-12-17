package com.android.contacts.ui.interactions.nonphone.screen.model

internal sealed interface NonPhoneAction {
    data object AddToContactsClicked : NonPhoneAction
    data object Dismissed : NonPhoneAction
}
