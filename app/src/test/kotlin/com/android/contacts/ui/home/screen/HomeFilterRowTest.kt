package com.android.contacts.ui.home.screen

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.android.contacts.R
import com.android.contacts.data.accounts.model.AccountModel
import com.android.contacts.tests.factory.AccountDisplayModelFactory
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.home.screen.model.HomeAccountUiState
import com.android.contacts.ui.home.screen.model.HomeAction as Action
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeFilterRowTest {

    private val actions = mutableListOf<Action>()
    private var filtersClickCount = 0

    // Account filter

    @Test
    fun allAccounts_showsAllContactsAndSendsAccountsClick() = runComposeUiTest {
        setContent(accountState = HomeAccountUiState.AllAccounts)

        onNodeWithText(string(R.string.local_search_label)).performClick()

        assertEquals(listOf(Action.Navigation.AccountsClicked), actions)
    }

    @Test
    fun selectableAccount_showsTheAccountNameAndSendsAccountsClick() = runComposeUiTest {
        setContent(
            accountState = HomeAccountUiState.OneAccount(
                account = AccountDisplayModelFactory.build(name = "user@example.com"),
                isSelectable = true,
            ),
        )

        onNodeWithText("user@example.com").assertHasClickAction().performClick()

        assertEquals(listOf(Action.Navigation.AccountsClicked), actions)
    }

    @Test
    fun nonSelectableAccount_showsTheAccountNameWithoutClickAction() = runComposeUiTest {
        setContent(
            accountState = HomeAccountUiState.OneAccount(
                account = AccountDisplayModelFactory.build(name = "user@example.com"),
                isSelectable = false,
            ),
        )

        onNodeWithText("user@example.com").assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun accountWithoutName_showsTheAccountType() = runComposeUiTest {
        setContent(
            accountState = HomeAccountUiState.OneAccount(
                account = AccountDisplayModelFactory.build(name = null, type = "com.example"),
            ),
        )

        onNodeWithText("com.example").assertIsDisplayed()
    }

    @Test
    fun accountWithoutNameOrType_showsTheDeviceLabel() = runComposeUiTest {
        setContent(
            accountState = HomeAccountUiState.OneAccount(
                account = AccountDisplayModelFactory.build(
                    name = null,
                    account = AccountModel.NULL,
                ),
                isSelectable = false,
            ),
        )

        onNodeWithText(string(R.string.account_phone)).assertIsDisplayed()
    }

    @Test
    fun loadingAccounts_showsNoAccount() = runComposeUiTest {
        setContent(accountState = HomeAccountUiState.Loading)

        onNodeWithText(string(R.string.local_search_label)).assertDoesNotExist()
        onNodeWithText(string(R.string.account_phone)).assertDoesNotExist()
        onNodeWithContentDescription(string(R.string.menu_title_groups)).assertIsDisplayed()
    }

    // Groups

    @Test
    fun groupsClick_sendsGroupsClick() = runComposeUiTest {
        setContent()

        onNodeWithContentDescription(string(R.string.menu_title_groups)).performClick()

        assertEquals(listOf(Action.Navigation.GroupsClicked), actions)
    }

    // Filters button

    @Test
    fun withoutActiveFilters_filtersButtonHasThePlainDescription() = runComposeUiTest {
        setContent(activeFilters = persistentSetOf())

        onNodeWithContentDescription(string(R.string.home_filters)).assertIsDisplayed()
    }

    @Test
    fun withActiveFilters_filtersButtonDescribesTheActiveCount() = runComposeUiTest {
        setContent(
            activeFilters = persistentSetOf(
                HomeContactsFilter.PHONE_CONTACTS,
                HomeContactsFilter.EMAIL_CONTACTS,
            ),
        )

        onNodeWithContentDescription(filtersDescription(activeCount = 2)).assertIsDisplayed()
        onNodeWithText("2", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun filtersClick_callsOnFiltersClick() = runComposeUiTest {
        setContent()

        onNodeWithContentDescription(string(R.string.home_filters)).performClick()

        assertEquals(1, filtersClickCount)
        assertTrue(actions.isEmpty())
    }

    // Filter chips

    @Test
    fun whenCollapsed_hidesTheFilterChips() = runComposeUiTest {
        setContent(isFiltersExpanded = false)

        onNodeWithText(string(R.string.home_filter_phone_contacts)).assertDoesNotExist()
        onNodeWithText(string(R.string.home_filter_email_contacts)).assertDoesNotExist()
    }

    @Test
    fun whenExpanded_showsTheFilterChipsReflectingTheActiveFilters() = runComposeUiTest {
        setContent(
            activeFilters = persistentSetOf(HomeContactsFilter.PHONE_CONTACTS),
            isFiltersExpanded = true,
        )

        onNodeWithText(string(R.string.home_filter_phone_contacts)).assertIsSelected()
        onNodeWithText(string(R.string.home_filter_email_contacts)).assertIsNotSelected()
    }

    @Test
    fun phoneChipClick_sendsFilterToggled() = runComposeUiTest {
        setContent(isFiltersExpanded = true)

        onNodeWithText(string(R.string.home_filter_phone_contacts)).performClick()

        assertEquals(listOf(Action.FilterToggled(HomeContactsFilter.PHONE_CONTACTS)), actions)
    }

    @Test
    fun emailChipClick_sendsFilterToggled() = runComposeUiTest {
        setContent(
            activeFilters = persistentSetOf(HomeContactsFilter.EMAIL_CONTACTS),
            isFiltersExpanded = true,
        )

        onNodeWithText(string(R.string.home_filter_email_contacts)).performClick()

        assertEquals(listOf(Action.FilterToggled(HomeContactsFilter.EMAIL_CONTACTS)), actions)
    }

    private fun ComposeUiTest.setContent(
        accountState: HomeAccountUiState = HomeAccountUiState.AllAccounts,
        activeFilters: ImmutableSet<HomeContactsFilter> = persistentSetOf(),
        isFiltersExpanded: Boolean = false,
    ) {
        setContent {
            HomeFilterRow(
                accountState = accountState,
                activeFilters = activeFilters,
                isFiltersExpanded = isFiltersExpanded,
                onFiltersClick = { filtersClickCount++ },
                onAction = { actions += it },
            )
        }
    }

    private fun filtersDescription(activeCount: Int): String {
        return targetContext.resources.getQuantityString(
            R.plurals.home_filters_active,
            activeCount,
            activeCount,
        )
    }

    private fun string(id: Int): String = targetContext.getString(id)
}
