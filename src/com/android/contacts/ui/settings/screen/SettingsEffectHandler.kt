package com.android.contacts.ui.settings.screen

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Intent
import android.icu.text.MessageFormat
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Settings as ContactsContractSettings
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import com.android.contacts.R
import com.android.contacts.ui.UIIntents
import com.android.contacts.ui.settings.debug.model.NfcVCardSample
import com.android.contacts.ui.settings.screen.model.SettingsEffect as Effect
import com.android.contacts.ui.vcard.nfc.NfcImportVCardActivity
import com.android.contacts.util.ImplicitIntentsUtil
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal interface SettingsEffectHandler {
    fun handle(effect: Effect)
}

internal class SettingsEffectHandlerImpl(
    private val activity: Activity,
    private val newLocalProfileExtra: String?,
    private val telecomManager: TelecomManager,
    private val clipboardManager: ClipboardManager,
    private val snackbarHostState: SnackbarHostState,
    private val coroutineScope: CoroutineScope,
) : SettingsEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            is Effect.OpenProfile -> openProfile(effect.contactId)
            is Effect.CopyBuildVersion -> copyBuildVersion(effect.buildVersion)
            is Effect.CreateProfile -> createProfile()
            is Effect.OpenAddAccount -> openAddAccount()
            is Effect.OpenDefaultAccountPicker -> openDefaultAccountPicker()
            is Effect.ShowImportDialog -> showImportDialog()
            is Effect.ShowExportDialog -> showExportDialog()
            is Effect.OpenBlockedNumbers -> openBlockedNumbers()
            is Effect.OpenAppPermissions -> openAppPermissions()
            is Effect.ShowSimImportSuccess -> showSimImportSuccess(effect.importedCount)
            is Effect.ShowSimImportFailure -> showMessage(
                activity.getString(R.string.sim_import_failed_toast),
            )
            is Effect.ShowNfcVCardSamples -> showNfcVCardSamples()
        }
    }

    private fun openProfile(contactId: Long) {
        val contactUri = ContentUris.withAppendedId(Contacts.CONTENT_URI, contactId)

        ImplicitIntentsUtil.startQuickContact(activity, contactUri)
    }

    private fun copyBuildVersion(buildVersion: String) {
        clipboardManager.setPrimaryClip(ClipData.newPlainText(null, buildVersion))
    }

    private fun createProfile() {
        val intent = Intent(Intent.ACTION_INSERT, Contacts.CONTENT_URI)
        newLocalProfileExtra?.let { intent.putExtra(it, true) }

        ImplicitIntentsUtil.startActivityInApp(activity, intent)
    }

    private fun openAddAccount() {
        ImplicitIntentsUtil.startActivityOutsideApp(
            activity,
            ImplicitIntentsUtil.getIntentForAddingAccount(),
        )
    }

    private fun openDefaultAccountPicker() {
        startActivity(Intent(ContactsContractSettings.ACTION_SET_DEFAULT_ACCOUNT))
    }

    private fun showImportDialog() {
        startActivity(UIIntents.getImportDialogIntent(activity))
    }

    private fun showExportDialog() {
        startActivity(UIIntents.getExportVCardIntent(activity))
    }

    private fun openBlockedNumbers() {
        val intent = telecomManager.createManageBlockedNumbersIntent() ?: return

        startActivity(intent)
    }

    private fun openAppPermissions() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", activity.packageName, null))

        startActivity(intent)
    }

    private fun showSimImportSuccess(importedCount: Int) {
        val format = MessageFormat(
            activity.getString(R.string.sim_import_success_toast_fmt),
            Locale.getDefault(),
        )

        showMessage(format.format(mapOf("count" to importedCount)))
    }

    private fun showNfcVCardSamples() {
        val samples = NfcVCardSample.entries
        AlertDialog.Builder(activity)
            .setTitle(R.string.debug_simulate_nfc_vcard)
            .setItems(samples.map { it.label }.toTypedArray()) { _, which ->
                simulateNfcVCard(samples[which])
            }
            .show()
    }

    private fun simulateNfcVCard(sample: NfcVCardSample) {
        val record = NdefRecord.createMime(sample.mimeType, sample.bytes)
        val intent = Intent(NfcAdapter.ACTION_NDEF_DISCOVERED)
            .setClass(activity, NfcImportVCardActivity::class.java)
            .setType(sample.mimeType)
            .putExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, arrayOf(NdefMessage(record)))

        startActivity(intent)
    }

    private fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long,
            )
        }
    }

    private fun startActivity(intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Could not start $intent", e)
        }
    }

    private companion object {
        const val TAG = "SettingsEffectHandler"
    }
}
