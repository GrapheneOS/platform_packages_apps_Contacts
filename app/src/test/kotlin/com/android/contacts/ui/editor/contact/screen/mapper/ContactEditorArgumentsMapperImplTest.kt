package com.android.contacts.ui.editor.contact.screen.mapper

import android.accounts.Account
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.Intents
import com.android.contacts.activities.ContactEditorActivity as LegacyContactEditorActivity
import com.android.contacts.domain.accounts.mapper.AccountModelMapperImpl
import com.android.contacts.domain.accounts.model.AccountModel
import com.android.contacts.editor.ContactEditorFragment
import com.android.contacts.model.account.AccountWithDataSet
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class ContactEditorArgumentsMapperImplTest {

    private val mapper = ContactEditorArgumentsMapperImpl(
        accountModelMapper = AccountModelMapperImpl(),
    )

    // Mode

    @Test
    fun map_insertAction_isInsert() {
        val arguments = mapper.map(Intent(Intent.ACTION_INSERT))

        assertEquals(ContactEditorMode.Insert, arguments?.mode)
    }

    @Test
    fun map_noAction_isInsert() {
        val arguments = mapper.map(Intent())

        assertEquals(ContactEditorMode.Insert, arguments?.mode)
    }

    @Test
    fun map_editWithRawContactId_isEditRawContact() {
        val intent = Intent(Intent.ACTION_EDIT, LOOKUP_URI)
            .putExtra(ContactEditorFragment.INTENT_EXTRA_RAW_CONTACT_ID_TO_DISPLAY_ALONE, 42L)

        val arguments = mapper.map(intent)

        assertEquals(ContactEditorMode.EditRawContact(LOOKUP_URI, 42L), arguments?.mode)
    }

    @Test
    fun map_editWithoutRawContactId_isAddRawContactToContact() {
        val arguments = mapper.map(Intent(Intent.ACTION_EDIT, LOOKUP_URI))

        assertEquals(ContactEditorMode.AddRawContactToContact(LOOKUP_URI), arguments?.mode)
    }

    @Test
    fun map_editWithNonPositiveRawContactId_isAddRawContactToContact() {
        val intent = Intent(Intent.ACTION_EDIT, LOOKUP_URI)
            .putExtra(ContactEditorFragment.INTENT_EXTRA_RAW_CONTACT_ID_TO_DISPLAY_ALONE, 0L)

        val arguments = mapper.map(intent)

        assertEquals(ContactEditorMode.AddRawContactToContact(LOOKUP_URI), arguments?.mode)
    }

    @Test
    fun map_editWithoutUri_returnsNull() {
        assertNull(mapper.map(Intent(Intent.ACTION_EDIT)))
    }

    // Account

    @Test
    fun map_withoutAccount_hasNoAccount() {
        assertNull(mapper.map(Intent(Intent.ACTION_INSERT))?.account)
    }

    @Test
    fun map_insertAccountExtra_mapsAccountWithDataSet() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(Intents.Insert.EXTRA_ACCOUNT, Account(ACCOUNT_NAME, ACCOUNT_TYPE))
            .putExtra(Intents.Insert.EXTRA_DATA_SET, DATA_SET)

        val arguments = mapper.map(intent)

        assertEquals(AccountModel(ACCOUNT_NAME, ACCOUNT_TYPE, DATA_SET), arguments?.account)
    }

    @Test
    fun map_insertAccountExtraWithoutDataSet_mapsAccountWithoutDataSet() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(Intents.Insert.EXTRA_ACCOUNT, Account(ACCOUNT_NAME, ACCOUNT_TYPE))

        val arguments = mapper.map(intent)

        assertEquals(AccountModel(ACCOUNT_NAME, ACCOUNT_TYPE, null), arguments?.account)
    }

    @Test
    fun map_accountWithDataSetExtra_mapsAccount() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(
                LegacyContactEditorActivity.EXTRA_ACCOUNT_WITH_DATA_SET,
                AccountWithDataSet(ACCOUNT_NAME, ACCOUNT_TYPE, DATA_SET),
            )

        val arguments = mapper.map(intent)

        assertEquals(AccountModel(ACCOUNT_NAME, ACCOUNT_TYPE, DATA_SET), arguments?.account)
    }

    @Test
    fun map_bothAccountExtras_prefersInsertAccount() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(Intents.Insert.EXTRA_ACCOUNT, Account(ACCOUNT_NAME, ACCOUNT_TYPE))
            .putExtra(
                LegacyContactEditorActivity.EXTRA_ACCOUNT_WITH_DATA_SET,
                AccountWithDataSet("other", "other.type", null),
            )

        val arguments = mapper.map(intent)

        assertEquals(AccountModel(ACCOUNT_NAME, ACCOUNT_TYPE, null), arguments?.account)
    }

    // Flags

    @Test
    fun map_withoutExtras_flagsAreFalse() {
        val arguments = requireNotNull(mapper.map(Intent(Intent.ACTION_INSERT)))

        assertFalse(arguments.addToDefaultDirectory)
        assertFalse(arguments.isNewLocalProfile)
        assertFalse(arguments.disableDeleteMenuOption)
        assertFalse(arguments.finishOnSaveCompleted)
    }

    @Test
    fun map_withExtras_flagsAreTrue() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(ContactEditorFragment.INTENT_EXTRA_ADD_TO_DEFAULT_DIRECTORY, "")
            .putExtra(ContactEditorFragment.INTENT_EXTRA_NEW_LOCAL_PROFILE, true)
            .putExtra(ContactEditorFragment.INTENT_EXTRA_DISABLE_DELETE_MENU_OPTION, true)
            .putExtra(
                LegacyContactEditorActivity.INTENT_KEY_FINISH_ACTIVITY_ON_SAVE_COMPLETED,
                true
            )

        val arguments = requireNotNull(mapper.map(intent))

        assertTrue(arguments.addToDefaultDirectory)
        assertTrue(arguments.isNewLocalProfile)
        assertTrue(arguments.disableDeleteMenuOption)
        assertTrue(arguments.finishOnSaveCompleted)
    }

    // Prefill extras

    @Test
    fun map_withoutExtras_hasNoPrefillExtras() {
        assertNull(mapper.map(Intent(Intent.ACTION_INSERT))?.prefillExtras)
    }

    @Test
    fun map_withInsertData_keepsItInPrefillExtras() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(Intents.Insert.NAME, "Jane Doe")
            .putExtra(Intents.Insert.PHONE, "4155551212")

        val prefillExtras = mapper.map(intent)?.prefillExtras

        assertEquals("Jane Doe", prefillExtras?.getString(Intents.Insert.NAME))
        assertEquals("4155551212", prefillExtras?.getString(Intents.Insert.PHONE))
    }

    @Test
    fun map_prefillExtras_isACopyOfTheIntentExtras() {
        val intent = Intent(Intent.ACTION_INSERT)
            .putExtra(Intents.Insert.NAME, "Jane Doe")

        val prefillExtras = mapper.map(intent)?.prefillExtras
        intent.putExtra(Intents.Insert.NAME, "Changed")

        assertEquals("Jane Doe", prefillExtras?.getString(Intents.Insert.NAME))
    }

    private companion object {
        val LOOKUP_URI: Uri = Uri.parse("content://com.android.contacts/contacts/lookup/key/7")
        const val ACCOUNT_NAME = "jane@example.com"
        const val ACCOUNT_TYPE = "com.example"
        const val DATA_SET = "plus"
    }
}
