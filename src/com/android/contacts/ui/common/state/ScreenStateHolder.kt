package com.android.contacts.ui.common.state

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

internal open class ScreenStateHolder<State, Effect>(
    state: MutableStateFlow<State>,
) : StateHolder<State>(state) {

    constructor(initial: State) : this(MutableStateFlow(initial))

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    val effects: Flow<Effect> = _effects.receiveAsFlow()

    open fun send(effect: Effect) {
        _effects.trySend(effect)
    }
}
