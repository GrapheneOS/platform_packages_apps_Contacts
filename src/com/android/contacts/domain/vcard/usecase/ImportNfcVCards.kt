package com.android.contacts.domain.vcard.usecase

import android.app.Notification
import android.content.Context
import android.net.Uri
import android.util.Log
import com.android.contacts.R
import com.android.contacts.data.rawcontacts.repository.RawContactsRepository
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.domain.accounts.mapper.AccountModelMapper
import com.android.contacts.domain.accounts.model.AccountModel
import com.android.contacts.domain.vcard.model.ImportNfcVCardResult as Result
import com.android.contacts.domain.vcard.model.ImportVCardError as Error
import com.android.contacts.vcard.CancelRequest
import com.android.contacts.vcard.ExportRequest
import com.android.contacts.vcard.ImportRequest
import com.android.contacts.vcard.VCardImportExportListener
import com.android.vcard.VCardEntry
import com.android.vcard.exception.VCardException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

internal fun interface ImportNfcVCards {
    operator fun invoke(account: AccountModel, data: ByteArray): Flow<Result>
}

internal class ImportNfcVCardsImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val parseVCardDetails: ParseVCardDetails,
    private val accountModelMapper: AccountModelMapper,
    private val rawContactsRepository: RawContactsRepository,
    private val vCardServiceRunner: VCardServiceRunner,
    @param:IoDispatcher private val coroutineDispatcher: CoroutineDispatcher,
) : ImportNfcVCards {

    override fun invoke(
        account: AccountModel,
        data: ByteArray,
    ): Flow<Result> {
        return callbackFlow {
            val request = buildRequest(account, data) ?: run {
                send(Result.Failed(Error.NotSupported))
                close()
                return@callbackFlow
            }
            val listener = Listener(this)
            val service = vCardServiceRunner().first()
            service.handleImportRequest(listOf(request), listener)

            // Sometimes the VCardService import fails without calling the listener
            val timeoutJob = launch {
                delay(TIMEOUT)
                Log.w(TAG, "Timed out waiting for the vCard import")
                trySend(Result.Failed(Error.Unknown))
                close()
            }

            awaitClose {
                timeoutJob.cancel()
                val jobId = listener.jobId
                if (!listener.isFinished && jobId != null) {
                    service.handleCancelRequest(CancelRequest(jobId, request.displayName), null)
                }
            }
        }
            .catch {
                when (it) {
                    is CancellationException -> {
                        throw it
                    }
                    is VCardException -> {
                        emit(Result.Failed(Error.NotSupported))
                    }
                    is IOException -> {
                        emit(Result.Failed(Error.Io))
                    }
                    is OutOfMemoryError -> {
                        System.gc()
                        emit(Result.Failed(Error.OutOfMemory))
                    }
                    else -> {
                        emit(Result.Failed(Error.Unknown))
                    }
                }
                Log.w(TAG, "Error importing NFC vCard", it)
            }
            .flowOn(coroutineDispatcher)
    }

    private suspend fun buildRequest(
        account: AccountModel,
        data: ByteArray,
    ): ImportRequest? {
        val details = parseVCardDetails(data)
        if (details == null || details.entryCount == 0) return null
        return ImportRequest(
            accountModelMapper.map(account),
            data,
            null,
            context.getString(R.string.nfc_vcard_file_name),
            details.estimatedType,
            details.estimatedCharset,
            details.version.value,
            details.entryCount,
        )
    }

    private inner class Listener(
        private val scope: ProducerScope<Result>,
    ) : VCardImportExportListener {

        @Volatile
        var jobId: Int? = null

        @Volatile
        var isFinished = false

        override fun onImportFinished(
            request: ImportRequest,
            jobId: Int,
            uri: Uri?,
        ) {
            isFinished = true
            scope.launch {
                val contactLookupUri = uri?.let { rawContactsRepository.getContactLookupUri(it) }
                finish(Result.Imported(contactLookupUri))
            }
        }

        override fun onImportFailed(request: ImportRequest) {
            finish(Result.Failed(Error.Rejected))
        }

        override fun onImportCanceled(
            request: ImportRequest,
            jobId: Int,
        ) {
            finish(Result.Canceled)
        }

        private fun finish(result: Result) {
            isFinished = true
            scope.trySend(result)
            scope.close()
        }

        override fun onImportProcessed(
            request: ImportRequest,
            jobId: Int,
            sequence: Int,
        ): Notification? {
            this.jobId = jobId
            return null
        }

        override fun onImportParsed(
            request: ImportRequest,
            jobId: Int,
            entry: VCardEntry,
            currentCount: Int,
            totalCount: Int,
        ): Notification? = null

        override fun onExportProcessed(
            request: ExportRequest,
            jobId: Int,
        ): Notification? = null

        override fun onExportFailed(request: ExportRequest) = Unit

        override fun onCancelRequest(
            request: CancelRequest,
            type: Int,
        ) = Unit
    }

    private companion object {
        const val TAG = "ImportNfcVCard"
        val TIMEOUT = 30.seconds
    }
}
