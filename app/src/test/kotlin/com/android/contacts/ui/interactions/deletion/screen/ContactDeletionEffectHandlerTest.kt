package com.android.contacts.ui.interactions.deletion.screen

import android.app.Activity
import android.content.Intent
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

        subject.handle(Effect.Delete(contactIds = listOf(1L, 2L), names = listOf("Ada")))

        verify {
            ContactSaveService.createDeleteMultipleContactsIntent(
                activity,
                longArrayOf(1L, 2L),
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
