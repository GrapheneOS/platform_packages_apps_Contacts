package com.android.contacts.ui.interactions.deletion.screen.model

import android.net.Uri

internal sealed interface ContactDeletionEffect {
    data object Close : ContactDeletionEffect

    data class Delete(
        val contactUris: List<Uri>,
        val names: List<String>,
    ) : ContactDeletionEffect
}
