package com.android.contacts.ui.editor.contact.screen

import android.app.Activity
import android.widget.Toast
import com.android.contacts.R
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorEffect as Effect

internal interface ContactEditorEffectHandler {
    fun handle(effect: Effect)
}

internal class ContactEditorEffectHandlerImpl(
    private val activity: Activity,
) : ContactEditorEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            Effect.Close -> close()
            Effect.ShowErrorAndClose -> showErrorAndClose()
        }
    }

    private fun close() {
        activity.finish()
    }

    private fun showErrorAndClose() {
        Toast.makeText(
            activity,
            R.string.editor_failed_to_load,
            Toast.LENGTH_SHORT,
        ).show()
        activity.setResult(Activity.RESULT_CANCELED)
        close()
    }
}
