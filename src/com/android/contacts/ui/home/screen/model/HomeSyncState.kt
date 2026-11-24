package com.android.contacts.ui.home.screen.model

import com.android.contacts.data.accounts.model.SyncOff

internal data class HomeSyncState(
    val isRefreshing: Boolean = false,
    val canRefresh: Boolean = false,
    val syncOff: SyncOff? = null,
    val isEnableSyncConfirmationVisible: Boolean = false,
)
