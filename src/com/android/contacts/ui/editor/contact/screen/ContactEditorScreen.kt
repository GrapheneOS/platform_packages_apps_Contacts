package com.android.contacts.ui.editor.contact.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.R
import com.android.contacts.ui.core.CollectEvents
import com.android.contacts.ui.core.ContactsPreviewTheme
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorAction as Action
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorUiState as State

@Composable
internal fun ContactEditorScreen(
    effectHandler: ContactEditorEffectHandler,
    modifier: Modifier = Modifier,
    screenModel: ContactEditorScreenModel = viewModel<ContactEditorViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    CollectEvents(screenModel.effects, effectHandler::handle)

    ContactEditorContent(
        uiState = uiState,
        onAction = screenModel::onAction,
        modifier = modifier,
    )
}

@Composable
internal fun ContactEditorContent(
    uiState: State,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = { ContactEditorTopAppBar(uiState, onAction) },
        modifier = modifier,
    ) { contentPadding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun ContactEditorTopAppBar(
    uiState: State,
    onAction: (Action) -> Unit,
) {
    @OptIn(ExperimentalMaterial3Api::class)
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = { onAction(Action.CloseClicked) }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cancel_button_content_description),
                )
            }
        },
        title = {
            Text(
                text = stringResource(
                    when {
                        uiState.isEdit -> R.string.contact_editor_title_existing_contact
                        else -> R.string.contact_editor_title_new_contact
                    },
                ),
            )
        },
    )
}

@PreviewLightDark
@Composable
private fun ContactEditorInsertPreview() {
    ContactsPreviewTheme {
        ContactEditorContent(
            uiState = State(isLoading = false, isEdit = false),
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ContactEditorEditPreview() {
    ContactsPreviewTheme {
        ContactEditorContent(
            uiState = State(isLoading = false, isEdit = true),
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ContactEditorLoadingPreview() {
    ContactsPreviewTheme {
        ContactEditorContent(
            uiState = State(isLoading = true, isEdit = true),
            onAction = {},
        )
    }
}
