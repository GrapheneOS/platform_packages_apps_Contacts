package com.android.contacts.ui.editor.contact.screen.model

import android.net.Uri
import android.os.Bundle
import com.android.contacts.domain.accounts.model.AccountModel

internal data class ContactEditorArguments(
    val mode: ContactEditorMode,
    val account: AccountModel?,
    val addToDefaultDirectory: Boolean,
    val isNewLocalProfile: Boolean,
    val disableDeleteMenuOption: Boolean,
    val finishOnSaveCompleted: Boolean,
    val prefillExtras: Bundle?,
)

internal sealed interface ContactEditorMode {

    data object Insert : ContactEditorMode

    sealed interface Edit : ContactEditorMode {
        val lookupUri: Uri
    }

    data class EditRawContact(
        override val lookupUri: Uri,
        val rawContactId: Long,
    ) : Edit

    data class AddRawContactToContact(
        override val lookupUri: Uri,
    ) : Edit
}
