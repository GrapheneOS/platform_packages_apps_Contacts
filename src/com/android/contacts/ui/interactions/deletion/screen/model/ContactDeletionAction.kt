package com.android.contacts.ui.interactions.deletion.screen.model

internal sealed interface ContactDeletionAction {
    data object ConfirmClicked : ContactDeletionAction
    data object Dismissed : ContactDeletionAction
}
