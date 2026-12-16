package com.android.contacts.ui.home.screen

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.Contacts
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.material3.SnackbarHostState
import com.android.contacts.ContactSaveService
import com.android.contacts.R
import com.android.contacts.activities.ContactEditorActivity
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.model.account.AccountWithDataSet
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.contactdetails.ContactDetailsActivity
import com.android.contacts.ui.group.list.GroupsActivity
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeEffect as Effect
import com.android.contacts.ui.interactions.account.filter.AccountFilterActivity
import com.android.contacts.ui.interactions.deletion.ContactDeletionActivity
import com.android.contacts.ui.interactions.deletion.screen.ContactDeletionViewModel
import com.android.contacts.ui.interactions.importing.ImportActivity
import com.android.contacts.ui.search.SearchActivity
import com.android.contacts.ui.settings.SettingsActivity
import com.android.contacts.util.ImplicitIntentsUtil
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowToast

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeEffectHandlerTest {

    private val activity = mockk<Activity>(relaxed = true)
    private val accountFilterLauncher = mockk<ActivityResultLauncher<Intent>>(relaxed = true)
    private val deletionLauncher = mockk<ActivityResultLauncher<Intent>>(relaxed = true)
    private val snackbarHostState = SnackbarHostState()
    private val actions = mutableListOf<Action>()

    private val handler = HomeEffectHandlerImpl(
        activity = activity,
        accountFilterLauncher = accountFilterLauncher,
        deletionLauncher = deletionLauncher,
        snackbarHostState = snackbarHostState,
        coroutineScope = TestScope(UnconfinedTestDispatcher()),
        onAction = actions::add,
    )

    @Before
    fun setUp() {
        every { activity.packageName } returns PACKAGE_NAME
        every { activity.resources } returns targetContext.resources
        every { activity.applicationContext } returns targetContext
        every { activity.getString(any()) } answers {
            targetContext.getString(firstArg())
        }
        mockkStatic(ImplicitIntentsUtil::class)
        every { ImplicitIntentsUtil.startActivityOutsideApp(any(), any()) } returns Unit
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // Create contact

    @Test
    fun createContact_withAccount_startsTheInAppEditorForTheAccount() {
        val account = AccountModelFactory.build(name = "name", type = "type", dataSet = "set")

        handler.handle(Effect.CreateContact(account))

        val intent = startedIntent()
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertEquals(Contacts.CONTENT_URI, intent.data)
        assertEquals(PACKAGE_NAME, intent.`package`)
        assertEquals(
            AccountWithDataSet("name", "type", "set"),
            intent.getParcelableExtra(
                ContactEditorActivity.EXTRA_ACCOUNT_WITH_DATA_SET,
                AccountWithDataSet::class.java,
            ),
        )
    }

    @Test
    fun createContact_withoutAccount_startsTheEditorWithoutAccount() {
        handler.handle(Effect.CreateContact(account = null))

        val intent = startedIntent()
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertFalse(intent.hasExtra(ContactEditorActivity.EXTRA_ACCOUNT_WITH_DATA_SET))
    }

    // Navigation

    @Test
    fun openAccountFilter_launchesTheAccountFilterWithTheCurrentFilter() {
        val filter = ContactsAccountFilter.One(AccountModelFactory.build(name = "name"))

        handler.handle(Effect.OpenAccountFilter(filter))

        val intent = slot<Intent>()
        verify { accountFilterLauncher.launch(capture(intent)) }
        assertEquals(AccountFilterActivity::class.java.name, intent.captured.component?.className)
        assertEquals(
            filter,
            intent.captured.getParcelableExtra(
                AccountFilterActivity.EXTRA_FILTER,
                ContactsAccountFilter::class.java,
            ),
        )
    }

    @Test
    fun openContact_startsTheContactDetails() {
        handler.handle(Effect.OpenContact(CONTACT_URI))

        val intent = startedIntent()
        assertEquals(ContactDetailsActivity::class.java.name, intent.component?.className)
        assertEquals(CONTACT_URI, intent.data)
    }

    @Test
    fun openGroups_startsTheGroupsForTheAccount() {
        val account = AccountModelFactory.build(name = "name", type = "type")

        handler.handle(Effect.OpenGroups(account))

        val intent = startedIntent()
        assertEquals(GroupsActivity::class.java.name, intent.component?.className)
        assertEquals(
            account,
            intent.getParcelableExtra(GroupsActivity.EXTRA_ACCOUNT, AccountModel::class.java),
        )
    }

    @Test
    fun openGroups_withoutAccount_startsTheGroupsWithoutAccount() {
        handler.handle(Effect.OpenGroups(account = null))

        val intent = startedIntent()
        assertEquals(GroupsActivity::class.java.name, intent.component?.className)
        assertNull(
            intent.getParcelableExtra(GroupsActivity.EXTRA_ACCOUNT, AccountModel::class.java),
        )
    }

    @Test
    fun openSearch_withoutQuery_startsTheSearchFocused() {
        handler.handle(Effect.OpenSearch())

        val intent = startedIntent()
        assertEquals(SearchActivity::class.java.name, intent.component?.className)
        assertNull(intent.getStringExtra(SearchActivity.EXTRA_QUERY))
        assertTrue(intent.getBooleanExtra(SearchActivity.EXTRA_REQUEST_FOCUS, false))
    }

    @Test
    fun openSearch_withQuery_startsTheSearchWithTheQueryUnfocused() {
        handler.handle(Effect.OpenSearch(query = "john"))

        val intent = startedIntent()
        assertEquals("john", intent.getStringExtra(SearchActivity.EXTRA_QUERY))
        assertFalse(intent.getBooleanExtra(SearchActivity.EXTRA_REQUEST_FOCUS, true))
    }

    @Test
    fun openSettings_startsTheSettings() {
        handler.handle(Effect.OpenSettings)

        val intent = startedIntent()
        assertEquals(SettingsActivity::class.java.name, intent.component?.className)
        assertEquals(
            "newLocalProfile",
            intent.getStringExtra(SettingsActivity.EXTRA_NEW_LOCAL_PROFILE),
        )
    }

    @Test
    fun openImport_startsTheImportDialog() {
        handler.handle(Effect.OpenImport)

        assertEquals(ImportActivity::class.java.name, startedIntent().component?.className)
    }

    // Share

    @Test
    fun shareContacts_startsAVCardChooserOutsideTheApp() {
        handler.handle(Effect.ShareContacts(listOf("key-1", "key-2")))

        val intent = startedOutsideAppIntent()
        assertEquals(Intent.ACTION_CHOOSER, intent.action)
        val sendIntent = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SEND, sendIntent?.action)
        assertEquals(Contacts.CONTENT_VCARD_TYPE, sendIntent?.type)
    }

    @Test
    fun shareContacts_withoutLookupKeys_startsNothing() {
        handler.handle(Effect.ShareContacts(emptyList()))

        verify(exactly = 0) { ImplicitIntentsUtil.startActivityOutsideApp(any(), any()) }
    }

    @Test
    fun shareContacts_whenNoAppIsAvailable_showsTheShareError() {
        every {
            ImplicitIntentsUtil.startActivityOutsideApp(any(), any())
        } throws ActivityNotFoundException()

        handler.handle(Effect.ShareContacts(listOf("key-1")))

        assertEquals(
            targetContext.getString(R.string.share_error),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    // Delete & link

    @Test
    fun deleteContacts_launchesTheContactDeletion() {
        handler.handle(Effect.DeleteContacts(contactIds = listOf(1L, 2L)))

        val intent = slot<Intent>()
        verify { deletionLauncher.launch(capture(intent)) }
        assertEquals(
            ContactDeletionActivity::class.java.name,
            intent.captured.component?.className,
        )
        assertArrayEquals(
            longArrayOf(1L, 2L),
            intent.captured.getLongArrayExtra(ContactDeletionViewModel.EXTRA_CONTACT_IDS),
        )
    }

    @Test
    fun linkContacts_startsTheSaveServiceJoin() {
        handler.handle(Effect.LinkContacts(contactIds = listOf(3L, 4L)))

        val intent = startedServiceIntent()
        assertEquals(ContactSaveService.ACTION_JOIN_SEVERAL_CONTACTS, intent.action)
        assertArrayEquals(
            longArrayOf(3L, 4L),
            intent.getLongArrayExtra(ContactSaveService.EXTRA_CONTACT_IDS),
        )
    }

    // Snackbars

    @Test
    fun showGroupDeleted_showsASnackbarWithUndo() {
        handler.handle(Effect.ShowGroupDeleted(GROUP_DELETION))

        val visuals = snackbarHostState.currentSnackbarData?.visuals
        assertEquals(targetContext.getString(R.string.groupDeletedToast), visuals?.message)
        assertEquals(targetContext.getString(R.string.undo), visuals?.actionLabel)
    }

    @Test
    fun showGroupDeleted_whenUndoIsClicked_requestsTheUndo() {
        handler.handle(Effect.ShowGroupDeleted(GROUP_DELETION))

        snackbarHostState.currentSnackbarData?.performAction()

        assertEquals(listOf(Action.GroupEvents.UndoGroupDeletionClicked(GROUP_DELETION)), actions)
    }

    @Test
    fun showGroupDeleted_whenDismissed_requestsNothing() {
        handler.handle(Effect.ShowGroupDeleted(GROUP_DELETION))

        snackbarHostState.currentSnackbarData?.dismiss()

        assertTrue(actions.isEmpty())
    }

    @Test
    fun showConnectionError_showsASnackbarWithoutAction() {
        handler.handle(Effect.ShowConnectionError)

        val visuals = snackbarHostState.currentSnackbarData?.visuals
        assertEquals(targetContext.getString(R.string.connection_error_message), visuals?.message)
        assertNull(visuals?.actionLabel)
    }

    private fun startedIntent(): Intent {
        val intent = slot<Intent>()
        verify { activity.startActivity(capture(intent)) }

        return intent.captured
    }

    private fun startedServiceIntent(): Intent {
        val intent = slot<Intent>()
        verify { activity.startService(capture(intent)) }

        return intent.captured
    }

    private fun startedOutsideAppIntent(): Intent {
        val intent = slot<Intent>()
        verify { ImplicitIntentsUtil.startActivityOutsideApp(activity, capture(intent)) }

        return intent.captured
    }

    private companion object {
        const val PACKAGE_NAME = "com.android.contacts"
        val CONTACT_URI: Uri = Uri.parse("content://com.android.contacts/contacts/lookup/key/7")
        val GROUP_DELETION = GroupDeletion(undoData = Bundle())
    }
}
