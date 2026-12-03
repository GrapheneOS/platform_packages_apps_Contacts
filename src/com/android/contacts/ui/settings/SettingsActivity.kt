package com.android.contacts.ui.settings

import android.content.ClipboardManager
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.lifecycleScope
import com.android.contacts.ui.core.AppTheme
import com.android.contacts.ui.settings.screen.SettingsEffectHandlerImpl
import com.android.contacts.ui.settings.screen.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {

    @Inject
    lateinit var telecomManager: TelecomManager

    @Inject
    lateinit var clipboardManager: ClipboardManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val snackbarHostState = SnackbarHostState()
        val effectHandler = SettingsEffectHandlerImpl(
            activity = this,
            newLocalProfileExtra = intent.getStringExtra(EXTRA_NEW_LOCAL_PROFILE),
            telecomManager = telecomManager,
            clipboardManager = clipboardManager,
            snackbarHostState = snackbarHostState,
            coroutineScope = lifecycleScope,
        )

        setContent {
            AppTheme {
                SettingsScreen(
                    effectHandler = effectHandler,
                    snackbarHostState = snackbarHostState,
                    onNavigateBack = ::finish,
                )
            }
        }
    }

    companion object {
        const val EXTRA_NEW_LOCAL_PROFILE: String = "newLocalProfile"
    }
}
