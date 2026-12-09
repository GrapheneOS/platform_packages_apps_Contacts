package com.android.contacts.data.rawcontacts.delegate

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class GetContactLookupUriRepositoryDelegateTest {

    private val contentResolver = mockk<ContentResolver>()

    private val delegate = GetContactLookupUriRepositoryDelegateImpl(
        contentResolver = contentResolver,
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun getContactLookupUri_queriesASingleDataRowOfTheRawContact() =
        runTest {
            val uri = slot<Uri>()
            val projection = slot<Array<String>>()
            val selection = slot<String>()
            val selectionArgs = slot<Array<String>>()
            every {
                contentResolver.query(
                    capture(uri),
                    capture(projection),
                    capture(selection),
                    capture(selectionArgs),
                    any<String>(),
                )
            } returns null

            delegate.getContactLookupUri(RAW_CONTACT_URI)

            assertEquals(Data.CONTENT_URI.path, uri.captured.path)
            assertEquals("1", uri.captured.getQueryParameter(ContactsContract.LIMIT_PARAM_KEY))
            assertArrayEquals(arrayOf(Data.CONTACT_ID, Data.LOOKUP_KEY), projection.captured)
            assertEquals("${Data.RAW_CONTACT_ID} = ?", selection.captured)
            assertArrayEquals(arrayOf(RAW_CONTACT_ID.toString()), selectionArgs.captured)
        }

    @Test
    fun getContactLookupUri_whenThereIsADataRow_returnsItsContactLookupUri() =
        runTest {
            givenQueryReturns(dataCursor(CONTACT_ID, LOOKUP_KEY))

            assertEquals(
                Contacts.getLookupUri(CONTACT_ID, LOOKUP_KEY),
                delegate.getContactLookupUri(RAW_CONTACT_URI),
            )
        }

    @Test
    fun getContactLookupUri_whenThereAreNoDataRows_returnsNull() =
        runTest {
            givenQueryReturns(dataCursor())

            assertNull(delegate.getContactLookupUri(RAW_CONTACT_URI))
        }

    @Test
    fun getContactLookupUri_whenTheQueryFails_returnsNull() =
        runTest {
            givenQueryReturns(null)

            assertNull(delegate.getContactLookupUri(RAW_CONTACT_URI))
        }

    @Test
    fun getContactLookupUri_closesTheCursor() =
        runTest {
            val cursor = dataCursor(CONTACT_ID, LOOKUP_KEY)
            givenQueryReturns(cursor)

            delegate.getContactLookupUri(RAW_CONTACT_URI)

            verify { cursor.close() }
        }

    private fun dataCursor(vararg row: Any): Cursor {
        val cursor = MatrixCursor(arrayOf(Data.CONTACT_ID, Data.LOOKUP_KEY))
        if (row.isNotEmpty()) cursor.addRow(row)
        return spyk(cursor)
    }

    private fun givenQueryReturns(cursor: Cursor?) {
        every {
            contentResolver.query(
                any<Uri>(),
                any<Array<String>>(),
                any<String>(),
                any<Array<String>>(),
                any<String>(),
            )
        } returns cursor
    }

    private companion object {
        const val RAW_CONTACT_ID = 7L
        const val CONTACT_ID = 1L
        const val LOOKUP_KEY = "lookup"
        val RAW_CONTACT_URI: Uri =
            ContentUris.withAppendedId(RawContacts.CONTENT_URI, RAW_CONTACT_ID)
    }
}
