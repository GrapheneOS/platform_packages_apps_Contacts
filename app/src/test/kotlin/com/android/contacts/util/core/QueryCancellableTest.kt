package com.android.contacts.util.core

import android.content.ContentResolver
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import com.android.contacts.data.tests.givenQueryResult
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QueryCancellableTest {

    private val contentResolver = mockk<ContentResolver>(relaxed = true)
    private val inlineExecutor = Executor(Runnable::run)
    private val backgroundExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    @After
    fun tearDown() {
        backgroundExecutor.shutdownNow()
    }

    @Test
    fun queryCancellable_whenQueryFails_rethrows() = runTest {
        val error = IllegalStateException("provider failed")
        contentResolver.givenQueryResult { throw error }

        try {
            contentResolver.queryCancellable(inlineExecutor, URI, PROJECTION) { it.count }
            fail("Expected the query failure to be rethrown")
        } catch (e: IllegalStateException) {
            assertSame(error, e.cause ?: e)
        }
    }

    @Test
    fun queryCancellable_runsQueryOnExecutor() = runTest {
        var queryThread: Thread? = null
        contentResolver.givenQueryResult {
            queryThread = Thread.currentThread()
            null
        }

        contentResolver.queryCancellable(backgroundExecutor, URI, PROJECTION) { it.count }

        assertTrue(queryThread != null && queryThread != Thread.currentThread())
    }

    @Test
    fun queryCancellable_whenCancelledWhileQueryBlocks_completesWithoutWaitingAndCancelsSignal() {
        val blockedQuery = givenBlockingQuery()

        runBlocking {
            val deferred = async(start = CoroutineStart.UNDISPATCHED) {
                contentResolver.queryCancellable(backgroundExecutor, URI, PROJECTION) { it.count }
            }
            blockedQuery.awaitStarted()

            deferred.cancel()

            // The query is still blocked here: cancellation must not wait for it
            withTimeout(TIMEOUT_MILLIS) { deferred.join() }
            assertTrue(deferred.isCancelled)
            assertTrue(blockedQuery.signal.isCanceled)
        }

        blockedQuery.release()
    }

    private fun givenBlockingQuery(): BlockingQuery {
        val blockingQuery = BlockingQuery()
        every {
            contentResolver.query(any(), any(), any(), any(), any(), any<CancellationSignal>())
        } answers {
            blockingQuery.signal = arg(5)
            blockingQuery.started.countDown()
            blockingQuery.released.await()
            blockingQuery.cursor
        }
        return blockingQuery
    }

    private class BlockingQuery {
        val started = CountDownLatch(1)
        val released = CountDownLatch(1)
        val cursor = MatrixCursor(PROJECTION)
        lateinit var signal: CancellationSignal

        fun awaitStarted() {
            assertTrue(started.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS))
        }

        fun release() {
            released.countDown()
        }
    }

    private companion object {
        val URI: Uri = Uri.parse("content://test/contacts")
        val PROJECTION = arrayOf("name")
        const val TIMEOUT_MILLIS = 5_000L
    }
}
