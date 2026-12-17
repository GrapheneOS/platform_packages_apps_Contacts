package com.android.contacts.ui.interactions.deletion.screen

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.domain.contacts.usecase.GetContactDeletionInfo
import com.android.contacts.ui.interactions.deletion.screen.mapper.ContactDeletionUiStateMapper
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionAction as Action
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionEffect as Effect
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal interface ContactDeletionScreenModel {
    val effects: Flow<Effect>
    val uiState: StateFlow<State>

    fun onAction(action: Action)
}

@HiltViewModel
internal class ContactDeletionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getContactDeletionInfo: GetContactDeletionInfo,
    private val uiStateMapper: ContactDeletionUiStateMapper,
) : ViewModel(),
    ContactDeletionScreenModel {

    private val _effects = Channel<Effect>(capacity = Channel.BUFFERED)
    override val effects: Flow<Effect> = _effects.receiveAsFlow()

    private val _uiState = MutableStateFlow<State>(State.Loading)
    override val uiState: StateFlow<State> = _uiState.asStateFlow()

    private var info: ContactDeletionInfo? = null

    init {
        val contactIds = savedStateHandle.get<LongArray>(EXTRA_CONTACT_IDS)
        when {
            contactIds == null || contactIds.isEmpty() -> {
                Log.e(TAG, "Missing contact IDs")
                emitEffect(Effect.Close)
            }
            else -> {
                load(contactIds.toList())
            }
        }
    }

    override fun onAction(action: Action) {
        when (action) {
            Action.ConfirmClicked -> confirm()
            Action.Dismissed -> emitEffect(Effect.Close)
        }
    }

    private fun load(contactIds: List<Long>) {
        viewModelScope.launch {
            val info = getContactDeletionInfo(contactIds)
            this@ContactDeletionViewModel.info = info
            when (info) {
                null -> emitEffect(Effect.Close)
                else -> _uiState.value = uiStateMapper.map(info)
            }
        }
    }

    private fun confirm() {
        val info = info ?: return
        if (info.contactUris.isEmpty()) {
            Log.e(TAG, "No contacts to delete")
            emitEffect(Effect.Close)
            return
        }
        emitEffect(
            Effect.Delete(
                contactUris = info.contactUris,
                names = info.names,
            ),
        )
    }

    private fun emitEffect(effect: Effect) {
        _effects.trySend(effect)
    }

    companion object {
        private const val TAG = "ContactDeletionViewModel"
        const val EXTRA_CONTACT_IDS = "contact_ids"
    }
}
