package com.android.contacts.ui.vcard.nfc.screen

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import com.android.contacts.R
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportVCardError as Error
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.nfc.screen.model.NfcImportVCardEffect as Effect
import com.android.contacts.util.ImplicitIntentsUtil
import com.android.contacts.vcard.NotificationImportExportListener

internal interface NfcImportVCardEffectHandler {
    fun handle(effect: Effect)
}

internal class NfcImportVCardEffectHandlerImpl(
    private val activity: Activity,
    private val selectAccountLauncher:
    ActivityResultLauncher<SelectAccountActivity.Contract.Request>,
) : NfcImportVCardEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            Effect.SelectAccount -> selectAccount()
            is Effect.OpenContact -> openContact(effect.contactLookupUri)
            is Effect.ShowImportError -> showImportError(effect.error)
            Effect.Close -> close()
        }
    }

    private fun selectAccount() {
        selectAccountLauncher.launch(
            SelectAccountActivity.Contract.Request(
                titleResId = R.string.dialog_new_contact_account,
                accountFilter = AccountFilter.CONTACTS_INSERTABLE,
            ),
        )
    }

    private fun openContact(contactLookupUri: Uri) {
        ImplicitIntentsUtil.startActivityInAppIfPossible(
            activity,
            Intent(Intent.ACTION_VIEW, contactLookupUri),
        )
    }

    private fun showImportError(error: Error) {
        showFailureNotification(error)
        Toast.makeText(activity, R.string.vcard_import_failed, Toast.LENGTH_LONG).show()
    }

    private fun close() {
        activity.finish()
    }

    private fun showFailureNotification(error: Error) {
        val reason = activity.getString(
            when (error) {
                Error.OutOfMemory -> R.string.fail_reason_low_memory_during_import
                Error.Io -> R.string.fail_reason_io_error
                Error.NotSupported -> R.string.fail_reason_not_supported
                Error.Rejected -> R.string.vcard_import_request_rejected_message
                Error.Unknown -> R.string.fail_reason_unknown
            },
        )
        val notification =
            NotificationImportExportListener.constructImportFailureNotification(activity, reason)
        activity.getSystemService(NotificationManager::class.java).notify(
            NotificationImportExportListener.FAILURE_NOTIFICATION_TAG,
            FAILURE_NOTIFICATION_ID,
            notification,
        )
    }

    private companion object {
        const val FAILURE_NOTIFICATION_ID = 1
    }
}
