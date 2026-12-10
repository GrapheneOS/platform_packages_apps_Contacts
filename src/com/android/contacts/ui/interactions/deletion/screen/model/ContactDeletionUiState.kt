package com.android.contacts.ui.interactions.deletion.screen.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

@Immutable
internal sealed interface ContactDeletionUiState {
    data object Loading : ContactDeletionUiState

    data class Confirming(
        @param:StringRes val messageRes: Int,
        @param:StringRes val positiveButtonRes: Int,
    ) : ContactDeletionUiState
}
