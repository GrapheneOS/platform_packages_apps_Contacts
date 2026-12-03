package com.android.contacts.ui.interactions.nonphone.screen

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import com.android.contacts.ui.interactions.nonphone.screen.model.NonPhoneEffect as Effect
import com.android.contacts.util.ImplicitIntentsUtil
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NonPhoneEffectHandlerTest {

    private val activity = mockk<Activity>(relaxed = true)
    private val intentSlot = slot<Intent>()

    @Before
    fun setUp() {
        mockkStatic(ImplicitIntentsUtil::class)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun close_finishesActivity() {
        buildSubject().handle(Effect.Close)

        verify { activity.finish() }
    }

    @Test
    fun addToContacts_startsInsertOrEditIntentAndFinishesActivity() {
        val phoneNumber = "+15550100"
        buildSubject().handle(Effect.AddToContacts(phoneNumber))

        verify { ImplicitIntentsUtil.startActivityInApp(activity, capture(intentSlot)) }
        val intent = intentSlot.captured
        assertEquals(Intent.ACTION_INSERT_OR_EDIT, intent.action)
        assertEquals(ContactsContract.Contacts.CONTENT_ITEM_TYPE, intent.type)
        assertEquals(
            phoneNumber,
            intent.getStringExtra(ContactsContract.Intents.Insert.PHONE),
        )
        verify { activity.finish() }
    }

    private fun buildSubject(): NonPhoneEffectHandler {
        return NonPhoneEffectHandlerImpl(activity = activity)
    }
}
