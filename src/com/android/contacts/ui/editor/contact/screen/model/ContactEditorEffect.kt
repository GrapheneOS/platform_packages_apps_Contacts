package com.android.contacts.ui.editor.contact.screen.model

internal sealed interface ContactEditorEffect {

    data object Close : ContactEditorEffect

    data object ShowErrorAndClose : ContactEditorEffect
}
