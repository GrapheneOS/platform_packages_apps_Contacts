package com.android.contacts.ui.vcard.export

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.vcard.export.screen.ExportVCardDialog
import com.android.contacts.ui.vcard.export.screen.ExportVCardEffectHandlerImpl
import com.android.contacts.ui.vcard.export.screen.ExportVCardViewModel
import com.android.contacts.ui.vcard.export.screen.model.ExportVCardAction as Action
import com.android.contacts.vcard.VCardService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ExportVCardActivity : ComponentActivity() {

    private val viewModel by viewModels<ExportVCardViewModel>()

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onAction(Action.PermissionRequestFinished) }

    private val selectFileLauncher = registerForActivityResult(
        object : ActivityResultContracts.CreateDocument(VCardService.X_VCARD_MIME_TYPE) {
            override fun createIntent(
                context: Context,
                input: String,
            ): Intent {
                return super.createIntent(context, input)
                    .addCategory(Intent.CATEGORY_OPENABLE)
            }
        },
    ) { viewModel.onAction(Action.FileSelected(it)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val effectHandler = ExportVCardEffectHandlerImpl(
            activity = this,
            permissionsLauncher = permissionsLauncher,
            selectFileLauncher = selectFileLauncher,
        )

        setContent {
            AppTheme {
                ExportVCardDialog(
                    effectHandler = effectHandler,
                    screenModel = viewModel,
                )
            }
        }
    }
}
