package com.android.contacts.ui.settings.screen.model

import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.ui.settings.debug.model.DebugOption

internal sealed interface SettingsAction {

    data object BuildVersionLongClicked : SettingsAction

    data class ItemClicked(
        val id: SettingsItemId,
    ) : SettingsAction

    data class SortOrderSelected(
        val sortOrder: SortOrder,
    ) : SettingsAction

    data class DisplayOrderSelected(
        val displayOrder: DisplayOrder,
    ) : SettingsAction

    data class PhoneticNameDisplaySelected(
        val phoneticNameDisplay: PhoneticNameDisplay,
    ) : SettingsAction

    data class DebugOptionClicked(
        val option: DebugOption,
    ) : SettingsAction
}
