package com.android.contacts.domain.contacts.usecase

import android.content.ContentUris
import android.provider.ContactsContract.Contacts
import com.android.contacts.data.rawcontacts.model.DeletableRawContact
import com.android.contacts.data.rawcontacts.repository.RawContactsRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.DisplaySettings
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.data.settings.repository.DisplaySettingsRepository
import com.android.contacts.domain.contacts.model.ContactDeletionInfo
import com.android.contacts.model.AccountTypeManager
import com.android.contacts.model.account.AccountType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class GetContactDeletionInfoTest {

    private val rawContactsRepository = mockk<RawContactsRepository>()
    private val displaySettingsRepository = mockk<DisplaySettingsRepository>()
    private val accountTypeManager = mockk<AccountTypeManager>()

    private val subject: GetContactDeletionInfo = GetContactDeletionInfoImpl(
        rawContactsRepository = rawContactsRepository,
        displaySettingsRepository = displaySettingsRepository,
        accountTypeManager = accountTypeManager,
    )

    @Before
    fun setUp() {
        givenDisplayOrder(DisplayOrder.GIVEN_NAME_FIRST)
        every { accountTypeManager.getAccountType(any(), any()) } returns null
        every { accountTypeManager.getAccountType(WRITABLE_TYPE, null) } returns
            accountType(writable = true)
        every { accountTypeManager.getAccountType(READ_ONLY_TYPE, null) } returns
            accountType(writable = false)
    }

    @Test
    fun queriesTheGivenContactIds() = runTest {
        givenRawContacts(rawContact(id = 10L, contactId = 1L))

        subject(listOf(1L, 2L))

        coVerify { rawContactsRepository.queryDeletableRawContacts(listOf(1L, 2L)) }
    }

    @Test
    fun whenQueryFails_returnsNull() = runTest {
        coEvery { rawContactsRepository.queryDeletableRawContacts(any()) } returns null

        assertNull(subject(listOf(1L)))
    }

    @Test
    fun whenThereAreNoRawContacts_returnsNull() = runTest {
        givenRawContacts()

        assertNull(subject(listOf(1L)))
    }

    @Test
    fun countsWritableAndReadOnlyRawContacts() = runTest {
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, accountType = WRITABLE_TYPE),
            rawContact(id = 11L, contactId = 1L, accountType = WRITABLE_TYPE),
            rawContact(id = 12L, contactId = 2L, accountType = READ_ONLY_TYPE),
        )

        val result = subject(listOf(1L, 2L))!!

        assertEquals(2, result.writableCount)
        assertEquals(1, result.readOnlyCount)
    }

    @Test
    fun unknownAccountTypes_countAsWritable() = runTest {
        givenRawContacts(rawContact(id = 10L, contactId = 1L, accountType = "unknown"))

        val result = subject(listOf(1L))!!

        assertEquals(1, result.writableCount)
        assertEquals(0, result.readOnlyCount)
    }

    @Test
    fun duplicateRawContacts_areCountedOnce() = runTest {
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, accountType = WRITABLE_TYPE),
            rawContact(id = 10L, contactId = 1L, accountType = WRITABLE_TYPE),
        )

        val result = subject(listOf(1L))!!

        assertEquals(1, result.writableCount)
    }

    @Test
    fun returnsTheFoundContactIdsAndOneNamePerContact() = runTest {
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, displayName = null),
            rawContact(id = 11L, contactId = 1L, displayName = "Ada"),
            rawContact(id = 12L, contactId = 1L, displayName = "Ada L."),
            rawContact(id = 13L, contactId = 2L, displayName = "Grace"),
            rawContact(id = 14L, contactId = 3L, displayName = ""),
        )

        val result = subject(listOf(1L, 2L, 3L, 4L))

        assertEquals(
            ContactDeletionInfo(
                contactUris = listOf(
                    ContentUris.withAppendedId(Contacts.CONTENT_URI, 1L),
                    ContentUris.withAppendedId(Contacts.CONTENT_URI, 2L),
                    ContentUris.withAppendedId(Contacts.CONTENT_URI, 3L),
                ),
                names = listOf("Ada", "Grace"),
                writableCount = 5,
                readOnlyCount = 0,
            ),
            result,
        )
    }

    @Test
    fun withLookupKeys_returnsLookupUris() = runTest {
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, lookupKey = "lookup-1"),
            rawContact(id = 11L, contactId = 2L, lookupKey = null),
            rawContact(id = 12L, contactId = 3L, lookupKey = ""),
        )

        val result = subject(listOf(1L, 2L, 3L))!!

        assertEquals(
            listOf(
                Contacts.getLookupUri(1L, "lookup-1"),
                ContentUris.withAppendedId(Contacts.CONTENT_URI, 2L),
                ContentUris.withAppendedId(Contacts.CONTENT_URI, 3L),
            ),
            result.contactUris,
        )
    }

    @Test
    fun withFamilyNameFirst_prefersAlternativeName() = runTest {
        givenDisplayOrder(DisplayOrder.FAMILY_NAME_FIRST)
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, displayName = "Ada", displayNameAlt = "L, Ada"),
            rawContact(id = 11L, contactId = 2L, displayName = "Grace", displayNameAlt = null),
        )

        val result = subject(listOf(1L, 2L))!!

        assertEquals(listOf("L, Ada", "Grace"), result.names)
    }

    @Test
    fun withGivenNameFirst_prefersPrimaryName() = runTest {
        givenRawContacts(
            rawContact(id = 10L, contactId = 1L, displayName = "Ada", displayNameAlt = "L, Ada"),
        )

        val result = subject(listOf(1L))!!

        assertEquals(listOf("Ada"), result.names)
    }

    private fun givenRawContacts(vararg rawContacts: DeletableRawContact) {
        coEvery { rawContactsRepository.queryDeletableRawContacts(any()) } returns
            rawContacts.toList()
    }

    private fun givenDisplayOrder(displayOrder: DisplayOrder) {
        every { displaySettingsRepository.observeDisplaySettings() } returns flowOf(
            DisplaySettings(
                sortOrder = SortOrder.GIVEN_NAME_FIRST,
                isSortOrderChangeable = true,
                displayOrder = displayOrder,
                isDisplayOrderChangeable = true,
                phoneticNameDisplay = PhoneticNameDisplay.HIDE_IF_EMPTY,
                isPhoneticNameDisplayChangeable = true,
            ),
        )
    }

    private fun accountType(writable: Boolean): AccountType {
        return mockk { every { areContactsWritable() } returns writable }
    }

    private fun rawContact(
        id: Long,
        contactId: Long,
        lookupKey: String? = null,
        displayName: String? = null,
        displayNameAlt: String? = null,
        accountType: String? = WRITABLE_TYPE,
    ) = DeletableRawContact(
        id = id,
        contactId = contactId,
        lookupKey = lookupKey,
        displayName = displayName,
        displayNameAlt = displayNameAlt,
        accountType = accountType,
        accountDataSet = null,
    )

    private companion object {
        const val WRITABLE_TYPE = "writable"
        const val READ_ONLY_TYPE = "read_only"
    }
}
