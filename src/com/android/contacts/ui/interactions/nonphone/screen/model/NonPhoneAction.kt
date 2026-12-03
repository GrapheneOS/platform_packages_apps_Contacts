package com.android.contacts.ui.interactions.nonphone.screen.model

internal sealed interface NonPhoneAction {
    data object AddToContactsClick : NonPhoneAction
    data object Dismiss : NonPhoneAction
}
