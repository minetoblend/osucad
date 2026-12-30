// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AsyncComputedTest {
    private val log = mutableListOf<String>()

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun hasTheInitialValueUntilTheResultIsThere() = runTest {
        val gate = CompletableDeferred<String>()
        val result = computedAsync(backgroundScope, "initial") { gate.await() }
        assertEquals("initial", result.value)
        assertTrue(result.isLoading.value)

        gate.complete("loaded")
        runCurrent()

        assertEquals("loaded", result.value)
        assertFalse(result.isLoading.value)
        assertNull(result.error.value)
    }

    @Test
    fun blocksThatDoNotSuspendFinishImmediately() = runTest {
        val state = Ref(1)
        val result by computedAsync(backgroundScope, 0) { state.value * 2 }
        assertEquals(2, result)

        state.value = 2
        assertEquals(4, result)
    }

    @Test
    fun onlyReadsBeforeTheFirstSuspensionAreTracked() = runTest {
        val before = Ref(0)
        val after = Ref(0)
        val result = computedAsync(backgroundScope, "") {
            val value = before.value
            delay(1)
            "$value ${after.value}"
        }
        testScheduler.advanceTimeBy(2)
        assertEquals("0 0", result.value)

        after.value = 1
        assertFalse(result.isLoading.value)

        before.value = 1
        assertTrue(result.isLoading.value)
        testScheduler.advanceTimeBy(2)
        assertEquals("1 1", result.value)
    }

    @Test
    fun changingADependencyCancelsThePreviousRun() = runTest {
        val id = Ref(0)
        val gates = List(2) { CompletableDeferred<Unit>() }
        val result = computedAsync(backgroundScope, -1) {
            val current = id.value
            try {
                gates[current].await()
            } catch (e: CancellationException) {
                log += "cancelled $current"
                throw e
            }
            current
        }

        id.value = 1
        runCurrent()
        assertLogged("cancelled 0")
        assertTrue(result.isLoading.value)

        gates[1].complete(Unit)
        runCurrent()
        assertEquals(1, result.value)
        assertLogged()
    }

    @Test
    fun outdatedResultsAreIgnored() = runTest {
        val id = Ref(0)
        val gates = List(2) { CompletableDeferred<Unit>() }
        val result = computedAsync(backgroundScope, -1) {
            val current = id.value
            withContext(NonCancellable) { gates[current].await() }
            current
        }

        id.value = 1
        gates[1].complete(Unit)
        runCurrent()
        assertEquals(1, result.value)

        gates[0].complete(Unit)
        runCurrent()
        assertEquals(1, result.value)
    }

    @Test
    fun outdatedErrorsAreIgnored() = runTest {
        val id = Ref(0)
        val gate = CompletableDeferred<Unit>()
        val result = computedAsync(backgroundScope, -1) {
            val current = id.value
            try {
                gate.await()
            } catch (_: CancellationException) {
                error("aborted")
            }
            current
        }

        id.value = 1
        runCurrent()
        assertNull(result.error.value)
        assertTrue(result.isLoading.value)

        gate.complete(Unit)
        runCurrent()
        assertEquals(1, result.value)
    }

    @Test
    fun failuresKeepTheLastValueUntilTheNextSuccess() = runTest {
        val state = Ref(1)
        val result = computedAsync(backgroundScope, 0) {
            check(state.value != 2) { "failed" }
            state.value
        }
        assertEquals(1, result.value)

        state.value = 2
        assertEquals(1, result.value)
        assertEquals("failed", result.error.value?.message)
        assertFalse(result.isLoading.value)

        state.value = 3
        assertEquals(3, result.value)
        assertNull(result.error.value)
    }

    @Test
    fun timeoutsAreErrors() = runTest {
        val result = computedAsync(backgroundScope, 0) {
            withTimeout(10) { delay(20) }
            1
        }

        testScheduler.advanceTimeBy(15)

        assertIs<CancellationException>(result.error.value)
        assertFalse(result.isLoading.value)
    }

    @Test
    fun observersSeeTheResultAndTheLoadingStateChangeTogether() = runTest {
        val gate = CompletableDeferred<Int>()
        val result = computedAsync(backgroundScope, 0) { gate.await() }
        val effect = effect { log += "${result.value} ${result.isLoading.value}" }
        assertLogged("0 true")

        gate.complete(1)
        runCurrent()

        assertLogged("1 false")
        effect.dispose()
    }

    @Test
    fun disposingTheOwningScopeCancelsTheRun() = runTest {
        val gate = CompletableDeferred<Int>()
        val state = Ref(0)
        lateinit var result: AsyncComputed<Int>
        val scope = effectScope {
            result = computedAsync(backgroundScope, -1) {
                log += "run ${state.value}"
                gate.await()
            }
        }
        assertLogged("run 0")

        scope.dispose()
        gate.complete(1)
        state.value = 1
        runCurrent()

        assertEquals(-1, result.value)
        assertLogged()
    }
}
