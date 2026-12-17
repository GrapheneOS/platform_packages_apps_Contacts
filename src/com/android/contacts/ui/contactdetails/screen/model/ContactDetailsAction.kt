package com.android.contacts.ui.contactdetails.screen.model

import com.android.contacts.domain.contactdetails.model.ContactEntryAction
import com.android.contacts.domain.groups.model.GroupDeletion

internal sealed interface ContactDetailsAction {

    sealed interface Menu : ContactDetailsAction
    sealed interface Entry : ContactDetailsAction
    sealed interface PickerResult : ContactDetailsAction

    data object BackClicked : Menu
    data object StarClicked : Menu
    data object EditClicked : Menu
    data object DeleteClicked : Menu
    data object ShareClicked : Menu
    data object ShortcutClicked : Menu
    data object RecentCallClicked : Menu
    data object CallingSimClicked : Menu
    data object RingtoneClicked : Menu
    data object SendToVoicemailClicked : Menu
    data object JoinClicked : Menu
    data object LinkedContactsClicked : Menu
    data object AddDetailsClicked : Menu

    data class GroupClicked(
        val groupId: Long,
    ) : Menu

    data class EntryClicked(
        val action: ContactEntryAction,
    ) : Entry

    data class CopyClicked(
        val label: String?,
        val text: String,
    ) : Entry

    data class SetDefaultClicked(
        val dataId: Long,
    ) : Entry

    data class ClearDefaultClicked(
        val dataId: Long,
    ) : Entry

    data object CallingSimDismissed : PickerResult

    data class CallingSimPicked(
        val selections: List<CallingSimSelection>,
    ) : PickerResult

    data class RingtonePicked(
        val ringtone: String?,
    ) : PickerResult

    data class JoinTargetPicked(
        val contactId: Long,
    ) : PickerResult

    data class UndoGroupDeletionClicked(
        val deletion: GroupDeletion,
    ) : ContactDetailsAction

    data object ScreenStarted : ContactDetailsAction

    data object ScreenStopped : ContactDetailsAction
}
