package com.android.contacts.ui.interactions.nonphone

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.android.contacts.activities.RequestPermissionsActivity
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.interactions.nonphone.screen.NonPhoneDialog
import com.android.contacts.ui.interactions.nonphone.screen.NonPhoneEffectHandlerImpl
import com.android.contacts.ui.interactions.nonphone.screen.NonPhoneViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NonPhoneActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (RequestPermissionsActivity.startPermissionActivityIfNeeded(this)) {
            return
        }

        val effectHandler = NonPhoneEffectHandlerImpl(activity = this)

        setContent {
            AppTheme {
                NonPhoneDialog(
                    effectHandler = effectHandler,
                )
            }
        }
    }

    override val defaultViewModelCreationExtras: CreationExtras
        get() {
            return CreationExtras(super.defaultViewModelCreationExtras) {
                set(
                    DEFAULT_ARGS_KEY,
                    Bundle().apply {
                        putParcelable(NonPhoneViewModel.EXTRA_DATA, intent.data)
                    },
                )
            }
        }
}
