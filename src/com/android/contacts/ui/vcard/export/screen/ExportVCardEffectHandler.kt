package com.android.contacts.ui.vcard.export.screen

import android.app.Activity
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import com.android.contacts.R
import com.android.contacts.ui.vcard.export.screen.model.ExportVCardEffect as Effect

internal interface ExportVCardEffectHandler {
    fun handle(effect: Effect)
}

internal class ExportVCardEffectHandlerImpl(
    private val activity: Activity,
    private val permissionsLauncher: ActivityResultLauncher<Array<String>>,
    private val selectFileLauncher: ActivityResultLauncher<String>,
) : ExportVCardEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            is Effect.RequestPermissions -> {
                permissionsLauncher.launch(effect.permissions.toTypedArray())
            }

            Effect.SelectFile -> {
                selectFileLauncher.launch(
                    BidiFormatter.getInstance().unicodeWrap(
                        activity.getString(R.string.exporting_vcard_filename),
                        TextDirectionHeuristicsCompat.LTR,
                    ),
                )
            }

            Effect.ShowError -> {
                Toast.makeText(
                    activity,
                    activity.getString(R.string.exporting_contact_failed_title),
                    Toast.LENGTH_LONG,
                ).show()
            }

            Effect.Close -> {
                activity.finish()
            }
        }
    }
}
