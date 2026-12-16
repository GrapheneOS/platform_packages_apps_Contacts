package com.android.contacts.ui.home.screen.delegate

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.android.contacts.data.groups.repository.GroupsRepository
import com.android.contacts.domain.groups.GroupEvents
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.model.HomeAction
import com.android.contacts.ui.home.screen.model.HomeEffect
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
internal class HomeGroupEventsDelegateTest {

    private val groupEvents = mockk<GroupEvents>()
    private val deletions = Channel<GroupDeletion>(Channel.BUFFERED)
    private val groupsRepository = mockk<GroupsRepository>()
    private val holder = HomeStateHolder(SavedStateHandle())
    private val isScreenStarted = MutableStateFlow(false)

    private val subject = HomeGroupEventsDelegateImpl(
        groupEvents = groupEvents,
        groupsRepository = groupsRepository,
        holder = holder,
    )

    @Before
    fun setUp() {
        every { groupEvents.deleted } returns deletions.receiveAsFlow()
        coEvery { groupsRepository.restoreGroup(any()) } returns true
    }

    // Group deleted

    @Test
    fun whenAGroupIsDeletedWhileStarted_showsTheGroupDeletedMessage() = runTest {
        bindSubject()
        isScreenStarted.value = true
        runCurrent()

        holder.effects.test {
            deletions.trySend(GROUP_DELETION)
            runCurrent()

            assertEquals(HomeEffect.ShowGroupDeleted(GROUP_DELETION), awaitItem())
        }
    }

    @Test
    fun whenAGroupIsDeletedBeforeTheScreenStarts_showsTheMessageOnceStarted() = runTest {
        bindSubject()

        holder.effects.test {
            deletions.trySend(GROUP_DELETION)
            runCurrent()
            expectNoEvents()

            isScreenStarted.value = true
            runCurrent()

            assertEquals(HomeEffect.ShowGroupDeleted(GROUP_DELETION), awaitItem())
        }
    }

    @Test
    fun whenAGroupIsDeletedAfterTheScreenStops_leavesTheDeletionForOthers() = runTest {
        bindSubject()
        isScreenStarted.value = true
        runCurrent()
        isScreenStarted.value = false
        runCurrent()

        holder.effects.test {
            deletions.trySend(GROUP_DELETION)
            runCurrent()

            expectNoEvents()
        }
        assertEquals(GROUP_DELETION, deletions.tryReceive().getOrNull())
    }

    @Test
    fun bind_whenAlreadyBound_ignoresTheSecondBinding() = runTest {
        bindSubject()
        subject.bind(scope = backgroundScope, isScreenStarted = MutableStateFlow(true))
        runCurrent()

        holder.effects.test {
            deletions.trySend(GROUP_DELETION)
            runCurrent()

            expectNoEvents()
        }
    }

    // Undo

    @Test
    fun onAction_withUndoGroupDeletionClick_restoresTheGroup() = runTest {
        bindSubject()

        subject.onAction(HomeAction.GroupEvents.UndoGroupDeletionClicked(GROUP_DELETION))
        runCurrent()

        coVerify { groupsRepository.restoreGroup(GROUP_DELETION) }
    }

    @Test
    fun onAction_withUndoGroupDeletionClickBeforeBinding_doesNothing() = runTest {
        subject.onAction(HomeAction.GroupEvents.UndoGroupDeletionClicked(GROUP_DELETION))
        runCurrent()

        coVerify(exactly = 0) { groupsRepository.restoreGroup(any()) }
    }

    private fun TestScope.bindSubject() {
        subject.bind(scope = backgroundScope, isScreenStarted = isScreenStarted)
        runCurrent()
    }

    private companion object {
        val GROUP_DELETION = GroupDeletion(undoData = Bundle())
    }
}
