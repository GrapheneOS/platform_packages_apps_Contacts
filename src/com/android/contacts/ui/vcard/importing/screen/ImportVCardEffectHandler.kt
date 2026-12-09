package com.android.contacts.ui.vcard.importing.screen

import android.app.Activity
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import com.android.contacts.R
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportVCardError as Error
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.importing.screen.model.ImportVCardEffect as Effect
import com.android.contacts.vcard.VCardService

internal interface ImportVCardEffectHandler {
    fun handle(effect: Effect)
}

internal class ImportVCardEffectHandlerImpl(
    private val activity: Activity,
    private val permissionsLauncher: ActivityResultLauncher<Array<String>>,
    private val selectAccountLauncher:
    ActivityResultLauncher<SelectAccountActivity.Contract.Request>,
    private val selectFilesLauncher: ActivityResultLauncher<Array<String>>,
) : ImportVCardEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            is Effect.RequestPermissions -> {
                permissionsLauncher.launch(effect.permissions.toTypedArray())
            }

            Effect.SelectAccount -> {
                selectAccountLauncher.launch(
                    SelectAccountActivity.Contract.Request(
                        titleResId = R.string.dialog_new_contact_account,
                        accountFilter = AccountFilter.CONTACTS_INSERTABLE,
                    ),
                )
            }

            Effect.SelectFiles -> {
                selectFilesLauncher.launch(arrayOf(VCardService.X_VCARD_MIME_TYPE))
            }

            is Effect.ShowImportError -> {
                Toast.makeText(
                    activity,
                    activity.getString(
                        when (effect.error) {
                            Error.OutOfMemory -> R.string.fail_reason_low_memory_during_import
                            Error.Io -> R.string.fail_reason_io_error
                            Error.NotSupported -> R.string.fail_reason_not_supported
                            Error.Rejected -> R.string.vcard_import_request_rejected_message
                            Error.Unknown -> R.string.fail_reason_unknown
                        },
                    ),
                    Toast.LENGTH_LONG,
                ).show()
            }

            Effect.Close -> {
                activity.finish()
            }
        }
    }
}
