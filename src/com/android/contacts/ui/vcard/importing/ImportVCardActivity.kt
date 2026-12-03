package com.android.contacts.ui.vcard.importing

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.importing.screen.ImportVCardDialog
import com.android.contacts.ui.vcard.importing.screen.ImportVCardEffectHandlerImpl
import com.android.contacts.ui.vcard.importing.screen.ImportVCardViewModel
import com.android.contacts.ui.vcard.importing.screen.model.ImportVCardAction as Action
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ImportVCardActivity : ComponentActivity() {

    private val viewModel by viewModels<ImportVCardViewModel>()

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onAction(Action.PermissionRequestFinished) }

    private val selectAccountLauncher = registerForActivityResult(
        SelectAccountActivity.Contract(),
    ) { viewModel.onAction(Action.AccountSelected(it)) }

    private val selectFilesLauncher = registerForActivityResult(
        object : ActivityResultContracts.OpenMultipleDocuments() {
            override fun createIntent(
                context: Context,
                input: Array<String>,
            ): Intent {
                return super.createIntent(context, input)
                    .addCategory(Intent.CATEGORY_OPENABLE)
            }
        },
    ) { viewModel.onAction(Action.FilesSelected(it)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setHideOverlayWindows(true)
        enableEdgeToEdge()

        intent.putExtra(ImportVCardViewModel.KEY_INITIAL_FILE, intent.data)

        val effectHandler = ImportVCardEffectHandlerImpl(
            activity = this,
            permissionsLauncher = permissionsLauncher,
            selectAccountLauncher = selectAccountLauncher,
            selectFilesLauncher = selectFilesLauncher,
        )

        setContent {
            AppTheme {
                ImportVCardDialog(
                    effectHandler = effectHandler,
                    screenModel = viewModel,
                )
            }
        }
    }
}
