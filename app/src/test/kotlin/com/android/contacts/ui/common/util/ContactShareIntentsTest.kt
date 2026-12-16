package com.android.contacts.ui.common.util

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.Contacts
import com.android.contacts.tests.targetContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class ContactShareIntentsTest {

    @Test
    fun build_withoutLookupKeys_returnsNull() {
        assertNull(ContactShareIntents.build(targetContext, emptyList()))
    }

    @Test
    fun build_returnsAChooser() {
        val intent = build("lookup-1")

        assertEquals(Intent.ACTION_CHOOSER, intent.action)
    }

    @Test
    fun build_withOneContact_sharesItsVCard() {
        val send = build("lookup-1").sendIntent()

        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals(Contacts.CONTENT_VCARD_TYPE, send.type)
        assertEquals(
            Uri.withAppendedPath(Contacts.CONTENT_VCARD_URI, "lookup-1"),
            send.stream(),
        )
    }

    @Test
    fun build_withOneContact_titlesTheChooserInSingular() {
        val intent = build("lookup-1")

        assertEquals("Share contact via", intent.title())
    }

    @Test
    fun build_withSeveralContacts_sharesTheMultiVCard() {
        val stream = build("lookup-1", "lookup-2").sendIntent().stream()

        assertEquals(Contacts.CONTENT_MULTI_VCARD_URI.authority, stream.authority)
        assertEquals(
            Contacts.CONTENT_MULTI_VCARD_URI.pathSegments + "lookup-1:lookup-2",
            stream.pathSegments,
        )
    }

    @Test
    fun build_withSeveralContacts_keepsTheirOrder() {
        val stream = ContactShareIntents.build(targetContext, linkedSetOf("b", "a", "c"))!!
            .sendIntent()
            .stream()

        assertEquals("b:a:c", stream.lastPathSegment)
    }

    @Test
    fun build_withSeveralContacts_preservesEncodedLookupKeys() {
        val stream = build("1234i${Uri.encode("a/b")}", "5678i${Uri.encode("c:d")}")
            .sendIntent()
            .stream()

        assertEquals(
            listOf("1234ia/b", "5678ic:d"),
            stream.lastPathSegment!!.split(":").map(Uri::decode),
        )
    }

    @Test
    fun build_withSeveralContacts_titlesTheChooserInPlural() {
        val intent = build("lookup-1", "lookup-2")

        assertEquals("Share contacts via", intent.title())
    }

    @Test
    fun build_grantsReadPermissionOnTheShareUri() {
        val send = build("lookup-1").sendIntent()

        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(send.stream(), send.clipData?.getItemAt(0)?.uri)
    }

    @Test
    fun build_passesTheReadPermissionToTheChooser() {
        val intent = build("lookup-1")

        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(intent.sendIntent().stream(), intent.clipData?.getItemAt(0)?.uri)
    }

    private fun build(vararg lookupKeys: String): Intent {
        return ContactShareIntents.build(targetContext, lookupKeys.toList())!!
    }

    private fun Intent.sendIntent(): Intent {
        return getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
    }

    private fun Intent.stream(): Uri {
        return getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!
    }

    private fun Intent.title(): String? {
        return getCharSequenceExtra(Intent.EXTRA_TITLE)?.toString()
    }
}
