package com.android.contacts.ui.home.mapper

import android.app.SearchManager
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.Contacts.People as LegacyPeople
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.Intents
import android.provider.ContactsContract.Intents.Insert
import com.android.contacts.list.UiIntentActions
import com.android.contacts.ui.home.model.HomeRequest
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class HomeRequestMapperTest {

    private val contentResolver = mockk<ContentResolver>()

    private val subject: HomeRequestMapper = HomeRequestMapperImpl(
        contentResolver = contentResolver,
    )

    @Before
    fun setUp() {
        every { contentResolver.getType(any()) } returns null
    }

    // Default

    @Test
    fun withoutAction_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent()))
    }

    @Test
    fun withMainAction_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent(Intent.ACTION_MAIN)))
    }

    // List actions

    @Test
    fun listAllContacts_showsAllContacts() {
        assertEquals(
            HomeRequest.Internal.ShowAllContacts,
            subject.map(Intent(UiIntentActions.LIST_ALL_CONTACTS_ACTION)),
        )
    }

    @Test
    fun listContactsWithPhones_showsContactsWithPhones() {
        assertEquals(
            HomeRequest.Internal.ShowContactsWithPhones,
            subject.map(Intent(UiIntentActions.LIST_CONTACTS_WITH_PHONES_ACTION)),
        )
    }

    // Search

    @Test
    fun search_withQuery_searchesTheQuery() {
        val intent = Intent(Intent.ACTION_SEARCH)
            .putExtra(SearchManager.QUERY, "john")
            .putExtra(Insert.PHONE, "555")

        assertEquals(HomeRequest.Internal.Search("john"), subject.map(intent))
    }

    @Test
    fun search_withEmptyQuery_fallsBackToThePhone() {
        val intent = Intent(Intent.ACTION_SEARCH)
            .putExtra(SearchManager.QUERY, "")
            .putExtra(Insert.PHONE, "555")
            .putExtra(Insert.EMAIL, "john@example.com")

        assertEquals(HomeRequest.Internal.Search("555"), subject.map(intent))
    }

    @Test
    fun search_withOnlyEmail_searchesTheEmail() {
        val intent = Intent(Intent.ACTION_SEARCH)
            .putExtra(Insert.EMAIL, "john@example.com")

        assertEquals(HomeRequest.Internal.Search("john@example.com"), subject.map(intent))
    }

    @Test
    fun search_withoutExtras_searchesNothing() {
        assertEquals(
            HomeRequest.Internal.Search(null),
            subject.map(Intent(Intent.ACTION_SEARCH)),
        )
    }

    // View

    @Test
    fun view_withContactListType_showsAllContacts() {
        val intent = Intent(Intent.ACTION_VIEW).setType(Contacts.CONTENT_TYPE)

        assertEquals(HomeRequest.Internal.ShowAllContacts, subject.map(intent))
    }

    @Suppress("DEPRECATION")
    @Test
    fun view_withLegacyPeopleType_showsAllContacts() {
        val intent = Intent(Intent.ACTION_VIEW).setType(LegacyPeople.CONTENT_TYPE)

        assertEquals(HomeRequest.Internal.ShowAllContacts, subject.map(intent))
    }

    @Test
    fun view_withDataResolvingToContactList_showsAllContacts() {
        every { contentResolver.getType(Contacts.CONTENT_URI) } returns Contacts.CONTENT_TYPE

        val intent = Intent(Intent.ACTION_VIEW, Contacts.CONTENT_URI)

        assertEquals(HomeRequest.Internal.ShowAllContacts, subject.map(intent))
    }

    @Test
    fun view_withoutDataOrType_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent(Intent.ACTION_VIEW)))
    }

    @Test
    fun view_withGroupUri_redirectsToTheGroup() {
        val intent = Intent(Intent.ACTION_VIEW, GROUP_URI)

        assertEquals(HomeRequest.Redirect.ViewGroup(GROUP_URI), subject.map(intent))
    }

    @Test
    fun view_withContactUri_redirectsToTheContact() {
        every { contentResolver.getType(CONTACT_URI) } returns Contacts.CONTENT_ITEM_TYPE

        val intent = Intent(Intent.ACTION_VIEW, CONTACT_URI)

        assertEquals(HomeRequest.Redirect.ViewContact(CONTACT_URI), subject.map(intent))
    }

    @Test
    fun view_withExplicitTypeAndData_doesNotQueryTheResolver() {
        every { contentResolver.getType(any()) } throws AssertionError("Unexpected query")

        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(CONTACT_URI, Contacts.CONTENT_ITEM_TYPE)

        assertEquals(HomeRequest.Redirect.ViewContact(CONTACT_URI), subject.map(intent))
    }

    // Edit

    @Test
    fun edit_withGroupUri_redirectsToTheGroup() {
        val intent = Intent(Intent.ACTION_EDIT, GROUP_URI)

        assertEquals(HomeRequest.Redirect.ViewGroup(GROUP_URI), subject.map(intent))
    }

    @Test
    fun edit_withContactUri_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent(Intent.ACTION_EDIT, CONTACT_URI)))
    }

    @Test
    fun edit_withoutData_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent(Intent.ACTION_EDIT)))
    }

    // Insert

    @Test
    fun insert_withGroupType_redirectsToCreateGroup() {
        val intent = Intent(Intent.ACTION_INSERT).setType(Groups.CONTENT_TYPE)

        assertEquals(HomeRequest.Redirect.CreateGroup, subject.map(intent))
    }

    @Test
    fun insert_withContactType_isDefault() {
        val intent = Intent(Intent.ACTION_INSERT).setType(Contacts.CONTENT_TYPE)

        assertEquals(HomeRequest.Default, subject.map(intent))
    }

    @Test
    fun insert_withoutType_isDefault() {
        assertEquals(HomeRequest.Default, subject.map(Intent(Intent.ACTION_INSERT)))
    }

    // Search suggestion

    @Test
    fun searchSuggestionClicked_withData_redirectsToTheContact() {
        val intent = Intent(Intents.SEARCH_SUGGESTION_CLICKED, CONTACT_URI)

        assertEquals(HomeRequest.Redirect.ViewContact(CONTACT_URI), subject.map(intent))
    }

    @Test
    fun searchSuggestionClicked_withoutData_isDefault() {
        assertEquals(
            HomeRequest.Default,
            subject.map(Intent(Intents.SEARCH_SUGGESTION_CLICKED)),
        )
    }

    private companion object {
        val GROUP_URI: Uri = ContentUris.withAppendedId(Groups.CONTENT_URI, 5L)
        val CONTACT_URI: Uri = Uri.parse("content://com.android.contacts/contacts/lookup/key/7")
    }
}
