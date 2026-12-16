@file:OptIn(ExperimentalMaterial3Api::class)

package com.android.contacts.ui.home.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.contacts.R
import com.android.contacts.ui.common.components.ContactSectionedListColumn
import com.android.contacts.ui.common.components.delayedIndicator
import com.android.contacts.ui.core.CollectEvents
import com.android.contacts.ui.core.scrollingScreenPadding
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeUiState as State

private val FAB_CLEARANCE = 56.dp + 16.dp
private val EMPTY_IMAGE_MIN_HEIGHT = 400.dp

@Composable
internal fun HomeScreen(
    effectHandler: HomeEffectHandler,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    screenModel: HomeScreenModel = viewModel<HomeViewModel>(),
) {
    val uiState by screenModel.uiState.collectAsStateWithLifecycle()

    CollectEvents(screenModel.effects, effectHandler::handle)

    LifecycleStartEffect(screenModel) {
        screenModel.onAction(Action.ScreenStarted)
        onStopOrDispose { screenModel.onAction(Action.ScreenStopped) }
    }

    HomeContent(
        uiState = uiState,
        onAction = screenModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    )

    BackHandler(enabled = (uiState as? State.Content)?.isSelecting == true) {
        screenModel.onAction(Action.Selection.CancelClicked)
    }
}

@Composable
internal fun HomeContent(
    uiState: State,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val content = uiState as? State.Content

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = { HomeTopBar(content, onAction) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            CreateContactButton(
                isVisible = content?.isCreateVisible == true,
                onClick = { onAction(Action.Navigation.CreateClicked) },
            )
        },
        modifier = modifier,
    ) { contentPadding ->
        Box(
            Modifier
                .padding(scrollingScreenPadding(contentPadding))
                .consumeWindowInsets(contentPadding)
                .fillMaxSize(),
        ) {
            HomeContentInner(content, onAction, contentPadding)
        }
    }

    content?.deleteConfirmationMessage?.let { message ->
        DeleteConfirmationDialog(
            message = message,
            onConfirm = { onAction(Action.Selection.DeleteConfirmed) },
            onDismiss = { onAction(Action.Selection.DeleteDismissed) },
        )
    }

    if (content?.isEnableSyncConfirmationVisible == true) {
        EnableSyncDialog(
            onConfirm = { onAction(Action.Sync.EnableSyncConfirmed) },
            onDismiss = { onAction(Action.Sync.EnableSyncDismissed) },
        )
    }
}

@Composable
private fun HomeContentInner(
    content: State.Content?,
    onAction: (Action) -> Unit,
    contentPadding: PaddingValues,
) {
    when {
        content == null -> {
            HomeLoading()
        }
        else -> {
            val headerState = remember { CollapsingHeaderState() }
            var isFiltersExpanded by rememberSaveable { mutableStateOf(false) }
            val isEmpty = content.contacts.isEmpty()
            LaunchedEffect(content.isSelecting, isEmpty) {
                if (!content.isSelecting) {
                    headerState.show()
                }
            }
            HomePullToRefreshBox(
                isRefreshing = content.isRefreshing,
                isEnabled = content.isRefreshEnabled,
                onRefresh = { onAction(Action.Sync.Refreshed) },
            ) {
                CollapsingHeaderColumn(
                    state = headerState,
                    header = {
                        HomeHeader(
                            content = content,
                            isFiltersExpanded = isFiltersExpanded,
                            onFiltersClick = { isFiltersExpanded = !isFiltersExpanded },
                            onAction = onAction,
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        content.isContactsLoading -> {
                            HomeLoading()
                        }
                        isEmpty -> {
                            HomeEmpty(
                                isCreateVisible = content.isCreateVisible,
                                isImportVisible = content.isImportVisible,
                                onCreateClick = { onAction(Action.Navigation.CreateClicked) },
                                onImportClick = { onAction(Action.Navigation.ImportClicked) },
                            )
                        }
                        else -> {
                            HomeContactList(content, onAction, contentPadding)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    content: State.Content,
    isFiltersExpanded: Boolean,
    onFiltersClick: () -> Unit,
    onAction: (Action) -> Unit,
) {
    Column {
        AnimatedVisibility(visible = !content.isSelecting) {
            HomeFilterRow(
                accountState = content.accountState,
                activeFilters = content.activeFilters,
                isFiltersExpanded = isFiltersExpanded,
                onFiltersClick = onFiltersClick,
                onAction = onAction,
            )
        }
        // Keep showing the last message while animating out
        val syncOffMessage = content.syncOffMessage
        val lastSyncOffMessage = remember { mutableStateOf(syncOffMessage) }
        if (syncOffMessage != null) lastSyncOffMessage.value = syncOffMessage
        AnimatedVisibility(visible = syncOffMessage != null) {
            SyncOffBanner(
                message = lastSyncOffMessage.value.orEmpty(),
                onClick = { onAction(Action.Sync.EnableSyncClicked) },
                onDismissClick = { onAction(Action.Sync.SyncOffDismissClicked) },
            )
        }
    }
}

@Composable
private fun HomeContactList(
    content: State.Content,
    onAction: (Action) -> Unit,
    contentPadding: PaddingValues,
) {
    val bottomClearance = when {
        content.isCreateVisible -> FAB_CLEARANCE
        else -> 0.dp
    }
    val bottomPadding = contentPadding.calculateBottomPadding() + bottomClearance
    ContactSectionedListColumn(
        contactSections = content.contacts,
        isSelectable = content.isSelecting,
        showAvatars = true,
        onContactClick = { onAction(Action.ContactClicked(it)) },
        onContactLongClick = { onAction(Action.Selection.ContactLongClicked(it)) },
        contentPadding = PaddingValues(bottom = bottomPadding),
    )
}

@Composable
private fun HomePullToRefreshBox(
    isRefreshing: Boolean,
    isEnabled: Boolean,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    Box(
        Modifier
            .fillMaxSize()
            .pullToRefresh(
                isRefreshing = isRefreshing,
                state = state,
                enabled = isEnabled,
                onRefresh = onRefresh,
            ),
    ) {
        content()
        PullToRefreshDefaults.Indicator(
            state = state,
            isRefreshing = isRefreshing,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun CreateContactButton(
    isVisible: Boolean,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = scaleIn(),
        exit = scaleOut(),
    ) {
        FloatingActionButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.action_menu_add_new_contact_button),
            )
        }
    }
}

@Composable
private fun HomeLoading() {
    LinearProgressIndicator(
        modifier = Modifier
            .height(2.dp)
            .fillMaxWidth()
            .delayedIndicator(),
    )
}

@Composable
private fun HomeEmpty(
    isCreateVisible: Boolean,
    isImportVisible: Boolean,
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isImageVisible = maxHeight >= EMPTY_IMAGE_MIN_HEIGHT

        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                // Scrollable so pull to refresh also works with no contacts
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(32.dp),
        ) {
            if (isImageVisible) {
                Image(
                    painter = painterResource(R.drawable.home_empty),
                    contentDescription = null,
                )

                Spacer(Modifier.size(32.dp))
            }

            Text(
                text = stringResource(R.string.noContacts),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )

            if (isCreateVisible || isImportVisible) {
                Spacer(Modifier.size(8.dp))
            }

            if (isCreateVisible) {
                TextButton(onClick = onCreateClick) {
                    Text(
                        text = stringResource(R.string.action_menu_add_new_contact_button),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            if (isImportVisible) {
                TextButton(onClick = onImportClick) {
                    Text(
                        text = stringResource(R.string.contacts_unavailable_import_contacts),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.deleteConfirmation_positive_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
