package com.android.contacts.ui.common.util

import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.DIRECTORY_PARAM_KEY
import android.provider.ContactsContract.Directory
import com.android.contacts.domain.contacts.model.ContactItemKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class DirectoryContactUrisTest {

    @Test
    fun toLookupUri_pointsToTheContactLookupUri() {
        val uri = key(directoryId = 10L).toLookupUri()

        assertEquals(Contacts.CONTENT_LOOKUP_URI.authority, uri.authority)
        assertEquals(
            Contacts.CONTENT_LOOKUP_URI.pathSegments + listOf(LOOKUP_KEY, CONTACT_ID.toString()),
            uri.pathSegments,
        )
    }

    @Test
    fun toLookupUri_addsTheDirectoryParameter() {
        val uri = key(directoryId = 10L).toLookupUri()

        assertEquals("10", uri.getQueryParameter(DIRECTORY_PARAM_KEY))
        assertEquals(setOf(DIRECTORY_PARAM_KEY), uri.queryParameterNames)
    }

    @Test
    fun toLookupUri_keepsEnterpriseDirectoryIds() {
        val uri = key(directoryId = ENTERPRISE_REMOTE_ID).toLookupUri()

        assertEquals(ENTERPRISE_REMOTE_ID.toString(), uri.getQueryParameter(DIRECTORY_PARAM_KEY))
    }

    @Test
    fun isEnterprise_withRegularDirectories_isFalse() {
        assertFalse(key(directoryId = Directory.DEFAULT).isEnterprise)
        assertFalse(key(directoryId = 10L).isEnterprise)
    }

    @Test
    fun isEnterprise_withWorkProfileDirectories_isTrue() {
        assertTrue(key(directoryId = Directory.ENTERPRISE_DEFAULT).isEnterprise)
        assertTrue(key(directoryId = ENTERPRISE_REMOTE_ID).isEnterprise)
    }

    private fun key(directoryId: Long) = ContactItemKey.Directory(
        directoryId = directoryId,
        id = CONTACT_ID,
        lookupKey = LOOKUP_KEY,
    )

    private companion object {
        const val CONTACT_ID = 7L
        const val LOOKUP_KEY = "remote-lookup"
        const val ENTERPRISE_REMOTE_ID = Directory.ENTERPRISE_DEFAULT + 10L
    }
}
