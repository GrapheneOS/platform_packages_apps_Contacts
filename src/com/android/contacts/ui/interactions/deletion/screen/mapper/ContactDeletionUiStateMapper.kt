package com.android.contacts.ui.interactions.deletion.screen.mapper

import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State
import javax.inject.Inject

internal fun interface ContactDeletionUiStateMapper {
    fun map(info: ContactDeletionInfo): State.Confirming
}

internal class ContactDeletionUiStateMapperImpl @Inject constructor() :
    ContactDeletionUiStateMapper {

    override fun map(info: ContactDeletionInfo): State.Confirming {
        return when (info.contactUris.size) {
            1 -> mapSingle(info)
            else -> mapMultiple(info)
        }
    }

    private fun mapSingle(info: ContactDeletionInfo): State.Confirming {
        val hasReadOnly = info.readOnlyCount > 0
        val hasWritable = info.writableCount > 0
        return when {
            hasReadOnly && hasWritable -> State.Confirming(
                messageRes = R.string.readOnlyContactDeleteConfirmation,
                positiveButtonRes = android.R.string.ok,
            )
            hasReadOnly -> State.Confirming(
                messageRes = R.string.readOnlyContactWarning,
                positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
            )
            info.writableCount > 1 -> State.Confirming(
                messageRes = R.string.multipleContactDeleteConfirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            )
            else -> State.Confirming(
                messageRes = R.string.deleteConfirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            )
        }
    }

    private fun mapMultiple(info: ContactDeletionInfo): State.Confirming {
        val hasReadOnly = info.readOnlyCount > 0
        val hasWritable = info.writableCount > 0
        return when {
            hasReadOnly && hasWritable -> State.Confirming(
                messageRes = R.string.batch_delete_multiple_accounts_confirmation,
                positiveButtonRes = android.R.string.ok,
            )
            hasReadOnly -> State.Confirming(
                messageRes = R.string.batch_delete_read_only_contact_confirmation,
                positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
            )
            else -> State.Confirming(
                messageRes = R.string.batch_delete_confirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            )
        }
    }
}
