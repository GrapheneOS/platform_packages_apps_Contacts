package com.android.contacts.ui.editor.contact

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.android.contacts.R
import com.android.contacts.activities.RequestPermissionsActivity
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.editor.contact.screen.ContactEditorEffectHandlerImpl
import com.android.contacts.ui.editor.contact.screen.ContactEditorScreen
import com.android.contacts.ui.editor.contact.screen.ContactEditorViewModel
import com.android.contacts.ui.editor.contact.screen.mapper.ContactEditorArgumentsMapper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ContactEditorActivity : ComponentActivity() {

    @Inject
    internal lateinit var argumentsMapper: ContactEditorArgumentsMapper

    private val viewModel by viewModels<ContactEditorViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (RequestPermissionsActivity.startPermissionActivityIfNeeded(this)) {
            return
        }

        val arguments = argumentsMapper.map(intent)
        if (arguments == null) {
            Toast.makeText(this, R.string.editor_failed_to_load, Toast.LENGTH_SHORT).show()
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        viewModel.bind(arguments)

        val effectHandler = ContactEditorEffectHandlerImpl(activity = this)

        setContent {
            AppTheme {
                ContactEditorScreen(
                    effectHandler = effectHandler,
                    screenModel = viewModel,
                )
            }
        }
    }
}
