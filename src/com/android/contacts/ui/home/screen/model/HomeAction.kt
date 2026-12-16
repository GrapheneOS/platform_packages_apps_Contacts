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

    data class ContactClicked(
        val key: ContactItemKey,
    ) : HomeAction

    data object ScreenStarted : HomeAction

    data object ScreenStopped : HomeAction

    sealed interface Selection : HomeAction {

        data class ContactLongClicked(
            val key: ContactItemKey,
        ) : Selection

        data object CancelClicked : Selection

        data object SelectAllClicked : Selection

        data object ShareClicked : Selection

        data object DeleteClicked : Selection

        data object DeleteConfirmed : Selection

        data object DeleteDismissed : Selection

        data object LinkClicked : Selection
    }

    sealed interface Navigation : HomeAction {

        data object SearchClicked : Navigation

        data object SettingsClicked : Navigation

        data object AccountsClicked : Navigation

        data object GroupsClicked : Navigation

        data object CreateClicked : Navigation

        data object ImportClicked : Navigation
    }

    sealed interface GroupEvents : HomeAction {

        data class UndoGroupDeletionClicked(
            val deletion: GroupDeletion,
        ) : GroupEvents
    }

    sealed interface Sync : HomeAction {

        data object Refreshed : Sync

        data object EnableSyncClicked : Sync

        data object SyncOffDismissClicked : Sync

        data object EnableSyncConfirmed : Sync

        data object EnableSyncDismissed : Sync
    }
}
