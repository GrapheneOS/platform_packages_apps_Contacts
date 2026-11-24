package com.android.contacts.ui.settings.screen.mapper

import android.content.Context
import android.text.BidiFormatter
import android.text.TextDirectionHeuristics
import androidx.annotation.StringRes
import com.android.contacts.R
import com.android.contacts.data.profile.model.ProfileData
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.DisplaySettings
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SettingsAvailability
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.domain.settings.model.SettingsData
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.model.SettingsGroupId
import com.android.contacts.ui.settings.screen.model.SettingsGroupUiModel
import com.android.contacts.ui.settings.screen.model.SettingsItemId
import com.android.contacts.ui.settings.screen.model.SettingsItemUiModel
import com.android.contacts.ui.settings.screen.model.SettingsUiState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal interface SettingsUiStateMapper {
    fun map(settingsData: SettingsData, profile: ProfileData?): SettingsUiState
}

internal class SettingsUiStateMapperImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SettingsUiStateMapper {

    override fun map(
        settingsData: SettingsData,
        profile: ProfileData?,
    ): SettingsUiState {
        return SettingsUiState(
            groups = buildGroups(settingsData, profile),
            sortOrder = settingsData.displaySettings.sortOrder,
            displayOrder = settingsData.displaySettings.displayOrder,
            phoneticNameDisplay = settingsData.displaySettings.phoneticNameDisplay,
            buildVersion = settingsData.buildVersion,
            debugOptions = debugOptions(settingsData),
        )
    }

    private fun buildGroups(
        settingsData: SettingsData,
        profile: ProfileData?,
    ): ImmutableList<SettingsGroupUiModel> {
        return listOfNotNull(
            buildGroup(
                id = SettingsGroupId.PROFILE,
                items = profileItems(profile),
            ),
            buildGroup(
                id = SettingsGroupId.ACCOUNTS,
                items = accountItems(settingsData),
            ),
            buildGroup(
                id = SettingsGroupId.DISPLAY,
                items = displayItems(settingsData.displaySettings),
                titleResId = R.string.settings_section_display_options,
            ),
            buildGroup(
                id = SettingsGroupId.DATA,
                items = dataItems(settingsData.availability),
                titleResId = R.string.settings_section_manage_contacts,
            ),
            buildGroup(
                id = SettingsGroupId.PERMISSIONS,
                items = permissionItems(settingsData),
                titleResId = R.string.settings_section_permissions,
            ),
            buildGroup(
                id = SettingsGroupId.ABOUT,
                items = aboutItems(settingsData),
            ),
        ).toImmutableList()
    }

    private fun buildGroup(
        id: SettingsGroupId,
        items: List<SettingsItemUiModel>,
        @StringRes titleResId: Int? = null,
    ): SettingsGroupUiModel? {
        return when {
            items.isEmpty() -> null
            else -> SettingsGroupUiModel(
                id = id,
                items = items.toImmutableList(),
                title = titleResId?.let(context::getString),
            )
        }
    }

    private fun profileItems(profile: ProfileData?): List<SettingsItemUiModel> {
        return listOf(
            buildItem(
                id = SettingsItemId.MY_INFO,
                titleResId = R.string.settings_my_info_title,
                summary = profileSummary(profile),
            ),
        )
    }

    private fun accountItems(settingsData: SettingsData): List<SettingsItemUiModel> {
        return listOf(
            buildItem(
                id = SettingsItemId.ACCOUNTS,
                titleResId = R.string.settings_accounts,
            ),
            buildItem(
                id = SettingsItemId.DEFAULT_ACCOUNT,
                titleResId = R.string.default_editor_account,
                summary = settingsData.defaultAccountLabel,
            ),
        )
    }

    private fun displayItems(displaySettings: DisplaySettings): List<SettingsItemUiModel> {
        return buildList {
            if (displaySettings.isSortOrderChangeable) {
                add(
                    buildItem(
                        id = SettingsItemId.SORT_ORDER,
                        titleResId = R.string.display_options_sort_list_by,
                        summary = sortOrderSummary(displaySettings.sortOrder),
                    ),
                )
            }
            if (displaySettings.isDisplayOrderChangeable) {
                add(
                    buildItem(
                        id = SettingsItemId.DISPLAY_ORDER,
                        titleResId = R.string.display_options_view_names_as,
                        summary = displayOrderSummary(displaySettings.displayOrder),
                    ),
                )
            }
            if (displaySettings.isPhoneticNameDisplayChangeable) {
                add(
                    buildItem(
                        id = SettingsItemId.PHONETIC_NAME_DISPLAY,
                        titleResId = R.string.display_options_phonetic_name_fields,
                        summary = phoneticNameDisplaySummary(displaySettings.phoneticNameDisplay),
                    ),
                )
            }
        }
    }

