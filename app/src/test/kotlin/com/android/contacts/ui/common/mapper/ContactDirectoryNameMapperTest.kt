package com.android.contacts.ui.common.mapper

import android.content.pm.PackageManager
import android.content.res.Resources
import android.provider.ContactsContract.Directory
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactDirectory
import com.android.contacts.tests.targetContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class ContactDirectoryNameMapperTest {

    private val packageManager = mockk<PackageManager>()

    private val subject: ContactDirectoryNameMapper = ContactDirectoryNameMapperImpl(
        resources = targetContext.resources,
        packageManager = packageManager,
    )

    // Display name

    @Test
    fun map_withDisplayName_usesIt() {
        assertEquals("Work", subject.map(DIRECTORY_WITH_TYPE.copy(displayName = "Work")))

        verify(exactly = 0) { packageManager.getResourcesForApplication(any<String>()) }
    }

    @Test
    fun map_withDisplayNameOnEnterpriseDirectory_usesIt() {
        val directory = ContactDirectory(
            id = Directory.ENTERPRISE_DEFAULT,
            displayName = "Corp",
            isEnterprise = true,
        )

        assertEquals("Corp", subject.map(directory))
    }

    // Type label

    @Test
    fun map_withoutDisplayName_usesTypeLabelFromPackage() {
        givenTypeLabel("Exchange")

        assertEquals("Exchange", subject.map(DIRECTORY_WITH_TYPE))
    }

    @Test
    fun map_withTypeLabelOnEnterpriseDirectory_prefersTypeLabel() {
        givenTypeLabel("Exchange")

        assertEquals("Exchange", subject.map(DIRECTORY_WITH_TYPE.copy(isEnterprise = true)))
    }

    @Test
    fun map_withoutTypeResource_skipsThePackage() {
        val directory = ContactDirectory(id = 10L, packageName = PACKAGE_NAME)

        assertEquals(string(R.string.directory_search_label), subject.map(directory))
        verify(exactly = 0) { packageManager.getResourcesForApplication(any<String>()) }
    }

    @Test
    fun map_withoutPackage_skipsTheTypeResource() {
        val directory = ContactDirectory(id = 10L, typeResourceId = TYPE_RESOURCE_ID)

        assertEquals(string(R.string.directory_search_label), subject.map(directory))
        verify(exactly = 0) { packageManager.getResourcesForApplication(any<String>()) }
    }

    @Test
    fun map_whenPackageIsMissing_usesFallback() {
        every {
            packageManager.getResourcesForApplication(any<String>())
        } throws PackageManager.NameNotFoundException()

        assertEquals(string(R.string.directory_search_label), subject.map(DIRECTORY_WITH_TYPE))
    }

    @Test
    fun map_whenTypeResourceIsMissing_usesFallback() {
        val packageResources = mockk<Resources>()
        every { packageResources.getString(any()) } throws Resources.NotFoundException()
        every { packageManager.getResourcesForApplication(any<String>()) } returns packageResources

        assertEquals(string(R.string.directory_search_label), subject.map(DIRECTORY_WITH_TYPE))
    }

    // Fallback

    @Test
    fun map_withoutNameOrType_usesDirectoryLabel() {
        assertEquals(
            string(R.string.directory_search_label),
            subject.map(ContactDirectory(id = 10L)),
        )
    }

    @Test
    fun map_enterpriseDirectoryWithoutNameOrType_usesWorkDirectoryLabel() {
        val directory = ContactDirectory(id = ENTERPRISE_REMOTE_ID, isEnterprise = true)

        assertEquals(string(R.string.directory_search_label_work), subject.map(directory))
    }

    @Test
    fun map_enterpriseDefaultDirectoryWithoutNameOrType_usesWorkProfileContactsLabel() {
        val directory = ContactDirectory(id = Directory.ENTERPRISE_DEFAULT, isEnterprise = true)

        assertEquals(string(R.string.list_filter_phones_work), subject.map(directory))
    }

    @Test
    fun map_enterpriseDefaultDirectory_usesWorkProfileContactsLabelEvenIfNotFlagged() {
        val directory = ContactDirectory(id = Directory.ENTERPRISE_DEFAULT)

        assertEquals(string(R.string.list_filter_phones_work), subject.map(directory))
    }

    @Test
    fun map_enterpriseDefaultDirectory_whenTypeLabelIsMissing_usesWorkProfileContactsLabel() {
        every {
            packageManager.getResourcesForApplication(any<String>())
        } throws PackageManager.NameNotFoundException()
        val directory = DIRECTORY_WITH_TYPE.copy(id = Directory.ENTERPRISE_DEFAULT)

        assertEquals(string(R.string.list_filter_phones_work), subject.map(directory))
    }

    private fun givenTypeLabel(label: String) {
        val packageResources = mockk<Resources>()
        every { packageResources.getString(TYPE_RESOURCE_ID) } returns label
        every { packageManager.getResourcesForApplication(PACKAGE_NAME) } returns packageResources
    }

    private fun string(id: Int): String = targetContext.getString(id)

    private companion object {
        const val PACKAGE_NAME = "com.example.directory"
        const val TYPE_RESOURCE_ID = 42
        const val ENTERPRISE_REMOTE_ID = Directory.ENTERPRISE_DEFAULT + 10L

        val DIRECTORY_WITH_TYPE = ContactDirectory(
            id = 10L,
            packageName = PACKAGE_NAME,
            typeResourceId = TYPE_RESOURCE_ID,
        )
    }
}
