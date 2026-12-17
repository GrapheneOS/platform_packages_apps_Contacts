package com.android.contacts.ui.interactions.nonphone.screen

import android.net.Uri
import android.telecom.PhoneAccount
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneAction as Action
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneEffect as Effect
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneUiState as State
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

internal interface NonPhoneScreenModel {
    val effects: Flow<Effect>
    val uiState: StateFlow<State>

    fun onAction(action: Action)
}

@HiltViewModel
internal class NonPhoneViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
) : ViewModel(),
    NonPhoneScreenModel {

    private val _effects = Channel<Effect>(capacity = Channel.BUFFERED)
    override val effects: Flow<Effect> = _effects.receiveAsFlow()

    private val phoneNumber: String? =
        parsePhoneNumber(savedStateHandle[EXTRA_DATA] as? Uri)

    private val _uiState = MutableStateFlow(
        phoneNumber?.let(State::Showing) ?: State.Hidden,
    )
    override val uiState: StateFlow<State> = _uiState.asStateFlow()

    init {
        if (phoneNumber == null) {
            emitEffect(Effect.Close)
        }
    }

    override fun onAction(action: Action) {
        when (action) {
            Action.AddToContactsClicked -> {
                val phoneNumber = phoneNumber ?: return
                emitEffect(Effect.AddToContacts(phoneNumber))
            }
            Action.Dismissed -> {
                emitEffect(Effect.Close)
            }
        }
    }

    private fun emitEffect(effect: Effect) {
        _effects.trySend(effect)
    }

    private fun parsePhoneNumber(data: Uri?): String? {
        val scheme = data?.scheme
        val number = data?.schemeSpecificPart?.trim()
        return when {
            scheme != PhoneAccount.SCHEME_TEL -> {
                Log.w(TAG, "Invalid data: $data")
                null
            }
            number.isNullOrEmpty() -> {
                Log.w(TAG, "Missing phone number: $data")
                null
            }
            else -> number
        }
    }

    companion object {
        private const val TAG = "NonPhoneViewModel"
        const val EXTRA_DATA = "internal_data"
    }
}
