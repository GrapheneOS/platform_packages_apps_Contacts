package com.android.contacts.ui.vcard.nfc.screen

import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import com.android.contacts.R
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportVCardError
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardEffect as Effect
import com.android.contacts.vcard.NotificationImportExportListener
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
internal class NfcImportVCardEffectHandlerImplTest {

    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val selectAccountLauncher =
        mockk<ActivityResultLauncher<SelectAccountActivity.Contract.Request>>(relaxed = true)

    private val effectHandler = NfcImportVCardEffectHandlerImpl(
        activity = activity,
        selectAccountLauncher = selectAccountLauncher,
    )

    @Test
    fun selectAccount_launchesTheAccountPickerForInsertableAccounts() {
        effectHandler.handle(Effect.SelectAccount)

        verify {
            selectAccountLauncher.launch(
                SelectAccountActivity.Contract.Request(
                    titleResId = R.string.dialog_new_contact_account,
                    accountFilter = AccountFilter.CONTACTS_INSERTABLE,
                ),
            )
        }
    }

    @Test
    fun openContact_viewsTheContact() {
        val contactLookupUri = Uri.parse("content://com.android.contacts/contacts/lookup/k/1")

        effectHandler.handle(Effect.OpenContact(contactLookupUri))

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(contactLookupUri, intent.data)
    }

    @Test
    fun showImportError_showsTheImportFailedToast() {
        effectHandler.handle(Effect.ShowImportError(ImportVCardError.Unknown))

        assertEquals(
            activity.getString(R.string.vcard_import_failed),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    @Test
    fun showImportError_whenOutOfMemory_notifiesTheLowMemoryReason() {
        assertFailureNotification(
            ImportVCardError.OutOfMemory,
            R.string.fail_reason_low_memory_during_import,
        )
    }

    @Test
    fun showImportError_whenIo_notifiesTheIoErrorReason() {
        assertFailureNotification(ImportVCardError.Io, R.string.fail_reason_io_error)
    }

    @Test
    fun showImportError_whenNotSupported_notifiesTheNotSupportedReason() {
        assertFailureNotification(
            ImportVCardError.NotSupported,
            R.string.fail_reason_not_supported,
        )
    }

    @Test
    fun showImportError_whenRejected_notifiesTheRejectedReason() {
        assertFailureNotification(
            ImportVCardError.Rejected,
            R.string.vcard_import_request_rejected_message,
        )
    }

    @Test
    fun showImportError_whenUnknown_notifiesTheUnknownReason() {
        assertFailureNotification(ImportVCardError.Unknown, R.string.fail_reason_unknown)
    }

    @Test
    fun close_finishesTheActivity() {
        effectHandler.handle(Effect.Close)

        assertTrue(activity.isFinishing)
    }

    private fun assertFailureNotification(
        error: ImportVCardError,
        reasonResId: Int,
    ) {
        effectHandler.handle(Effect.ShowImportError(error))

        val notification = shadowOf(activity.getSystemService(NotificationManager::class.java))
            .getNotification(NotificationImportExportListener.FAILURE_NOTIFICATION_TAG, 1)
        assertNotNull(notification)
        assertEquals(
            activity.getString(R.string.vcard_import_failed),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        )
        assertEquals(
            activity.getString(reasonResId),
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),
        )
    }
}
