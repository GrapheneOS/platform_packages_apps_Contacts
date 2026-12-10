package com.android.contacts.ui.editor.contact.screen.mapper

import android.accounts.Account
import android.content.Intent
import android.provider.ContactsContract.Intents
import com.android.contacts.activities.ContactEditorActivity as LegacyContactEditorActivity
import com.android.contacts.domain.accounts.mapper.AccountModelMapper
import com.android.contacts.domain.accounts.model.AccountModel
import com.android.contacts.editor.ContactEditorFragment
import com.android.contacts.model.account.AccountWithDataSet
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorArguments
import com.android.contacts.ui.editor.contact.screen.model.ContactEditorMode
import javax.inject.Inject

internal fun interface ContactEditorArgumentsMapper {
    fun map(intent: Intent): ContactEditorArguments?
}

internal class ContactEditorArgumentsMapperImpl @Inject constructor(
    private val accountModelMapper: AccountModelMapper,
) : ContactEditorArgumentsMapper {

    override fun map(intent: Intent): ContactEditorArguments? {
        val mode = intent.toContactEditorMode() ?: return null

        return ContactEditorArguments(
            mode = mode,
            account = intent.getAccount(),
            addToDefaultDirectory =
                intent.hasExtra(ContactEditorFragment.INTENT_EXTRA_ADD_TO_DEFAULT_DIRECTORY),
            isNewLocalProfile = intent.getBooleanExtra(
                ContactEditorFragment.INTENT_EXTRA_NEW_LOCAL_PROFILE,
                false,
            ),
            disableDeleteMenuOption = intent.getBooleanExtra(
                ContactEditorFragment.INTENT_EXTRA_DISABLE_DELETE_MENU_OPTION,
                false,
            ),
            finishOnSaveCompleted = intent.getBooleanExtra(
                LegacyContactEditorActivity.INTENT_KEY_FINISH_ACTIVITY_ON_SAVE_COMPLETED,
                false,
            ),
            prefillExtras = intent.extras?.deepCopy(),
        )
    }

    private fun Intent.toContactEditorMode(): ContactEditorMode? {
        return when (action) {
            Intent.ACTION_EDIT -> toEditMode()
            else -> ContactEditorMode.Insert
        }
    }

    private fun Intent.toEditMode(): ContactEditorMode.Edit? {
        val lookupUri = data ?: return null
        val rawContactId = getLongExtra(
            ContactEditorFragment.INTENT_EXTRA_RAW_CONTACT_ID_TO_DISPLAY_ALONE,
            -1L,
        )

        return when {
            rawContactId > 0 -> ContactEditorMode.EditRawContact(lookupUri, rawContactId)
            else -> ContactEditorMode.AddRawContactToContact(lookupUri)
        }
    }

    private fun Intent.getAccount(): AccountModel? {
        val accountWithDataSet = getInsertAccount()
            ?: getParcelableExtra(
                LegacyContactEditorActivity.EXTRA_ACCOUNT_WITH_DATA_SET,
                AccountWithDataSet::class.java,
            )
        return accountWithDataSet?.let(accountModelMapper::map)
    }

    private fun Intent.getInsertAccount(): AccountWithDataSet? {
        val account = getParcelableExtra(Intents.Insert.EXTRA_ACCOUNT, Account::class.java)
            ?: return null
        val dataSet = getStringExtra(Intents.Insert.EXTRA_DATA_SET)
        return AccountWithDataSet(account.name, account.type, dataSet)
    }
}
