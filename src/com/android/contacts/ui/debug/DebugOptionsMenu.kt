package com.android.contacts.ui.debug

import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import androidx.appcompat.app.AlertDialog
import com.android.contacts.R
import com.android.contacts.domain.debug.usecase.ClearSeededTestData
import com.android.contacts.domain.debug.usecase.ExportDatabase
import com.android.contacts.domain.debug.usecase.IsExportDatabaseAvailable
import com.android.contacts.domain.debug.usecase.SeedTestData
import com.android.contacts.ui.debug.model.DebugOption
import com.android.contacts.ui.debug.model.NfcVCardSample
import com.android.contacts.ui.vcard.nfc.NfcImportVCardActivity
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class DebugOptionsMenu @Inject constructor(
    private val isExportDatabaseAvailable: IsExportDatabaseAvailable,
    private val exportDatabase: ExportDatabase,
    private val seedTestData: SeedTestData,
    private val clearSeededTestData: ClearSeededTestData,
) {
    fun show(context: Context) {
        val options = getOptions()
        val optionsLabels = options.map { context.getString(it.titleId) }.toTypedArray()
        AlertDialog.Builder(context)
            .setItems(optionsLabels) { _, which ->
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    when (options[which]) {
                        DebugOption.ExportDatabase -> exportDatabase()
                        DebugOption.SeedTestData -> seedTestData()
                        DebugOption.ClearSeededTestData -> clearSeededTestData()
                        DebugOption.SimulateNfcVCard -> showNfcVCardSamples(context)
                    }
                }
            }
            .show()
    }

    private fun getOptions(): List<DebugOption> {
        return DebugOption.entries
            .filter { it != DebugOption.ExportDatabase || isExportDatabaseAvailable() }
    }

    private fun showNfcVCardSamples(context: Context) {
        val samples = NfcVCardSample.entries
        AlertDialog.Builder(context)
            .setTitle(R.string.debug_simulate_nfc_vcard)
            .setItems(samples.map { it.label }.toTypedArray()) { _, which ->
                simulateNfcVCard(context, samples[which])
            }
            .show()
    }

    private fun simulateNfcVCard(
        context: Context,
        sample: NfcVCardSample,
    ) {
        val record = NdefRecord.createMime(sample.mimeType, sample.bytes)
        val intent = Intent(NfcAdapter.ACTION_NDEF_DISCOVERED)
            .setClass(context, NfcImportVCardActivity::class.java)
            .setType(sample.mimeType)
            .putExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, arrayOf(NdefMessage(record)))
        context.startActivity(intent)
    }
}
