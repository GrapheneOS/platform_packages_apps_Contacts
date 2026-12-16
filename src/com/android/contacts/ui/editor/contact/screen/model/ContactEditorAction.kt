package com.android.contacts.ui.editor.contact.screen.model

internal sealed interface ContactEditorAction {

    data object CloseClicked : ContactEditorAction
}
