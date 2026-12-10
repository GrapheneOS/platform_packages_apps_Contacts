package com.android.contacts.ui.interactions.deletion

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.android.contacts.activities.RequestPermissionsActivity
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.interactions.deletion.screen.ContactDeletionDialog
import com.android.contacts.ui.interactions.deletion.screen.ContactDeletionEffectHandlerImpl
import com.android.contacts.ui.interactions.deletion.screen.ContactDeletionViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ContactDeletionActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (RequestPermissionsActivity.startPermissionActivityIfNeeded(this)) {
            return
        }

        val effectHandler = ContactDeletionEffectHandlerImpl(activity = this)

        setContent {
            AppTheme {
                ContactDeletionDialog(
                    effectHandler = effectHandler,
                )
            }
        }
    }

    companion object {
        const val RESULT_CODE_DELETED = 3

        @JvmStatic
        fun buildIntent(context: Context, vararg contactIds: Long): Intent {
            return Intent(context, ContactDeletionActivity::class.java)
                .putExtra(ContactDeletionViewModel.EXTRA_CONTACT_IDS, contactIds)
        }
    }
}
