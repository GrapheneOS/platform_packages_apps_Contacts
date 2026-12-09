package com.android.contacts.ui.vcard.nfc.screen

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.ui.core.CollectEvents
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardAction

@Composable
internal fun NfcImportVCardScreen(
    effectHandler: NfcImportVCardEffectHandler,
    screenModel: NfcImportVCardScreenModel = viewModel<NfcImportVCardViewModel>(),
) {
    CollectEvents(screenModel.effects, effectHandler::handle)

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        screenModel.onAction(NfcImportVCardAction.ScreenResumed)
    }
}
