package com.android.contacts.ui.settings.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.android.contacts.R
import com.android.contacts.ui.core.ContactsPreviewTheme
import com.android.contacts.ui.settings.common.SETTINGS_CELL_SPACING
import com.android.contacts.ui.settings.common.SETTINGS_HORIZONTAL_PADDING
import com.android.contacts.ui.settings.common.SETTINGS_TOP_PADDING
import com.android.contacts.ui.settings.common.SettingsCell
import com.android.contacts.ui.settings.common.SettingsTopAppBar
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.model.SETTINGS_SNACKBAR_TEST_TAG
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebugScreen(
    options: ImmutableList<DebugOption>,
    onOptionClick: (DebugOption) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            SettingsTopAppBar(
                title = stringResource(R.string.menu_debug),
                onNavigateBack = onNavigateBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.testTag(SETTINGS_SNACKBAR_TEST_TAG),
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(SETTINGS_CELL_SPACING),
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = SETTINGS_HORIZONTAL_PADDING +
                        contentPadding.calculateStartPadding(layoutDirection),
                    end = SETTINGS_HORIZONTAL_PADDING +
                        contentPadding.calculateEndPadding(layoutDirection),
                    top = SETTINGS_TOP_PADDING + contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            options.forEachIndexed { index, option ->
                SettingsCell(
                    title = stringResource(option.titleId),
                    isFirst = index == 0,
                    isLast = index == options.lastIndex,
                    onClick = { onOptionClick(option) },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DebugScreenPreview() {
    ContactsPreviewTheme {
        DebugScreen(
            options = DebugOption.entries.toImmutableList(),
            onOptionClick = {},
            onNavigateBack = {},
        )
    }
}
