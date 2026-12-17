package com.android.contacts.ui.interactions.nonphone.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.R
import com.android.contacts.ui.core.ContactsPreviewTheme
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_ADD_TO_CONTACTS_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_CLOSE_BUTTON_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_DIALOG_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NON_PHONE_NUMBER_TEST_TAG
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneAction as Action
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneUiState as State

@Composable
internal fun NonPhoneDialog(
    effectHandler: NonPhoneEffectHandler,
    modifier: Modifier = Modifier,
    screenModel: NonPhoneScreenModel = viewModel<NonPhoneViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(screenModel) {
        screenModel.effects.collect(effectHandler::handle)
    }

    NonPhoneDialogContent(
        uiState = uiState,
        onAction = screenModel::onAction,
        modifier = modifier,
    )
}

@Composable
private fun NonPhoneDialogContent(
    uiState: State,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        State.Hidden -> {
        }
        is State.Showing -> {
            AlertDialog(
                onDismissRequest = { onAction(Action.Dismissed) },
                title = {
                    Text(stringResource(R.string.non_phone_caption))
                },
                text = {
                    SelectionContainer {
                        Text(
                            text = uiState.phoneNumber,
                            modifier = Modifier.testTag(NON_PHONE_NUMBER_TEST_TAG),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { onAction(Action.AddToContactsClicked) },
                        modifier = Modifier.testTag(NON_PHONE_ADD_TO_CONTACTS_BUTTON_TEST_TAG),
                    ) {
                        Text(stringResource(R.string.non_phone_add_to_contacts))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { onAction(Action.Dismissed) },
                        modifier = Modifier.testTag(NON_PHONE_CLOSE_BUTTON_TEST_TAG),
                    ) {
                        Text(stringResource(R.string.non_phone_close))
                    }
                },
                modifier = modifier.testTag(NON_PHONE_DIALOG_TEST_TAG),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NonPhoneDialogPreview() {
    ContactsPreviewTheme {
        Box(Modifier.fillMaxSize()) {
            NonPhoneDialogContent(
                uiState = State.Showing("+1 555-0100"),
                onAction = {},
            )
        }
    }
}
