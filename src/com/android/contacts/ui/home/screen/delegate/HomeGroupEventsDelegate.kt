@file:OptIn(ExperimentalCoroutinesApi::class)

package com.android.contacts.ui.home.screen.delegate

import com.android.contacts.data.groups.repository.GroupsRepository
import com.android.contacts.domain.groups.GroupEvents
import com.android.contacts.domain.groups.model.GroupDeletion
import com.android.contacts.ui.home.screen.HomeStateHolder
import com.android.contacts.ui.home.screen.model.HomeAction
import com.android.contacts.ui.home.screen.model.HomeEffect
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

internal interface HomeGroupEventsDelegate {
    fun bind(
        scope: CoroutineScope,
        isScreenStarted: Flow<Boolean>,
    )
    fun onAction(action: HomeAction.GroupEvents)
}

internal class HomeGroupEventsDelegateImpl @Inject constructor(
    private val groupEvents: GroupEvents,
    private val groupsRepository: GroupsRepository,
    private val holder: HomeStateHolder,
) : HomeGroupEventsDelegate {

    private var boundScope: CoroutineScope? = null

    override fun bind(
        scope: CoroutineScope,
        isScreenStarted: Flow<Boolean>,
    ) {
        if (boundScope != null) return
        boundScope = scope

        scope.launch {
            isScreenStarted
                .flatMapLatest { started ->
                    when {
                        started -> groupEvents.deleted
                        else -> emptyFlow()
                    }
                }
                .collect { holder.send(HomeEffect.ShowGroupDeleted(it)) }
        }
    }

    override fun onAction(action: HomeAction.GroupEvents) {
        when (action) {
            is HomeAction.GroupEvents.UndoGroupDeletionClicked ->
                undoDeletion(action.deletion)
        }
    }

    private fun undoDeletion(deletion: GroupDeletion) {
        boundScope?.launch { groupsRepository.restoreGroup(deletion) }
    }
}
