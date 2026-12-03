package com.android.contacts.ui.interactions.nonphone.screen.model

import androidx.compose.runtime.Immutable

@Immutable
internal sealed interface NonPhoneUiState {
    data object Hidden : NonPhoneUiState

    data class Showing(
        val phoneNumber: String,
    ) : NonPhoneUiState
}
