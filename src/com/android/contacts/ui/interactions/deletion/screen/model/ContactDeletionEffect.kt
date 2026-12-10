package com.android.contacts.ui.interactions.deletion.screen.model

internal sealed interface ContactDeletionEffect {
    data object Close : ContactDeletionEffect

    data class Delete(
        val contactIds: List<Long>,
        val names: List<String>,
    ) : ContactDeletionEffect
}
