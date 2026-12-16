package com.android.contacts.ui.editor.contact.screen

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.contacts.data.editor.repository.ContactEditorRepository
import com.android.contacts.model.RawContactDelta
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorUiStateMapper
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorAction as Action
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorArguments
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorEffect as Effect
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorMode
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorState as State
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorUiState as UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal interface ContactEditorScreenModel {
    val effects: Flow<Effect>
    val uiState: StateFlow<UiState>

    fun bind(arguments: ContactEditorArguments)

    fun onAction(action: Action)
}

@HiltViewModel
internal class ContactEditorViewModel @Inject constructor(
    private val contactEditorRepository: ContactEditorRepository,
    private val uiStateMapper: ContactEditorUiStateMapper,
) : ViewModel(),
    ContactEditorScreenModel {

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    override val effects: Flow<Effect> = _effects.receiveAsFlow()

    private val arguments = MutableStateFlow<ContactEditorArguments?>(null)
    private val state = MutableStateFlow<State>(State.Loading)

    override val uiState: StateFlow<UiState> by lazy {
        combine(
            arguments,
            state,
            uiStateMapper::map,
        ).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MILLIS),
            initialValue = uiStateMapper.map(arguments.value, state.value),
        )
    }

    override fun bind(arguments: ContactEditorArguments) {
        if (!this.arguments.compareAndSet(null, arguments)) return

        when (val mode = arguments.mode) {
            ContactEditorMode.Insert -> {
                state.value = State.Ready(deltas = emptyList())
            }
            is ContactEditorMode.Edit -> {
                loadContact(mode.lookupUri)
            }
        }
    }

    override fun onAction(action: Action) {
        when (action) {
            Action.CloseClicked -> emitEffect(Effect.Close)
        }
    }

    private fun loadContact(lookupUri: Uri) {
        viewModelScope.launch {
            val contact = contactEditorRepository.loadContact(lookupUri)
            if (contact == null) {
                emitEffect(Effect.ShowErrorAndClose)
                return@launch
            }

            state.value = State.Ready(
                deltas = contact.rawContacts.orEmpty().map(RawContactDelta::fromBefore),
            )
        }
    }

    private fun emitEffect(effect: Effect) {
        _effects.trySend(effect)
    }

    private companion object {
        const val STATE_STOP_TIMEOUT_MILLIS = 5_000L
    }
}
