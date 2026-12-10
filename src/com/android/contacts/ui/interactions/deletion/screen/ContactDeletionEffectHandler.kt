package com.android.contacts.ui.interactions.deletion.screen

import android.app.Activity
import com.android.contacts.ContactSaveService
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionEffect as Effect

internal interface ContactDeletionEffectHandler {
    fun handle(effect: Effect)
}

internal class ContactDeletionEffectHandlerImpl(
    private val activity: Activity,
) : ContactDeletionEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            Effect.Close -> {
                activity.setResult(Activity.RESULT_CANCELED)
                activity.finish()
            }
            is Effect.Delete -> delete(effect)
        }
    }

    private fun delete(effect: Effect.Delete) {
        activity.startService(
            ContactSaveService.createDeleteMultipleContactsIntent(
                activity,
                effect.contactIds.toLongArray(),
                effect.names.toTypedArray(),
            ),
        )
        activity.setResult(Activity.RESULT_OK)
        activity.finish()
    }
}
