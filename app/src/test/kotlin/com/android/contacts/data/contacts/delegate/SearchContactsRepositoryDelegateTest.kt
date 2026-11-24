package com.android.contacts.data.contacts.delegate

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.SearchSnippets
import app.cash.turbine.test
import com.android.contacts.data.contactdetails.model.ContactPhoto
import com.android.contacts.data.contacts.delegate.QueryContactsRepositoryDelegateImpl.Companion.PROJECTION
import com.android.contacts.data.contacts.model.ContactColumn
import com.android.contacts.data.contacts.model.ContactSearchColumn
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.data.tests.givenQueryResult
import com.android.contacts.data.tests.givenQueryRows
import com.android.contacts.data.tests.givenRegisteredContentObserver
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SearchContactsRepositoryDelegateTest {

    private val contentResolver = mockk<ContentResolver>(relaxed = true)

    private val subject = SearchContactsRepositoryDelegateImpl(
        contentResolver = contentResolver,
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun searchContacts_queriesEnterpriseFilterUriWithDeferredSnippeting() = runTest {
        val queries = contentResolver.givenQueryRows()

        subject.searchContacts(query = "alice b", sortOrder = SortOrder.GIVEN_NAME_FIRST).first()

        val query = queries.single()
        assertEquals(
            Contacts.ENTERPRISE_CONTENT_FILTER_URI.buildUpon()
                .appendPath("alice b")
                .appendQueryParameter(
                    ContactsContract.DIRECTORY_PARAM_KEY,
                    ContactsContract.Directory.DEFAULT.toString(),
                )
                .appendQueryParameter(SearchSnippets.DEFERRED_SNIPPETING_KEY, "1")
                .build(),
            query.uri,
        )
        assertArrayEquals(PROJECTION + SearchSnippets.SNIPPET, query.projection)
        assertNull(query.selection)
        assertNull(query.selectionArgs)
        assertEquals(Contacts.SORT_KEY_PRIMARY, query.sortOrder)
    }

    @Test
    fun searchContacts_withFamilyNameFirst_sortsByAlternativeKey() = runTest {
        val queries = contentResolver.givenQueryRows()

        subject.searchContacts("alice", SortOrder.FAMILY_NAME_FIRST).first()

        assertEquals(Contacts.SORT_KEY_ALTERNATIVE, queries.single().sortOrder)
    }

    @Test
    fun searchContacts_mapsContactColumns() = runTest {
        contentResolver.givenQueryRows(
            searchRow(1L, "Alice Smith", "Smith, Alice", "content://photo/1", 1, "lookup-1", null),
            searchRow(2L, null, null, null, 0, null, null),
        )

        val result = subject.searchContacts("a", SortOrder.GIVEN_NAME_FIRST).first()

        assertEquals(
            listOf(
                ContactSearchColumn(
                    contact = ContactColumn(
                        id = 1L,
                        lookupKey = "lookup-1",
                        displayNamePrimary = "Alice Smith",
                        displayNameAlternative = "Smith, Alice",
                        photo = ContactPhoto.Uri("content://photo/1"),
                        isStarred = true,
                    ),
                ),
                ContactSearchColumn(contact = ContactColumn(id = 2L)),
            ),
            result,
        )
    }

    @Test
    fun searchContacts_withMultilineSnippet_extractsMatchedLineWithoutMarkers() = runTest {
        contentResolver.givenQueryRows(
            searchRow(snippet = "Home\n[alice]@example.org\nWork"),
        )

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        val column = result.single()
        assertEquals("alice@example.org", column.snippet)
        assertFalse(column.isSnippetDeferred)
    }

    @Test
    fun searchContacts_withSeveralMatchesOnOneLine_keepsWholeLine() = runTest {
        contentResolver.givenQueryRows(searchRow(snippet = "first\n[a]b [c]d\nlast"))

        val result = subject.searchContacts("a", SortOrder.GIVEN_NAME_FIRST).first()

        assertEquals("ab cd", result.single().snippet)
    }

    @Test
    fun searchContacts_withMatchesSpanningLines_keepsAllMatchedLines() = runTest {
        contentResolver.givenQueryRows(searchRow(snippet = "first\n[a]1\n[a]2\nlast"))

        val result = subject.searchContacts("a", SortOrder.GIVEN_NAME_FIRST).first()

        assertEquals("a1\na2", result.single().snippet)
    }

    @Test
    fun searchContacts_withUnterminatedMatch_extractsLineOfMatchStart() = runTest {
        contentResolver.givenQueryRows(searchRow(snippet = "first\n[alice\nlast"))

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        assertEquals("alice", result.single().snippet)
    }

    @Test
    fun searchContacts_withSnippetWithoutMatch_mapsSnippetToNull() = runTest {
        contentResolver.givenQueryRows(searchRow(snippet = "no match here"))

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        assertNull(result.single().snippet)
    }

    @Test
    fun searchContacts_withoutSnippet_mapsSnippetToNull() = runTest {
        contentResolver.givenQueryRows(searchRow(snippet = null))

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        assertNull(result.single().snippet)
    }

    @Test
    fun searchContacts_whenSnippetingIsDeferred_keepsRawSnippet() = runTest {
        contentResolver.givenQueryRows(
            searchRow(snippet = "Alice Smith"),
            extras = Bundle().apply { putBoolean(ContactsContract.DEFERRED_SNIPPETING, true) },
        )

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        val column = result.single()
        assertEquals("Alice Smith", column.snippet)
        assertTrue(column.isSnippetDeferred)
    }

    @Test
    fun searchContacts_whenCursorIsNull_emitsEmptyList() = runTest {
        contentResolver.givenQueryResult { null }

        val result = subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun searchContacts_observesContactsUri() = runTest {
        val uriSlot = slot<Uri>()
        contentResolver.givenRegisteredContentObserver(uriSlot)
        contentResolver.givenQueryRows()

        subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).first()

        assertEquals(Contacts.CONTENT_URI, uriSlot.captured)
    }

    @Test
    fun searchContacts_whenContactsChange_emitsAgain() = runTest {
        val observerSlot = contentResolver.givenRegisteredContentObserver()
        contentResolver.givenQueryRows(searchRow(id = 1L))

        subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).test {
            assertEquals(1L, awaitItem().single().contact.id)

            contentResolver.givenQueryRows(searchRow(id = 2L))
            observerSlot.captured.onChange(false)

            assertEquals(2L, awaitItem().single().contact.id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun searchContacts_whenCollectionStops_unregistersObserver() = runTest {
        val observerSlot = contentResolver.givenRegisteredContentObserver()
        contentResolver.givenQueryRows()

        subject.searchContacts("alice", SortOrder.GIVEN_NAME_FIRST).test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify { contentResolver.unregisterContentObserver(observerSlot.captured) }
    }

    private fun searchRow(
        id: Long = 1L,
        displayNamePrimary: String? = "Alice",
        displayNameAlternative: String? = null,
        photoUri: String? = null,
        starred: Int = 0,
        lookupKey: String? = null,
        snippet: String? = null,
    ): Array<Any?> {
        return arrayOf(
            id,
            displayNamePrimary,
            displayNameAlternative,
            photoUri,
            starred,
            lookupKey,
            snippet,
        )
    }
}
