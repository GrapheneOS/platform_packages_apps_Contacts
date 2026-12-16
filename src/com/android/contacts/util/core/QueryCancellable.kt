package com.android.contacts.util.core

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.os.CancellationSignal
import java.util.concurrent.Executor
import kotlinx.coroutines.suspendCancellableCoroutine

@Suppress("LongParameterList")
suspend fun <T> ContentResolver.queryCancellable(
    executor: Executor,
    uri: Uri,
    projection: Array<String>?,
    selection: String? = null,
    selectionArgs: Array<String>? = null,
    sortOrder: String? = null,
    read: (Cursor) -> T,
): T? {
    return suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        executor.execute {
            val result = runCatching {
                query(uri, projection, selection, selectionArgs, sortOrder, signal)
                    ?.use(read)
            }
            // Ignored if the coroutine was already cancelled
            continuation.resumeWith(result)
        }
    }
}
