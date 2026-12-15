package com.android.contacts.ui.home.screen.mapper

import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.data.accounts.model.SyncOff
import com.android.contacts.domain.accounts.model.AccountDisplayModel
import com.android.contacts.domain.accounts.model.ContactsAccountFilter
import com.android.contacts.domain.contacts.model.ContactItem
import com.android.contacts.domain.contacts.model.ContactItemKey
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.tests.factory.ContactItemFactory
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.common.mapper.ContactSectionedListMapper
import com.android.contacts.ui.common.model.ContactSectionedList
import com.android.contacts.ui.home.screen.model.HomeAccountUiState
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import com.android.contacts.ui.home.screen.model.HomeContentState
import com.android.contacts.ui.home.screen.model.HomeState
import com.android.contacts.ui.home.screen.model.HomeSyncState
import com.android.contacts.ui.home.screen.model.HomeUiState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class HomeUiStateMapperTest {

    private val contactSectionedListMapper = mockk<ContactSectionedListMapper>()

    private val subject: HomeUiStateMapper = HomeUiStateMapperImpl(
        resources = targetContext.resources,
        contactSectionedListMapper = contactSectionedListMapper,
    )

    @Before
    fun setUp() {
        every {
            contactSectionedListMapper.map(
                contacts = any(),
                suggestions = any(),
                directories = any(),
                selectedKeys = any(),
                showFavorites = any(),
                showLetters = any(),
            )
        } returns SECTIONED_LIST
    }

    @Test
    fun map_whenLoading_isLoading() {
        assertEquals(
            HomeUiState.Loading,
            subject.map(
                state = HomeState(),
                accountFilter = ContactsAccountFilter.All,
                content = HomeContentState.Loading,
                sync = HomeSyncState(),
            ),
        )
    }

    @Test
    fun map_whenReady_mapsTheContent() {
        val result = map()

        assertEquals(
            HomeUiState.Content(
                accountState = HomeAccountUiState.AllAccounts,
                activeFilters = persistentSetOf(),
                contacts = SECTIONED_LIST,
                selectionTitle = null,
                isSelecting = false,
                isSelectAllVisible = false,
                isLinkVisible = false,
                isCreateVisible = true,
                isImportVisible = false,
                deleteConfirmationMessage = null,
                syncOffMessage = null,
                isEnableSyncConfirmationVisible = false,
                isRefreshing = false,
                isRefreshEnabled = false,
            ),
            result,
        )
        verify {
            contactSectionedListMapper.map(
                contacts = CONTACTS,
                suggestions = any(),
                directories = any(),
                selectedKeys = emptySet(),
                showFavorites = true,
                showLetters = any(),
            )
        }
    }

    @Test
    fun map_mapsTheActiveFilters() {
        val filters = setOf(HomeContactsFilter.PHONE_CONTACTS, HomeContactsFilter.EMAIL_CONTACTS)

        val result = map(state = HomeState(activeFilters = filters))

        assertEquals(filters, result.activeFilters)
    }

    // Accounts

    @Test
    fun accountState_withoutAccounts_isTheNonSelectableNullAccount() {
        val result = map(accounts = emptyList())

        assertEquals(
            HomeAccountUiState.OneAccount(
                account = AccountDisplayModel(account = AccountModel.NULL, name = null),
                isSelectable = false,
            ),
            result.accountState,
        )
    }

    @Test
    fun accountState_withOneAccount_isThatAccountNotSelectable() {
        val result = map(
            accountFilter = ContactsAccountFilter.One(ACCOUNT_2.account),
            accounts = listOf(ACCOUNT_1),
        )

        assertEquals(
            HomeAccountUiState.OneAccount(account = ACCOUNT_1, isSelectable = false),
            result.accountState,
        )
    }

    @Test
    fun accountState_withSeveralAccountsAndAllFilter_isAllAccounts() {
        val result = map(accountFilter = ContactsAccountFilter.All)

        assertEquals(HomeAccountUiState.AllAccounts, result.accountState)
        assertTrue((result.accountState as HomeAccountUiState.Ready).isSelectable)
    }

    @Test
    fun accountState_withSeveralAccountsAndOneFilter_isTheSelectableFilteredAccount() {
        val result = map(accountFilter = ContactsAccountFilter.One(ACCOUNT_2.account))

        assertEquals(
            HomeAccountUiState.OneAccount(account = ACCOUNT_2, isSelectable = true),
            result.accountState,
        )
    }

    @Test
    fun accountState_withFilterForAMissingAccount_isAllAccounts() {
        val missing = AccountModelFactory.build(name = "missing", type = "com.example")

        val result = map(accountFilter = ContactsAccountFilter.One(missing))

        assertEquals(HomeAccountUiState.AllAccounts, result.accountState)
    }

    // Selection

    @Test
    fun map_whileSelectingSome_isInSelectionMode() {
        val result = map(state = HomeState(selectedKeys = setOf(CONTACT_1.key, CONTACT_2.key)))

        assertEquals("2 selected", result.selectionTitle)
        assertTrue(result.isSelecting)
        assertTrue(result.isSelectAllVisible)
        assertTrue(result.isLinkVisible)
        assertFalse(result.isCreateVisible)
        verify {
            contactSectionedListMapper.map(
                contacts = CONTACTS,
                suggestions = any(),
                directories = any(),
                selectedKeys = setOf(CONTACT_1.key, CONTACT_2.key),
                showFavorites = true,
                showLetters = any(),
            )
        }
    }

    @Test
    fun map_withOneSelected_cannotLink() {
        val result = map(state = HomeState(selectedKeys = setOf(CONTACT_1.key)))

        assertEquals("1 selected", result.selectionTitle)
        assertTrue(result.isSelecting)
        assertFalse(result.isLinkVisible)
    }

    @Test
    fun map_withEveryContactSelected_cannotSelectAll() {
        val result = map(state = HomeState(selectedKeys = CONTACTS.map { it.key }.toSet()))

        assertEquals("3 selected", result.selectionTitle)
        assertFalse(result.isSelectAllVisible)
        assertTrue(result.isLinkVisible)
    }

    @Test
    fun map_withSelectedKeysNotInTheList_ignoresThem() {
        val result = map(state = HomeState(selectedKeys = setOf(ContactItemKey.Local(99L))))

        assertNull(result.selectionTitle)
        assertFalse(result.isSelecting)
        assertTrue(result.isCreateVisible)
        verify {
            contactSectionedListMapper.map(
                contacts = CONTACTS,
                suggestions = any(),
                directories = any(),
                selectedKeys = emptySet(),
                showFavorites = true,
                showLetters = any(),
            )
        }
    }

    @Test
    fun map_withPartialStaleSelection_countsOnlyTheListedContacts() {
        val result = map(
            state = HomeState(selectedKeys = setOf(CONTACT_1.key, ContactItemKey.Local(99L))),
        )

        assertEquals("1 selected", result.selectionTitle)
        assertFalse(result.isLinkVisible)
    }

    // Create & import

    @Test
    fun map_whenContactsCannotBeCreated_hidesCreate() {
        assertFalse(map(canCreateContact = false).isCreateVisible)
    }

    @Test
    fun map_withoutContactsOrFilters_showsImport() {
        assertTrue(map(contacts = emptyList()).isImportVisible)
    }

    @Test
    fun map_withoutContactsButWithFilters_hidesImport() {
        val result = map(
            state = HomeState(activeFilters = setOf(HomeContactsFilter.EMAIL_CONTACTS)),
            contacts = emptyList(),
        )

        assertFalse(result.isImportVisible)
    }

    @Test
    fun map_withContacts_hidesImport() {
        assertFalse(map().isImportVisible)
    }

    // Delete confirmation

    @Test
    fun map_whenDeleteConfirmationIsForTheSelection_hasTheMessage() {
        val result = map(
            state = HomeState(
                selectedKeys = setOf(CONTACT_1.key),
                deleteConfirmationKeys = setOf(CONTACT_1.key),
            ),
        )

        assertEquals("Delete selected contacts?", result.deleteConfirmationMessage)
    }

    @Test
    fun map_withoutDeleteConfirmation_hasNoMessage() {
        val result = map(state = HomeState(selectedKeys = setOf(CONTACT_1.key)))

        assertNull(result.deleteConfirmationMessage)
    }

    @Test
    fun map_whenDeleteConfirmationIsForAnotherSelection_hasNoMessage() {
        val result = map(
            state = HomeState(
                selectedKeys = setOf(CONTACT_2.key),
                deleteConfirmationKeys = setOf(CONTACT_1.key),
            ),
        )

        assertNull(result.deleteConfirmationMessage)
    }

    @Test
    fun map_whenAConfirmedContactIsRemoved_hasNoMessage() {
        val confirmedKeys = setOf(CONTACT_1.key, CONTACT_2.key)

        val result = map(
            state = HomeState(selectedKeys = confirmedKeys, deleteConfirmationKeys = confirmedKeys),
            contacts = listOf(CONTACT_2, CONTACT_3),
        )

        assertNull(result.deleteConfirmationMessage)
    }

    @Test
    fun map_whenAllConfirmedContactsAreRemoved_hasNoMessage() {
        val confirmedKeys = setOf(CONTACT_1.key)

        val result = map(
            state = HomeState(selectedKeys = confirmedKeys, deleteConfirmationKeys = confirmedKeys),
            contacts = listOf(CONTACT_2, CONTACT_3),
        )

        assertNull(result.deleteConfirmationMessage)
    }

    // Sync

    @Test
    fun map_whenGlobalSyncIsOff_hasTheAutoSyncMessage() {
        val result = map(sync = HomeSyncState(syncOff = SyncOff.Global))

        assertEquals("Auto-sync is off. Tap to turn on.", result.syncOffMessage)
    }

    @Test
    fun map_whenAccountSyncIsOff_hasTheAccountSyncMessage() {
        val result = map(sync = HomeSyncState(syncOff = SyncOff.Account(ACCOUNT_1.account)))

        assertEquals("Account sync is off. Tap to turn on.", result.syncOffMessage)
    }

    @Test
    fun map_whenSyncIsOffWhileSelecting_hasNoSyncMessage() {
        val result = map(
            state = HomeState(selectedKeys = setOf(CONTACT_1.key)),
            sync = HomeSyncState(syncOff = SyncOff.Global),
        )

        assertNull(result.syncOffMessage)
    }

    @Test
    fun map_passesTheSyncFlags() {
        val result = map(
            sync = HomeSyncState(
                isRefreshing = true,
                canRefresh = true,
                isEnableSyncConfirmationVisible = true,
            ),
        )

        assertTrue(result.isRefreshing)
        assertTrue(result.isRefreshEnabled)
        assertTrue(result.isEnableSyncConfirmationVisible)
    }

    @Test
    fun map_whenRefreshIsNotPossible_disablesRefresh() {
        assertFalse(map(sync = HomeSyncState(canRefresh = false)).isRefreshEnabled)
    }

    @Test
    fun map_whileSelecting_disablesRefresh() {
        val result = map(
            state = HomeState(selectedKeys = setOf(CONTACT_1.key)),
            sync = HomeSyncState(canRefresh = true),
        )

        assertFalse(result.isRefreshEnabled)
    }

    @Suppress("LongParameterList")
    private fun map(
        state: HomeState = HomeState(),
        accountFilter: ContactsAccountFilter = ContactsAccountFilter.All,
        contacts: List<ContactItem> = CONTACTS,
        accounts: List<AccountDisplayModel> = ACCOUNTS,
        canCreateContact: Boolean = true,
        sync: HomeSyncState = HomeSyncState(),
    ): HomeUiState.Content {
        return subject.map(
            state = state,
            accountFilter = accountFilter,
            content = HomeContentState.Ready(
                contacts = contacts,
                accounts = accounts,
                canCreateContact = canCreateContact,
            ),
            sync = sync,
        ) as HomeUiState.Content
    }

    private companion object {
        val CONTACT_1 = ContactItemFactory.build(key = ContactItemKey.Local(1L))
        val CONTACT_2 = ContactItemFactory.build(key = ContactItemKey.Local(2L))
        val CONTACT_3 = ContactItemFactory.build(key = ContactItemKey.Local(3L))
        val CONTACTS = listOf(CONTACT_1, CONTACT_2, CONTACT_3)

        val ACCOUNT_1 = AccountDisplayModelFactory.build(name = "one", type = "com.example")
        val ACCOUNT_2 = AccountDisplayModelFactory.build(name = "two", type = "com.example")
        val ACCOUNTS = listOf(ACCOUNT_1, ACCOUNT_2)

        val SECTIONED_LIST: ContactSectionedList = persistentMapOf()
    }
}
