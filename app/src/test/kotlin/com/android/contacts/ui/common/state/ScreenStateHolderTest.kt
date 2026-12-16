package com.android.contacts.ui.common.state

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ScreenStateHolderTest {

    @Test
    fun state_startsWithTheInitialValue() {
        val holder = ScreenStateHolder<String, Int>("initial")

        assertEquals("initial", holder.state.value)
    }

    @Test
    fun update_writesThroughToTheBackingFlow() {
        val backing = MutableStateFlow("initial")
        val holder = ScreenStateHolder<String, Int>(backing)

        holder.update { "$it, updated" }

        assertEquals("initial, updated", backing.value)
        assertEquals("initial, updated", holder.state.value)
    }

    @Test
    fun send_deliversTheEffect() = runTest {
        val holder = ScreenStateHolder<String, Int>("initial")

        holder.effects.test {
            holder.send(1)

            assertEquals(1, awaitItem())
        }
    }

    @Test
    fun send_beforeCollecting_buffersEffectsInOrder() = runTest {
        val holder = ScreenStateHolder<String, Int>("initial")

        holder.send(1)
        holder.send(2)
        holder.send(3)

        holder.effects.test {
            assertEquals(1, awaitItem())
            assertEquals(2, awaitItem())
            assertEquals(3, awaitItem())
        }
    }

    @Test
    fun send_deliversEachEffectOnlyOnce() = runTest {
        val holder = ScreenStateHolder<String, Int>("initial")
        holder.send(1)

        holder.effects.test {
            assertEquals(1, awaitItem())
        }
        holder.effects.test {
            expectNoEvents()
        }
    }

    @Test
    fun update_doesNotSendEffects() = runTest {
        val holder = ScreenStateHolder<String, Int>("initial")

        holder.update { "updated" }

        holder.effects.test {
            expectNoEvents()
        }
    }
}
