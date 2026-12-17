package com.android.contacts.ui.interactions.deletion.screen

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.R
import com.android.contacts.ui.core.CollectEvents
import com.android.contacts.ui.core.ContactsPreviewDialog
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_CANCEL_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_CONFIRM_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_DIALOG_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.CONTACT_DELETION_MESSAGE_TEST_TAG
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionAction as Action
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State

@Composable
internal fun ContactDeletionDialog(
    effectHandler: ContactDeletionEffectHandler,
    screenModel: ContactDeletionScreenModel = viewModel<ContactDeletionViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    CollectEvents(screenModel.effects, effectHandler::handle)

    ContactDeletionDialogContent(
        uiState = uiState,
        onAction = screenModel::onAction,
    )
}

@Composable
private fun ContactDeletionDialogContent(
    uiState: State,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        State.Loading -> {
        }
        is State.Confirming -> {
            AlertDialog(
                onDismissRequest = { onAction(Action.Dismissed) },
                text = {
                    Text(
                        text = stringResource(uiState.messageRes),
                        modifier = Modifier.testTag(CONTACT_DELETION_MESSAGE_TEST_TAG),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { onAction(Action.ConfirmClicked) },
                        modifier = Modifier.testTag(CONTACT_DELETION_CONFIRM_BUTTON_TEST_TAG),
                    ) {
                        Text(stringResource(uiState.positiveButtonRes))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onAction(Action.Dismissed) },
                        modifier = Modifier.testTag(CONTACT_DELETION_CANCEL_BUTTON_TEST_TAG),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
                modifier = modifier.testTag(CONTACT_DELETION_DIALOG_TEST_TAG),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ContactDeletionDialogPreview() {
    ContactsPreviewDialog {
        ContactDeletionDialogContent(
            uiState = State.Confirming(
                messageRes = R.string.deleteConfirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            ),
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ContactDeletionDialogReadOnlyPreview() {
    ContactsPreviewDialog {
        ContactDeletionDialogContent(
            uiState = State.Confirming(
                messageRes = R.string.readOnlyContactWarning,
                positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
            ),
            onAction = {},
        )
    }
}
