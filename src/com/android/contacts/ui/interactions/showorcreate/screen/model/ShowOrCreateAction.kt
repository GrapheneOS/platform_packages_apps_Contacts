package com.android.contacts.ui.interactions.showorcreate.screen.model

internal sealed interface ShowOrCreateAction {
    data object CreateDismissed : ShowOrCreateAction
    data object CreateConfirmed : ShowOrCreateAction
}
