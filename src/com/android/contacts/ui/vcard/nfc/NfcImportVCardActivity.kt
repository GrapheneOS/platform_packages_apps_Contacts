package com.android.contacts.ui.vcard.nfc

import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.android.contacts.activities.RequestPermissionsActivity
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.nfc.screen.NfcImportVCardEffectHandlerImpl
import com.android.contacts.ui.vcard.nfc.screen.NfcImportVCardScreen
import com.android.contacts.ui.vcard.nfc.screen.NfcImportVCardViewModel
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardAction as Action
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NfcImportVCardActivity : ComponentActivity() {

    private val viewModel by viewModels<NfcImportVCardViewModel>()

    private val selectAccountLauncher = registerForActivityResult(
        SelectAccountActivity.Contract(),
    ) { viewModel.onAction(Action.AccountSelected(it)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (RequestPermissionsActivity.startPermissionActivityIfNeeded(this)) {
            return
        }

        if (readVCardPayload() == null) {
            finish()
            return
        }

        val effectHandler = NfcImportVCardEffectHandlerImpl(
            activity = this,
            selectAccountLauncher = selectAccountLauncher,
        )

        setContent {
            NfcImportVCardScreen(
                effectHandler = effectHandler,
                screenModel = viewModel,
            )
        }
    }

    override val defaultViewModelCreationExtras: CreationExtras
        get() {
            return CreationExtras(super.defaultViewModelCreationExtras) {
                set(
                    DEFAULT_ARGS_KEY,
                    Bundle().apply {
                        putByteArray(NfcImportVCardViewModel.KEY_PAYLOAD, readVCardPayload())
                    },
                )
            }
        }

    private fun readVCardPayload(): ByteArray? {
        return when {
            intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED -> {
                Log.w(TAG, "Unknown intent $intent")
                null
            }
            intent.type !in VCARD_MIME_TYPES -> {
                Log.w(TAG, "Not a vCard: ${intent.type}")
                null
            }
            else -> {
                intent
                    .getParcelableArrayExtra(
                        NfcAdapter.EXTRA_NDEF_MESSAGES,
                        NdefMessage::class.java,
                    )
                    ?.firstOrNull()
                    ?.records
                    ?.firstOrNull()
                    ?.payload
            }
        }
    }

    private companion object {
        const val TAG = "NfcImportVCardActivity"
        val VCARD_MIME_TYPES = setOf("text/vcard", "text/x-vcard")
    }
}
