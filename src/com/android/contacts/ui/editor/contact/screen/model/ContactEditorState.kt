package com.android.contacts.ui.editor.contact.screen.model

import com.android.contacts.model.RawContactDelta

internal sealed interface ContactEditorState {

    data object Loading : ContactEditorState

    data class Ready(
        val deltas: List<RawContactDelta>,
    ) : ContactEditorState
}
