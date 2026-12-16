package com.android.contacts.ui.editor.contact.screen.mapper

import com.android.contacts.ui.editor.contact.screen.model.ContactEditorArguments
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorMode
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorState as State
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorUiState as UiState
import javax.inject.Inject

internal fun interface ContactEditorUiStateMapper {
    fun map(
        arguments: ContactEditorArguments?,
        state: State,
    ): UiState
}

internal class ContactEditorUiStateMapperImpl @Inject constructor() : ContactEditorUiStateMapper {

    override fun map(
        arguments: ContactEditorArguments?,
        state: State,
    ): UiState {
        return UiState(
            isLoading = state is State.Loading,
            isEdit = arguments?.mode is ContactEditorMode.Edit,
        )
    }
}
