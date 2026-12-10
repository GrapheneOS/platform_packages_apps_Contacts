package com.android.contacts.data.contacts.delegate

import android.content.ContentResolver
import android.database.MatrixCursor
import android.provider.ContactsContract.RawContacts
import com.android.contacts.data.contacts.model.DeletableRawContact
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class QueryDeletableRawContactsRepositoryDelegateTest {

    private val contentResolver = mockk<ContentResolver>(relaxed = true)

    private val subject: QueryDeletableRawContactsRepositoryDelegate =
        QueryDeletableRawContactsRepositoryDelegateImpl(
            contentResolver = contentResolver,
            coroutineDispatcher = UnconfinedTestDispatcher(),
        )

    @Test
    fun withoutContactIds_returnsEmptyListWithoutQuerying() = runTest {
        assertEquals(
            emptyList<DeletableRawContact>(),
            subject.queryDeletableRawContacts(emptyList()),
        )

        verify(exactly = 0) { contentResolver.query(any(), any(), any(), any(), any()) }
    }

    @Test
    fun withContactIds_queriesNonDeletedRawContactsOfThoseContacts() = runTest {
        givenRows()

        subject.queryDeletableRawContacts(listOf(1L, 2L))

        verify {
            contentResolver.query(
                RawContacts.CONTENT_URI,
                QueryDeletableRawContactsRepositoryDelegateImpl.PROJECTION,
                QueryDeletableRawContactsRepositoryDelegateImpl.SELECTION_PREFIX + "1,2)",
                null,
                null,
            )
        }
    }

    @Test
    fun selection_excludesDeletedRawContacts() {
        assertEquals(
            "${RawContacts.DELETED}=0 AND ${RawContacts.CONTACT_ID} IN (",
            QueryDeletableRawContactsRepositoryDelegateImpl.SELECTION_PREFIX,
        )
    }

    @Test
    fun withRows_mapsThemToRawContacts() = runTest {
        givenRows(
            arrayOf(10L, "com.google", null, 1L, "Ada Lovelace", "Lovelace, Ada"),
            arrayOf(11L, "local", "plus", 2L, null, null),
        )

        val result = subject.queryDeletableRawContacts(listOf(1L, 2L))

        assertEquals(
            listOf(
                DeletableRawContact(
                    id = 10L,
                    contactId = 1L,
                    displayName = "Ada Lovelace",
                    displayNameAlt = "Lovelace, Ada",
                    accountType = "com.google",
                    accountDataSet = null,
                ),
                DeletableRawContact(
                    id = 11L,
                    contactId = 2L,
                    displayName = null,
                    displayNameAlt = null,
                    accountType = "local",
                    accountDataSet = "plus",
                ),
            ),
            result,
        )
    }

    @Test
    fun whenQueryFails_returnsNull() = runTest {
        every { contentResolver.query(any(), any(), any(), any(), any()) } returns null

        assertNull(subject.queryDeletableRawContacts(listOf(1L)))
    }

    private fun givenRows(vararg rows: Array<Any?>) {
        every { contentResolver.query(any(), any(), any(), any(), any()) } answers {
            MatrixCursor(QueryDeletableRawContactsRepositoryDelegateImpl.PROJECTION).apply {
                rows.forEach { addRow(it) }
            }
        }
    }
}
