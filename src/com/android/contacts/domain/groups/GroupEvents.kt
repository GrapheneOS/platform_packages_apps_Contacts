package com.android.contacts.domain.groups

import com.android.contacts.domain.groups.model.GroupDeletion
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow

@Singleton
internal class GroupEvents @Inject constructor(
    private val timeSource: TimeSource,
) {

    private val _deleted = Channel<Event<GroupDeletion>>(Channel.BUFFERED)

    val deleted: Flow<GroupDeletion> = _deleted.receiveAsFlow()
        .mapNotNull { event ->
            event.value.takeIf { event.mark.elapsedNow() <= MAX_EVENT_AGE }
        }

    fun notifyDeleted(deletion: GroupDeletion) {
        _deleted.trySend(Event(deletion, timeSource.markNow()))
    }

    private class Event<T>(
        val value: T,
        val mark: TimeMark,
    )

    private companion object {
        val MAX_EVENT_AGE = 5.seconds
    }
}
