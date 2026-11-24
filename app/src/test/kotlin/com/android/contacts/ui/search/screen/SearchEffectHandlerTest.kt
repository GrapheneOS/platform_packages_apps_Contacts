package com.android.contacts.ui.search.screen

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.QuickContact
import com.android.contacts.ui.contactdetails.ContactDetailsActivity
import com.android.contacts.ui.search.screen.model.SearchEffect as Effect
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
internal class SearchEffectHandlerTest {

    private val activity = mockk<Activity>(relaxed = true)

    private val handler = SearchEffectHandlerImpl(activity)

    @Before
    fun setUp() {
        every { activity.packageName } returns PACKAGE_NAME
    }

    @Test
    fun close_finishesTheActivity() {
        handler.handle(Effect.Close)

        verify { activity.finish() }
        verify(exactly = 0) { activity.startActivity(any()) }
    }

    @Test
    fun openContact_startsContactDetails() {
        handler.handle(Effect.OpenContact(CONTACT_URI))

        val intent = slot<Intent>()
        verify { activity.startActivity(capture(intent)) }
        assertEquals(PACKAGE_NAME, intent.captured.component?.packageName)
        assertEquals(ContactDetailsActivity::class.java.name, intent.captured.component?.className)
        assertEquals(CONTACT_URI, intent.captured.data)
    }

    @Test
    fun openContact_keepsTheSearchOpen() {
        handler.handle(Effect.OpenContact(CONTACT_URI))

        verify(exactly = 0) { activity.finish() }
    }

    @Test
    fun openEnterpriseContact_showsQuickContact() {
        val activity = Robolectric.buildActivity(Activity::class.java).get()

        SearchEffectHandlerImpl(activity).handle(Effect.OpenEnterpriseContact(CONTACT_URI))

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(QuickContact.ACTION_QUICK_CONTACT, intent.action)
        assertEquals(CONTACT_URI, intent.data)
        assertEquals(QuickContact.MODE_LARGE, intent.getIntExtra(QuickContact.EXTRA_MODE, -1))
        assertFalse(activity.isFinishing)
    }

    private companion object {
        const val PACKAGE_NAME = "com.android.contacts"
        val CONTACT_URI: Uri = Uri.parse("content://com.android.contacts/contacts/lookup/key/7")
    }
}
