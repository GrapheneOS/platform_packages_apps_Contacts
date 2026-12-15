package com.android.contacts.ui.interactions.deletion.screen

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.android.contacts.ContactSaveService
import com.android.contacts.ui.interactions.deletion.screen.model.ContactDeletionEffect as Effect
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class ContactDeletionEffectHandlerTest {

    private val activity = mockk<Activity>(relaxed = true)

    private val subject: ContactDeletionEffectHandler =
        ContactDeletionEffectHandlerImpl(activity = activity)

    @Before
    fun setUp() {
        mockkStatic(ContactSaveService::class)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun close_finishesAsCanceled() {
        subject.handle(Effect.Close)

        verifyOrder {
            activity.setResult(Activity.RESULT_CANCELED)
            activity.finish()
        }
    }

    @Test
    fun delete_startsTheServiceAndFinishesAsOk() {
        val intent = Intent()
        every {
            ContactSaveService.createDeleteMultipleContactsIntent(any(), any(), any())
        } returns intent

        val uris = listOf(Uri.parse("content://contacts/1"), Uri.parse("content://contacts/2"))

        subject.handle(Effect.Delete(contactUris = uris, names = listOf("Ada")))

        verify {
            ContactSaveService.createDeleteMultipleContactsIntent(
                activity,
                ArrayList(uris),
                arrayOf("Ada"),
            )
        }
        verifyOrder {
            activity.startService(intent)
            activity.setResult(Activity.RESULT_OK)
            activity.finish()
        }
    }
}
