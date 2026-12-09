package com.android.contacts.ui.vcard.export.screen

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.ui.core.CollectEvents
import com.android.contacts.ui.vcard.export.screen.model.ExportVCardAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportVCardDialog(
    effectHandler: ExportVCardEffectHandler,
    screenModel: ExportVCardScreenModel = viewModel<ExportVCardViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    CollectEvents(screenModel.effects, effectHandler::handle)

    ExportVCardContent(
        uiState = uiState,
        onAction = screenModel::onAction,
    )

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        screenModel.onAction(ExportVCardAction.ScreenResumed)
    }
}
