package com.android.contacts.domain.accounts.usecase

import com.android.contacts.preference.ContactsPreferences
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.util.DeviceLocalAccountTypeFactory
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class CanCreateContactInAccountTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val contactsPreferences = mockk<ContactsPreferences>()
    private val deviceLocalAccountTypeFactory = mockk<DeviceLocalAccountTypeFactory>()

    private val subject: CanCreateContactInAccount = CanCreateContactInAccountImpl(
        contactsPreferences = contactsPreferences,
        deviceLocalAccountTypeFactory = deviceLocalAccountTypeFactory,
        ioDispatcher = dispatcher,
    )

    @Test
    fun nonLocalAccount_returnsTrueWithoutCheckingPreferences() = runTest(dispatcher) {
        every {
            deviceLocalAccountTypeFactory.classifyAccount(CLOUD_TYPE)
        } returns DeviceLocalAccountTypeFactory.TYPE_OTHER

        assertTrue(subject(AccountModelFactory.build(type = CLOUD_TYPE)))
        verify(exactly = 0) { contactsPreferences.canInsertIntoLocalAccounts() }
    }

    @Test
    fun deviceAccount_whenLocalInsertsAllowed_returnsTrue() = runTest(dispatcher) {
        every {
            deviceLocalAccountTypeFactory.classifyAccount(LOCAL_TYPE)
        } returns DeviceLocalAccountTypeFactory.TYPE_DEVICE
        every { contactsPreferences.canInsertIntoLocalAccounts() } returns true

        assertTrue(subject(AccountModelFactory.build(type = LOCAL_TYPE)))
    }

    @Test
    fun deviceAccount_whenLocalInsertsNotAllowed_returnsFalse() = runTest(dispatcher) {
        every {
            deviceLocalAccountTypeFactory.classifyAccount(LOCAL_TYPE)
        } returns DeviceLocalAccountTypeFactory.TYPE_DEVICE
        every { contactsPreferences.canInsertIntoLocalAccounts() } returns false

        assertFalse(subject(AccountModelFactory.build(type = LOCAL_TYPE)))
    }

    @Test
    fun simAccount_whenLocalInsertsNotAllowed_returnsFalse() = runTest(dispatcher) {
        every {
            deviceLocalAccountTypeFactory.classifyAccount(LOCAL_TYPE)
        } returns DeviceLocalAccountTypeFactory.TYPE_SIM
        every { contactsPreferences.canInsertIntoLocalAccounts() } returns false

        assertFalse(subject(AccountModelFactory.build(type = LOCAL_TYPE)))
    }

    @Test
    fun nullAccountType_isClassifiedByTheFactory() = runTest(dispatcher) {
        every {
            deviceLocalAccountTypeFactory.classifyAccount(null)
        } returns DeviceLocalAccountTypeFactory.TYPE_DEVICE
        every { contactsPreferences.canInsertIntoLocalAccounts() } returns false

        assertFalse(subject(AccountModelFactory.build(name = null, type = null)))
    }

    private companion object {
        const val CLOUD_TYPE = "com.example.cloud"
        const val LOCAL_TYPE = "com.example.local"
    }
}
