package com.android.contacts.ui.home.screen.model

import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.ui.home.model.HomeRequest

internal sealed interface HomeAction {

    data class RequestReceived(
        val request: HomeRequest.Internal,
    ) : HomeAction

    data class AccountFilterPicked(
        val filter: ContactsAccountFilter,
    ) : HomeAction

    data class FilterToggled(
        val filter: HomeContactsFilter,
    ) : HomeAction

    data class ContactClick(
        val key: ContactItemKey,
    ) : HomeAction

    data object ScreenStarted : HomeAction

    data object ScreenStopped : HomeAction

    sealed interface Selection : HomeAction {

        data class ContactLongClick(
            val key: ContactItemKey,
        ) : Selection

        data object CancelClick : Selection

        data object SelectAllClick : Selection

        data object ShareClick : Selection

        data object DeleteClick : Selection

        data object DeleteConfirmed : Selection

        data object DeleteDismissed : Selection

        data object LinkClick : Selection
    }

    sealed interface Navigation : HomeAction {

        data object SearchClick : Navigation

        data object SettingsClick : Navigation

        data object AccountsClick : Navigation

        data object GroupsClick : Navigation

        data object CreateClick : Navigation

        data object ImportClick : Navigation
    }

    sealed interface GroupEvents : HomeAction {

        data class UndoGroupDeletionClick(
            val deletion: GroupDeletion,
        ) : GroupEvents
    }

    sealed interface Sync : HomeAction {

        data object Refresh : Sync

        data object SyncOffClick : Sync

        data object SyncOffDismissClick : Sync

        data object EnableSyncConfirmed : Sync

        data object EnableSyncDismissed : Sync
    }
}
