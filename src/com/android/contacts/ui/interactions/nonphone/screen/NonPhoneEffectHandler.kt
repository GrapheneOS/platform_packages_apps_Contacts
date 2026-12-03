package com.android.contacts.ui.interactions.nonphone.screen

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneEffect as Effect
import com.android.contacts.util.ImplicitIntentsUtil

internal interface NonPhoneEffectHandler {
    fun handle(effect: Effect)
}

internal class NonPhoneEffectHandlerImpl(
    private val activity: Activity,
) : NonPhoneEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            Effect.Close -> {
                activity.finish()
            }

            is Effect.AddToContacts -> {
                val intent = Intent(Intent.ACTION_INSERT_OR_EDIT)
                    .setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                    .putExtra(ContactsContract.Intents.Insert.PHONE, effect.phoneNumber)
                ImplicitIntentsUtil.startActivityInApp(activity, intent)
                activity.finish()
            }
        }
    }
}