    private fun dataItems(availability: SettingsAvailability): List<SettingsItemUiModel> {
        return buildList {
            add(
                buildItem(
                    id = SettingsItemId.IMPORT,
                    titleResId = R.string.menu_import,
                ),
            )
            if (availability.areContactsAvailable) {
                add(
                    buildItem(
                        id = SettingsItemId.EXPORT,
                        titleResId = R.string.menu_export,
                    ),
                )
            }
            if (availability.areBlockedNumbersAvailable) {
                add(
                    buildItem(
                        id = SettingsItemId.BLOCKED_NUMBERS,
                        titleResId = R.string.menu_blocked_numbers,
                    ),
                )
            }
        }
    }

    private fun permissionItems(settingsData: SettingsData): List<SettingsItemUiModel> {
        val summaryResId = when {
            settingsData.isCallLogPermissionGranted -> R.string.settings_permission_allowed
            else -> R.string.settings_permission_not_allowed
        }

        return listOf(
            buildItem(
                id = SettingsItemId.CALL_LOG_PERMISSION,
                titleResId = R.string.settings_call_log_permission,
                summary = context.getString(summaryResId),
            ),
        )
    }

    private fun aboutItems(settingsData: SettingsData): List<SettingsItemUiModel> {
        return buildList {
            if (settingsData.availability.isAboutAvailable) {
                add(
                    buildItem(
                        id = SettingsItemId.ABOUT,
                        titleResId = R.string.setting_about,
                    ),
                )
            }
            if (settingsData.isDebugEnabled) {
                add(
                    buildItem(
                        id = SettingsItemId.DEBUG,
                        titleResId = R.string.menu_debug,
                    ),
                )
            }
        }
    }

    private fun debugOptions(settingsData: SettingsData): ImmutableList<DebugOption> {
        return when {
            settingsData.isDebugEnabled -> DebugOption.entries.filter { option ->
                option != DebugOption.ExportDatabase || settingsData.isExportDatabaseAvailable
            }

            else -> emptyList()
        }.toImmutableList()
    }

    private fun buildItem(
        id: SettingsItemId,
        @StringRes titleResId: Int,
        summary: String? = null,
    ): SettingsItemUiModel {
        return SettingsItemUiModel(
            id = id,
            title = context.getString(titleResId),
            summary = summary,
        )
    }

    private fun profileSummary(profile: ProfileData?): String? {
        return when {
            profile == null -> null
            !profile.hasProfile -> context.getString(R.string.set_up_profile)
            else -> profileDisplayName(profile)
        }
    }

    private fun profileDisplayName(profile: ProfileData): String {
        val displayName = profile.displayName
            ?.takeIf { it.isNotEmpty() }
            ?: context.getString(R.string.missing_name)

        return when {
            profile.isDisplayNameFromPhoneNumber -> {
                BidiFormatter.getInstance().unicodeWrap(displayName, TextDirectionHeuristics.LTR)
            }

            else -> displayName
        }
    }

    private fun sortOrderSummary(sortOrder: SortOrder): String {
        return when (sortOrder) {
            SortOrder.GIVEN_NAME_FIRST ->
                context.getString(R.string.display_options_sort_by_given_name)

            SortOrder.FAMILY_NAME_FIRST ->
                context.getString(R.string.display_options_sort_by_family_name)
        }
    }

    private fun displayOrderSummary(displayOrder: DisplayOrder): String {
        return when (displayOrder) {
            DisplayOrder.GIVEN_NAME_FIRST ->
                context.getString(R.string.display_options_view_given_name_first)

            DisplayOrder.FAMILY_NAME_FIRST ->
                context.getString(R.string.display_options_view_family_name_first)
        }
    }

    private fun phoneticNameDisplaySummary(phoneticNameDisplay: PhoneticNameDisplay): String {
        return when (phoneticNameDisplay) {
            PhoneticNameDisplay.SHOW_ALWAYS ->
                context.getString(R.string.editor_options_always_show_phonetic_names)

            PhoneticNameDisplay.HIDE_IF_EMPTY ->
                context.getString(R.string.editor_options_hide_phonetic_names_if_empty)
        }
    }
}
