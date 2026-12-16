package com.android.contacts.data.contacts.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.ContactsContract.Directory
import app.cash.turbine.test
import com.android.contacts.data.contacts.model.DirectoryColumn
import com.android.contacts.data.contacts.model.DirectoryFilter
import com.android.contacts.data.contacts.repository.DirectoriesRepositoryImpl.Companion.PROJECTION
import com.android.contacts.data.contacts.repository.DirectoriesRepositoryImpl.Companion.SELECTION_FOR_SHORTCUT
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DirectoriesRepositoryTest {

    private val contentResolver = mockk<ContentResolver>(relaxed = true)

    private val subject = DirectoriesRepositoryImpl(
        contentResolver = contentResolver,
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun observeShortcutCapable_queriesDirectoriesWithFullShortcutSupport() = runTest {
        val queries = contentResolver.givenQueryRows()

        subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        val query = queries.single()
        assertEquals(Directory.CONTENT_URI, query.uri)
        assertArrayEquals(PROJECTION, query.projection)
        assertEquals(SELECTION_FOR_SHORTCUT, query.selection)
        assertNull(query.selectionArgs)
        assertEquals(Directory._ID, query.sortOrder)
    }

    @Test
    fun observeShortcutCapable_mapsRows() = runTest {
        contentResolver.givenQueryRows(
            directoryRow(10L, "com.example.exchange", 123, "Corporate Directory"),
            directoryRow(11L, null, 0, null),
        )

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertEquals(
            listOf(
                DirectoryColumn(
                    id = 10L,
                    displayName = "Corporate Directory",
                    packageName = "com.example.exchange",
                    typeResourceId = 123,
                ),
                DirectoryColumn(id = 11L),
            ),
            result,
        )
    }

    @Test
    fun observeShortcutCapable_skipsNonRemoteDirectories() = runTest {
        contentResolver.givenQueryRows(
            directoryRow(Directory.DEFAULT),
            directoryRow(Directory.LOCAL_INVISIBLE),
            directoryRow(Directory.ENTERPRISE_DEFAULT),
            directoryRow(Directory.ENTERPRISE_LOCAL_INVISIBLE),
            directoryRow(10L),
        )

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertEquals(listOf(10L), result.map { it.id })
    }

    @Test
    fun observeShortcutCapable_withBlankDisplayName_mapsToNull() = runTest {
        contentResolver.givenQueryRows(directoryRow(10L, displayName = "  "))

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertNull(result.single().displayName)
    }

    @Test
    fun observeShortcutCapable_withEmptyPackageName_mapsToNull() = runTest {
        contentResolver.givenQueryRows(directoryRow(10L, packageName = ""))

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertNull(result.single().packageName)
    }

    @Test
    fun observeShortcutCapable_withZeroTypeResourceId_mapsToNull() = runTest {
        contentResolver.givenQueryRows(directoryRow(10L, typeResourceId = 0))

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertNull(result.single().typeResourceId)
    }

    @Test
    fun observeShortcutCapable_whenCursorIsNull_emitsEmptyList() = runTest {
        contentResolver.givenQueryResult { null }

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun observeShortcutCapable_whenQueryFails_emitsEmptyList() = runTest {
        contentResolver.givenQueryResult { throw IllegalStateException("Provider unavailable") }

        val result = subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun observeShortcutCapable_observesDirectoriesUri() = runTest {
        val uriSlot = slot<Uri>()
        contentResolver.givenRegisteredContentObserver(uriSlot)
        contentResolver.givenQueryRows()

        subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).first()

        assertEquals(Directory.CONTENT_URI, uriSlot.captured)
    }

    @Test
    fun observeShortcutCapable_whenDirectoriesChange_emitsAgain() = runTest {
        val observerSlot = contentResolver.givenRegisteredContentObserver()
        contentResolver.givenQueryRows(directoryRow(10L))

        subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).test {
            assertEquals(10L, awaitItem().single().id)

            contentResolver.givenQueryRows(directoryRow(11L))
            observerSlot.captured.onChange(false)

            assertEquals(11L, awaitItem().single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeShortcutCapable_whenCollectionStops_unregistersObserver() = runTest {
        val observerSlot = contentResolver.givenRegisteredContentObserver()
        contentResolver.givenQueryRows()

        subject.observe(DirectoryFilter.SHORTCUT_CAPABLE).test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify { contentResolver.unregisterContentObserver(observerSlot.captured) }
    }

    @Test
    fun observeAll_queriesAllEnterpriseDirectories() = runTest {
        val queries = contentResolver.givenQueryRows()

        subject.observe(DirectoryFilter.ALL).first()

        val query = queries.single()
        assertEquals(Directory.ENTERPRISE_CONTENT_URI, query.uri)
        assertArrayEquals(PROJECTION, query.projection)
        assertNull(query.selection)
        assertNull(query.selectionArgs)
        assertEquals(Directory._ID, query.sortOrder)
    }

    @Test
    fun observeAll_keepsRemoteAndWorkProfileDirectories() = runTest {
        contentResolver.givenQueryRows(
            directoryRow(Directory.DEFAULT),
            directoryRow(Directory.LOCAL_INVISIBLE),
            directoryRow(Directory.ENTERPRISE_DEFAULT),
            directoryRow(Directory.ENTERPRISE_LOCAL_INVISIBLE),
            directoryRow(10L),
            directoryRow(ENTERPRISE_REMOTE_ID),
        )

        val result = subject.observe(DirectoryFilter.ALL).first()

        assertEquals(
            listOf(Directory.ENTERPRISE_DEFAULT, 10L, ENTERPRISE_REMOTE_ID),
            result.map { it.id },
        )
    }

    @Test
    fun observeAll_mapsIsEnterprise() = runTest {
        contentResolver.givenQueryRows(
            directoryRow(Directory.ENTERPRISE_DEFAULT),
            directoryRow(10L),
            directoryRow(ENTERPRISE_REMOTE_ID),
        )

        val result = subject.observe(DirectoryFilter.ALL).first()

        assertEquals(
            mapOf(
                Directory.ENTERPRISE_DEFAULT to true,
                10L to false,
                ENTERPRISE_REMOTE_ID to true,
            ),
            result.associate { it.id to it.isEnterprise },
        )
    }

    @Test
    fun observeAll_observesEnterpriseDirectoriesUri() = runTest {
        val uriSlot = slot<Uri>()
        contentResolver.givenRegisteredContentObserver(uriSlot)
        contentResolver.givenQueryRows()

        subject.observe(DirectoryFilter.ALL).first()

        assertEquals(Directory.ENTERPRISE_CONTENT_URI, uriSlot.captured)
    }

    @Test
    fun observeAll_whenQueryFails_emitsEmptyList() = runTest {
        contentResolver.givenQueryResult { throw IllegalStateException("Provider unavailable") }

        val result = subject.observe(DirectoryFilter.ALL).first()

        assertTrue(result.isEmpty())
    }

    private fun directoryRow(
        id: Long,
        packageName: String? = "com.example.directory",
        typeResourceId: Int = 1,
        displayName: String? = "Directory",
    ): Array<Any?> {
        return arrayOf(id, packageName, typeResourceId, displayName)
    }

    private companion object {
        const val ENTERPRISE_REMOTE_ID = Directory.ENTERPRISE_DEFAULT + 10L
    }
}
