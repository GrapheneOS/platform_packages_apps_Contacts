package com.android.contacts.ui.common.state

import androidx.annotation.MainThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds a screen's state so that a ViewModel and its delegates can share it.
 *
 * The backing [MutableStateFlow] can come from `SavedStateHandle.getMutableStateFlow`, in which
 * case every [update] is also written to the saved state.
 */
internal open class StateHolder<State>(
    private val innerState: MutableStateFlow<State>,
) {

    constructor(initial: State) : this(MutableStateFlow(initial))

    private val derivations = mutableListOf<(previous: State, current: State) -> Unit>()

    val state: StateFlow<State> = innerState.asStateFlow()

    /**
     * A flow of [map] applied to the state, recomputed within every [update], so it is current by
     * the time [update] returns. It only emits when its own value changes. A change of the state
     * that [isAffected] rejects leaves it as it was, without calling [map].
     */
    @MainThread
    fun <T> derive(
        isAffected: (previous: State, current: State) -> Boolean = { _, _ -> true },
        map: (State) -> T,
    ): StateFlow<T> {
        val derived = MutableStateFlow(map(innerState.value))
        derivations += { previous, current ->
            if (isAffected(previous, current)) {
                derived.value = map(current)
            }
        }
        return derived.asStateFlow()
    }

    @MainThread
    fun update(transform: (State) -> State) {
        val previous = innerState.value
        val current = transform(previous)
        if (current != previous) {
            innerState.value = current

            // A collector can update the state again from inside this loop or the line above.
            derivations.forEach { derivation ->
                derivation(previous, innerState.value)
            }
        }
    }
}
