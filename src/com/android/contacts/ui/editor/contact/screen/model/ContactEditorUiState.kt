package com.android.contacts.ui.editor.contact.screen.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class ContactEditorUiState(
    val isLoading: Boolean = true,
    val isEdit: Boolean = false,
)
