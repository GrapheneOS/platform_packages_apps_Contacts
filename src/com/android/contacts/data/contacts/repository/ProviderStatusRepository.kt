package com.android.contacts.data.contacts.repository

import android.provider.ContactsContract.ProviderStatus
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.di.core.MainDispatcher
import com.android.contacts.domain.contacts.model.ContactsProviderStatus
import com.android.contacts.list.ProviderStatusWatcher
import com.android.contacts.list.ProviderStatusWatcher.ProviderStatusListener
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal interface ProviderStatusRepository {
    fun observeStatus(): Flow<ContactsProviderStatus>
}

internal class ProviderStatusRepositoryImpl @Inject constructor(
    private val providerStatusWatcher: ProviderStatusWatcher,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ProviderStatusRepository {

    override fun observeStatus(): Flow<ContactsProviderStatus> {
        return onStatusChanged()
            .map { withContext(ioDispatcher) { currentStatus() } }
            .distinctUntilChanged()
    }

    private fun onStatusChanged(): Flow<Unit> {
        return callbackFlow {
            val listener = ProviderStatusListener { trySend(Unit) }
            providerStatusWatcher.addListener(listener)
            providerStatusWatcher.start()
            trySend(Unit)

            awaitClose {
                providerStatusWatcher.removeListener(listener)
                providerStatusWatcher.stop()
            }
        }
            .buffer(Channel.CONFLATED)
            .flowOn(mainDispatcher)
    }

    private fun currentStatus(): ContactsProviderStatus {
        return when (providerStatusWatcher.providerStatus) {
            ProviderStatus.STATUS_NORMAL -> ContactsProviderStatus.NORMAL
            ProviderStatus.STATUS_EMPTY -> ContactsProviderStatus.EMPTY
            else -> ContactsProviderStatus.BUSY
        }
    }
}
