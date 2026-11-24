package com.android.contacts.data.contacts.repository

import android.provider.ContactsContract.ProviderStatus
import app.cash.turbine.test
import com.android.contacts.domain.contacts.model.ContactsProviderStatus
import com.android.contacts.list.ProviderStatusWatcher
import com.android.contacts.list.ProviderStatusWatcher.ProviderStatusListener
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ProviderStatusRepositoryTest {

    private val providerStatusWatcher = mockk<ProviderStatusWatcher>(relaxed = true)

    private val subject = ProviderStatusRepositoryImpl(
        providerStatusWatcher = providerStatusWatcher,
        ioDispatcher = UnconfinedTestDispatcher(),
        mainDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun observeStatus_whenStatusIsNormal_emitsNormal() = runTest {
        givenProviderStatus(ProviderStatus.STATUS_NORMAL)

        assertEquals(ContactsProviderStatus.NORMAL, subject.observeStatus().first())
    }

    @Test
    fun observeStatus_whenStatusIsEmpty_emitsEmpty() = runTest {
        givenProviderStatus(ProviderStatus.STATUS_EMPTY)

        assertEquals(ContactsProviderStatus.EMPTY, subject.observeStatus().first())
    }

    @Test
    fun observeStatus_whenStatusIsBusy_emitsBusy() = runTest {
        givenProviderStatus(ProviderStatus.STATUS_BUSY)

        assertEquals(ContactsProviderStatus.BUSY, subject.observeStatus().first())
    }

    @Test
    fun observeStatus_whenStatusIsUnknown_emitsBusy() = runTest {
        givenProviderStatus(UNKNOWN_STATUS)

        assertEquals(ContactsProviderStatus.BUSY, subject.observeStatus().first())
    }

    @Test
    fun observeStatus_registersListenerAndStartsWatcher() = runTest {
        givenProviderStatus(ProviderStatus.STATUS_NORMAL)

        subject.observeStatus().first()

        verifyOrder {
            providerStatusWatcher.addListener(any())
            providerStatusWatcher.start()
        }
    }

    @Test
    fun observeStatus_whenStatusChanges_emitsNewStatus() = runTest {
        val listenerSlot = givenListener()
        givenProviderStatus(ProviderStatus.STATUS_BUSY)

        subject.observeStatus().test {
            assertEquals(ContactsProviderStatus.BUSY, awaitItem())

            givenProviderStatus(ProviderStatus.STATUS_NORMAL)
            listenerSlot.captured.onProviderStatusChange()

            assertEquals(ContactsProviderStatus.NORMAL, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeStatus_whenStatusIsUnchanged_doesNotEmitAgain() = runTest {
        val listenerSlot = givenListener()
        givenProviderStatus(ProviderStatus.STATUS_NORMAL)

        subject.observeStatus().test {
            assertEquals(ContactsProviderStatus.NORMAL, awaitItem())

            listenerSlot.captured.onProviderStatusChange()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeStatus_whenCollectionStops_removesListenerAndStopsWatcher() = runTest {
        val listenerSlot = givenListener()
        givenProviderStatus(ProviderStatus.STATUS_NORMAL)

        subject.observeStatus().test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }

        verify {
            providerStatusWatcher.removeListener(listenerSlot.captured)
            providerStatusWatcher.stop()
        }
    }

    private fun givenProviderStatus(status: Int) {
        every { providerStatusWatcher.providerStatus } returns status
    }

    private fun givenListener() = slot<ProviderStatusListener>().also { listenerSlot ->
        every { providerStatusWatcher.addListener(capture(listenerSlot)) } returns Unit
    }

    private companion object {
        const val UNKNOWN_STATUS = 42
    }
}
