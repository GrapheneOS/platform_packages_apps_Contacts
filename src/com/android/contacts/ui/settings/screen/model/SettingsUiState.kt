package com.android.contacts.ui.settings.screen.model

import androidx.compose.runtime.Immutable
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.ui.settings.debug.model.DebugOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class SettingsUiState(
    val groups: ImmutableList<SettingsGroupUiModel> = persistentListOf(),
    val sortOrder: SortOrder? = null,
    val displayOrder: DisplayOrder? = null,
    val phoneticNameDisplay: PhoneticNameDisplay? = null,
    val buildVersion: String? = null,
    val debugOptions: ImmutableList<DebugOption> = persistentListOf(),
)
