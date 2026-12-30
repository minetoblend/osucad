// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.reactivity.Ref
import com.osucad.framework.reactivity.effect
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DrawableCoroutineScopeTest {
    private val log = mutableListOf<String>()

    private val dispatcher = FrameDispatcher()

    private val root = Container().apply {
        load(
            FramedClock(ManualClock()),
            MutableDependencyContainer().apply { provide<CoroutineDispatcher>(dispatcher) },
        )
    }

    private fun updateFrame() {
        dispatcher.update()
        root.updateSubTree()
    }

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun cannotBeUsedBeforeLoad() {
        assertFailsWith<IllegalStateException> { Container().coroutineScope }
    }

    @Test
    fun disposingCancelsCoroutinesAndRunsTheirCleanup() {
        val drawable = root.add(Container())
        drawable.coroutineScope.launch {
            try {
                log += "started"
                awaitCancellation()
            } finally {
                log += "cleaned up"
            }
        }
        updateFrame()
        assertLogged("started")

        root.remove(drawable)
        updateFrame()
        assertLogged("cleaned up")
    }

    @Test
    fun launchingAfterDisposeDoesNothing() {
        val drawable = root.add(Container())
        root.remove(drawable)

        val job = drawable.coroutineScope.launch { log += "ran" }
        updateFrame()

        assertTrue(job.isCancelled)
        assertLogged()
    }

    @Test
    fun coroutinesOfHiddenDrawablesKeepRunning() {
        val drawable = root.add(Container())
        drawable.visible = false

        drawable.coroutineScope.launch { drawable.visible = true }
        updateFrame()

        assertTrue(drawable.visible)
    }

    @Test
    fun computedAsyncUsesTheScopeOfTheDrawable() {
        val id = Ref(1)
        val gates = List(4) { CompletableDeferred<Unit>() }
        val drawable = object : Container() {
            override suspend fun load() {
                super.load()
                val result = computedAsync(0) {
                    val current = id.value
                    gates[current].await()
                    current
                }
                effect { log += "${result.value} ${result.isLoading.value}" }
            }
        }
        root.add(drawable)
        assertLogged("0 true")

        gates[1].complete(Unit)
        // results only arrive at the start of a frame
        assertLogged()
        updateFrame()
        assertLogged("1 false")

        id.value = 2
        assertLogged("1 true")

        root.remove(drawable)
        gates[2].complete(Unit)
        id.value = 3
        gates[3].complete(Unit)
        updateFrame()
        assertLogged()
    }
}
