package com.android.contacts.ui.interactions.deletion.screen.mapper

import android.net.Uri
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionUiState as State
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ContactDeletionUiStateMapperTest {

    private val subject: ContactDeletionUiStateMapper = ContactDeletionUiStateMapperImpl()

    @Test
    fun singleContact_withWritableAndReadOnly() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.readOnlyContactDeleteConfirmation,
                positiveButtonRes = android.R.string.ok,
            ),
            subject.map(info(contacts = 1, writable = 1, readOnly = 1)),
        )
    }

    @Test
    fun singleContact_withOnlyReadOnly() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.readOnlyContactWarning,
                positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
            ),
            subject.map(info(contacts = 1, writable = 0, readOnly = 2)),
        )
    }

    @Test
    fun singleContact_withMultipleWritable() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.multipleContactDeleteConfirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            ),
            subject.map(info(contacts = 1, writable = 2, readOnly = 0)),
        )
    }

    @Test
    fun singleContact_withOneWritable() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.deleteConfirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            ),
            subject.map(info(contacts = 1, writable = 1, readOnly = 0)),
        )
    }

    @Test
    fun multipleContacts_withWritableAndReadOnly() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.batch_delete_multiple_accounts_confirmation,
                positiveButtonRes = android.R.string.ok,
            ),
            subject.map(info(contacts = 2, writable = 1, readOnly = 1)),
        )
    }

    @Test
    fun multipleContacts_withOnlyReadOnly() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.batch_delete_read_only_contact_confirmation,
                positiveButtonRes = R.string.readOnlyContactWarning_positive_button,
            ),
            subject.map(info(contacts = 2, writable = 0, readOnly = 2)),
        )
    }

    @Test
    fun multipleContacts_withOnlyWritable() {
        assertEquals(
            State.Confirming(
                messageRes = R.string.batch_delete_confirmation,
                positiveButtonRes = R.string.deleteConfirmation_positive_button,
            ),
            subject.map(info(contacts = 3, writable = 3, readOnly = 0)),
        )
    }

    private fun info(contacts: Int, writable: Int, readOnly: Int) = ContactDeletionInfo(
        contactUris = List(contacts) { mockk<Uri>() },
        names = emptyList(),
        writableCount = writable,
        readOnlyCount = readOnly,
    )
}
