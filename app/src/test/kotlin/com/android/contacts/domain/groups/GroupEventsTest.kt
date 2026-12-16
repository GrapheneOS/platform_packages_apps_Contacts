package com.android.contacts.domain.groups

import android.os.Bundle
import app.cash.turbine.test
import com.android.contacts.domain.groups.model.GroupDeletion
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class GroupEventsTest {

    private val timeSource = TestTimeSource()
    private val subject = GroupEvents(timeSource)

    @Test
    fun notifyDeleted_deliversTheDeletionToTheCollector() = runTest {
        val deletion = groupDeletion()

        subject.deleted.test {
            subject.notifyDeleted(deletion)

            assertEquals(deletion, awaitItem())
        }
    }

    @Test
    fun notifyDeleted_withoutCollector_buffersTheDeletionsInOrder() = runTest {
        val first = groupDeletion()
        val second = groupDeletion()

        subject.notifyDeleted(first)
        subject.notifyDeleted(second)

        subject.deleted.test {
            assertEquals(first, awaitItem())
            assertEquals(second, awaitItem())
        }
    }

    @Test
    fun deleted_deliversEachDeletionOnlyOnce() = runTest {
        val deletion = groupDeletion()
        subject.notifyDeleted(deletion)

        subject.deleted.test {
            assertEquals(deletion, awaitItem())
        }
        subject.deleted.test {
            expectNoEvents()
        }
    }

    @Test
    fun deleted_deliversDeletionsUpToTheMaximumAge() = runTest {
        val deletion = groupDeletion()
        subject.notifyDeleted(deletion)

        timeSource += 5.seconds

        subject.deleted.test {
            assertEquals(deletion, awaitItem())
        }
    }

    @Test
    fun deleted_dropsDeletionsOlderThanTheMaximumAge() = runTest {
        subject.notifyDeleted(groupDeletion())

        timeSource += 5.seconds + 1.milliseconds

        subject.deleted.test {
            expectNoEvents()
        }
    }

    @Test
    fun deleted_afterDroppingAStaleDeletion_deliversTheFreshOnes() = runTest {
        subject.notifyDeleted(groupDeletion())
        timeSource += 10.seconds
        val fresh = groupDeletion()
        subject.notifyDeleted(fresh)

        subject.deleted.test {
            assertEquals(fresh, awaitItem())
            expectNoEvents()
        }
    }

    private fun groupDeletion() = GroupDeletion(undoData = Bundle())
}
