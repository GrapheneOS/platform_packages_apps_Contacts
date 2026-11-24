package com.android.contacts.ui.vcard.nfc.screen

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.repository.AccountsRepository
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportNfcVCardResult
import com.android.contacts.domain.vcard.model.ImportVCardError
import com.android.contacts.domain.vcard.usecase.ImportNfcVCards
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardAction
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal interface NfcImportVCardScreenModel {
    val effects: Flow<NfcImportVCardEffect>

    fun onAction(action: NfcImportVCardAction)
}

@HiltViewModel
internal class NfcImportVCardViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val accountsRepository: AccountsRepository,
    private val importNfcVCards: ImportNfcVCards,
) : ViewModel(),
    NfcImportVCardScreenModel {

    private val _effects = Channel<NfcImportVCardEffect>(capacity = Channel.BUFFERED)
    override val effects: Flow<NfcImportVCardEffect> = _effects.receiveAsFlow()

    private var hasResumedOnce: Boolean = false
    private var importJob: Job? = null

    private val payload: ByteArray?
        get() = savedStateHandle[KEY_PAYLOAD]

    private var isSelectingAccount: Boolean
        get() = savedStateHandle[KEY_SELECTING_ACCOUNT] ?: false
        set(value) {
            savedStateHandle[KEY_SELECTING_ACCOUNT] = value
        }

    private var importStarted: Boolean
        get() = savedStateHandle[KEY_IMPORT_STARTED] ?: false
        set(value) {
            savedStateHandle[KEY_IMPORT_STARTED] = value
        }

    override fun onAction(action: NfcImportVCardAction) {
        when (action) {
            NfcImportVCardAction.ScreenResumed -> onScreenResumed()
            is NfcImportVCardAction.AccountSelected -> onAccountSelected(action.account)
        }
    }

    private fun emitEffect(effect: NfcImportVCardEffect) {
        _effects.trySend(effect)
    }

    private fun onScreenResumed() {
        if (hasResumedOnce) return
        hasResumedOnce = true

        when {
            importJob != null -> Unit
            importStarted -> emitEffect(NfcImportVCardEffect.Close)
            isSelectingAccount -> Unit
            else -> resolveAccount()
        }
    }

    private fun resolveAccount() {
        viewModelScope.launch {
            val accounts = accountsRepository.observeAccounts(AccountFilter.CONTACTS_INSERTABLE)
                .first()
                ?.map { it.account }

            if (accounts == null) {
                emitEffect(NfcImportVCardEffect.ShowImportError(ImportVCardError.Unknown))
                emitEffect(NfcImportVCardEffect.Close)
                return@launch
            }

            when (accounts.size) {
                0 -> startImport(AccountModel.NULL)
                1 -> startImport(accounts.single())
                else -> {
                    isSelectingAccount = true
                    emitEffect(NfcImportVCardEffect.SelectAccount)
                }
            }
        }
    }

    private fun onAccountSelected(account: AccountModel?) {
        when (account) {
            null -> emitEffect(NfcImportVCardEffect.Close)
            else -> startImport(account)
        }
    }

    private fun startImport(account: AccountModel) {
        if (importJob != null) return
        val payload = payload
        if (payload == null) {
            emitEffect(NfcImportVCardEffect.Close)
            return
        }
        importStarted = true

        importJob = importNfcVCards(account, payload)
            .onEach(::onImportResult)
            .onCompletion { emitEffect(NfcImportVCardEffect.Close) }
            .launchIn(viewModelScope)
    }

    private fun onImportResult(result: ImportNfcVCardResult) {
        when (result) {
            is ImportNfcVCardResult.Imported -> {
                result.contactLookupUri?.let {
                    emitEffect(NfcImportVCardEffect.OpenContact(it))
                }
            }
            is ImportNfcVCardResult.Failed -> {
                emitEffect(NfcImportVCardEffect.ShowImportError(result.error))
            }
            ImportNfcVCardResult.Canceled -> Unit
        }
    }

    companion object {
        const val KEY_PAYLOAD = "payload"

        @VisibleForTesting
        const val KEY_SELECTING_ACCOUNT = "selecting_account"

        @VisibleForTesting
        const val KEY_IMPORT_STARTED = "import_started"
    }
}
