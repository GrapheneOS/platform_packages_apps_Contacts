package com.android.contacts.domain.vcard.usecase

import android.net.Uri
import app.cash.turbine.test
import com.android.contacts.R
import com.android.contacts.data.rawcontacts.repository.RawContactsRepository
import com.android.contacts.domain.accounts.mapper.AccountModelMapperImpl
import com.android.contacts.domain.vcard.model.ImportNfcVCardResult as Result
import com.android.contacts.domain.vcard.model.ImportVCardError as Error
import com.android.contacts.domain.vcard.model.VCardDetails
import com.android.contacts.domain.vcard.model.VCardVersion
import com.android.contacts.tests.factory.AccountModelFactory
import com.android.contacts.tests.targetContext
import com.android.contacts.vcard.ImportRequest
import com.android.contacts.vcard.VCardImportExportListener
import com.android.contacts.vcard.VCardService
import com.android.vcard.VCardConfig
import com.android.vcard.exception.VCardException
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ImportNfcVCardsTest {

    private val rawContactsRepository = mockk<RawContactsRepository>()
    private val parseVCardDetails = mockk<ParseVCardDetails>()
    private val vCardService = mockk<VCardService>()
    private val vCardServiceRunner = mockk<VCardServiceRunner> {
        every { this@mockk.invoke() } returns flowOf(vCardService)
    }
    private val accountModelMapper = AccountModelMapperImpl()

    private val account = AccountModelFactory.build(type = "com.example")
    private val data = "BEGIN:VCARD".toByteArray()
    private val details = VCardDetails(
        estimatedType = VCardConfig.VCARD_TYPE_V21_GENERIC,
        estimatedCharset = "UTF-8",
        version = VCardVersion.V21,
        entryCount = 1,
    )

    @Before
    fun setUp() {
        coEvery { parseVCardDetails.invoke(any<ByteArray>()) } returns details
    }

    @Test
    fun whenParsingSucceeds_sendsTheRequestToTheService() {
        runTest {
            val requests = slot<List<ImportRequest>>()
            every { vCardService.handleImportRequest(capture(requests), any()) } answers {
                secondArg<VCardImportExportListener>()
                    .onImportFinished(firstArg<List<ImportRequest>>().first(), 0, null)
            }

            buildSubject()(account, data).test {
                assertEquals(Result.Imported(null), awaitItem())
                awaitComplete()
            }

            val request = requests.captured.single()
            assertEquals(accountModelMapper.map(account).accountOrNull, request.account)
            assertSame(data, request.data)
            assertNull(request.uri)
            assertEquals(targetContext.getString(R.string.nfc_vcard_file_name), request.displayName)
            assertEquals(details.estimatedType, request.estimatedVCardType)
            assertEquals(details.estimatedCharset, request.estimatedCharset)
            assertEquals(details.version.value, request.vcardVersion)
            assertEquals(details.entryCount, request.entryCount)
        }
    }

    @Test
    fun whenImportFinishesWithARawContact_emitsItsContactLookupUri() =
        runTest {
            val rawContactUri = Uri.parse("content://com.android.contacts/raw_contacts/1")
            val contactLookupUri = Uri.parse("content://com.android.contacts/contacts/lookup/k/1")
            coEvery { rawContactsRepository.getContactLookupUri(rawContactUri) } returns
                contactLookupUri
            mockImportCallback { listener, request ->
                listener.onImportFinished(request, 0, rawContactUri)
            }

            buildSubject()(account, data).test {
                assertEquals(Result.Imported(contactLookupUri), awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun whenServiceRejectsTheRequest_emitsRejected() =
        runTest {
            mockImportCallback { listener, request -> listener.onImportFailed(request) }

            buildSubject()(account, data).test {
                assertEquals(Result.Failed(Error.Rejected), awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun whenImportIsCanceled_emitsCanceled() =
        runTest {
            mockImportCallback { listener, request -> listener.onImportCanceled(request, 0) }

            buildSubject()(account, data).test {
                assertEquals(Result.Canceled, awaitItem())
                awaitComplete()
            }
        }

    @Test
    fun whenServiceNeverReportsBack_emitsUnknownAfterTheTimeoutAndCancelsTheJob() =
        runTest {
            val jobId = 7
            mockImportCallback { listener, request ->
                listener.onImportProcessed(request, jobId, 0)
            }
            every { vCardService.handleCancelRequest(any(), any()) } just Runs

            buildSubject()(account, data).test {
                assertEquals(Result.Failed(Error.Unknown), awaitItem())
                awaitComplete()
            }

            verify { vCardService.handleCancelRequest(match { it.jobId == jobId }, null) }
        }

    @Test
    fun whenThereAreNoEntries_emitsNotSupportedAndDoesNotStartTheService() =
        runTest {
            coEvery { parseVCardDetails.invoke(any<ByteArray>()) } returns
                details.copy(entryCount = 0)

            buildSubject()(account, data).test {
                assertEquals(Result.Failed(Error.NotSupported), awaitItem())
                awaitComplete()
            }

            verify(exactly = 0) { vCardServiceRunner() }
        }

    @Test
    fun whenParsingFails_emitsNotSupportedAndDoesNotStartTheService() =
        runTest {
            coEvery { parseVCardDetails.invoke(any<ByteArray>()) } throws VCardException("")

            buildSubject()(account, data).test {
                assertEquals(Result.Failed(Error.NotSupported), awaitItem())
                awaitComplete()
            }

            verify(exactly = 0) { vCardServiceRunner() }
        }

    @Test
    fun whenReadingFails_emitsIo() =
        runTest {
            coEvery { parseVCardDetails.invoke(any<ByteArray>()) } throws IOException()

            buildSubject()(account, data).test {
                assertEquals(Result.Failed(Error.Io), awaitItem())
                awaitComplete()
            }
        }

    private fun mockImportCallback(
        callback: (VCardImportExportListener, ImportRequest) -> Unit,
    ) {
        every { vCardService.handleImportRequest(any(), any()) } answers {
            callback(secondArg(), firstArg<List<ImportRequest>>().first())
        }
    }

    private fun TestScope.buildSubject() = ImportNfcVCardsImpl(
        context = targetContext,
        parseVCardDetails = parseVCardDetails,
        accountModelMapper = accountModelMapper,
        rawContactsRepository = rawContactsRepository,
        vCardServiceRunner = vCardServiceRunner,
        coroutineDispatcher = UnconfinedTestDispatcher(testScheduler),
    )
}
