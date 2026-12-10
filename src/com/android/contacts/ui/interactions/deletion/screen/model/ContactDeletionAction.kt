package com.android.contacts.ui.interactions.deletion.screen.model

internal sealed interface ContactDeletionAction {
    data object ConfirmClick : ContactDeletionAction
    data object Dismiss : ContactDeletionAction
}
