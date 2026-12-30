// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.reactivity.Ref
import com.osucad.framework.reactivity.effect
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DrawableEffectScopeTest {
    private class LoadingContainer(private val onLoad: suspend () -> Unit) : Container() {
        override suspend fun load() {
            super.load()
            onLoad()
        }
    }

    private val log = mutableListOf<String>()

    private val state = Ref(0)

    private val testClock = FramedClock(ManualClock())

    private fun Drawable.loadForTest() = load(testClock, MutableDependencyContainer())

    private suspend fun Drawable.loadAsyncForTest() = loadAsync(testClock, MutableDependencyContainer())

    private fun logState(name: String) = effect { log += "$name ${state.value}" }

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun effectsAreDisposedWithTheDrawable() {
        val drawable = LoadingContainer { logState("a") }
        drawable.loadForTest()
        assertLogged("a 0")

        state.value = 1
        assertLogged("a 1")

        drawable.dispose()
        state.value = 2
        assertLogged()
    }

    @Test
    fun effectsCreatedInLoadCompleteAreDisposedToo() {
        val drawable = object : Container() {
            override fun loadComplete() {
                super.loadComplete()
                logState("a")
            }
        }
        drawable.loadForTest()
        assertLogged()
        drawable.updateSubTree()
        assertLogged("a 0")

        drawable.dispose()
        state.value = 1
        assertLogged()
    }

    @Test
    fun effectsCreatedAfterASuspensionAreDisposedToo() = runTest {
        val gate = CompletableDeferred<Unit>()
        val drawable = LoadingContainer {
            logState("before")
            gate.await()
            logState("after")
        }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { drawable.loadAsyncForTest() }
        assertLogged("before 0")
        gate.complete(Unit)
        job.join()
        assertLogged("after 0")

        state.value = 1
        assertLogged("before 1", "after 1")

        drawable.dispose()
        state.value = 2
        assertLogged()
    }

    @Test
    fun suspendedLoadsDoNotOwnEffectsCreatedElsewhere() = runTest {
        val gate = CompletableDeferred<Unit>()
        val drawable = LoadingContainer { gate.await() }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { drawable.loadAsyncForTest() }

        val whileSuspended = logState("while suspended")
        gate.complete(Unit)
        job.join()
        val afterwards = logState("afterwards")
        log.clear()

        drawable.dispose()
        state.value = 1
        assertLogged("while suspended 1", "afterwards 1")

        whileSuspended.dispose()
        afterwards.dispose()
    }

    @Test
    fun drawablesLoadingAtTheSameTimeKeepTheirOwnEffects() = runTest {
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()
        val a = LoadingContainer {
            gateA.await()
            logState("a")
        }
        val b = LoadingContainer {
            gateB.await()
            logState("b")
        }
        val jobs = listOf(a, b).map { launch(start = CoroutineStart.UNDISPATCHED) { it.loadAsyncForTest() } }
        gateB.complete(Unit)
        gateA.complete(Unit)
        jobs.forEach { it.join() }
        log.clear()

        a.dispose()
        state.value = 1
        assertLogged("b 1")

        b.dispose()
        state.value = 2
        assertLogged()
    }

    @Test
    fun effectsOfChildrenDoNotBelongToTheParent() = runTest {
        val gate = CompletableDeferred<Unit>()
        val child = LoadingContainer {
            logState("before")
            gate.await()
            logState("after")
        }
        val parent = Container()
        parent.add(child)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { parent.loadAsyncForTest() }
        gate.complete(Unit)
        job.join()
        log.clear()

        parent.remove(child, disposeImmediately = false)
        parent.dispose()
        state.value = 1
        assertLogged("before 1", "after 1")

        child.dispose()
        state.value = 2
        assertLogged()
    }

    @Test
    fun disposingAParentDisposesTheEffectsOfItsChildren() {
        val parent = Container()
        parent.add(LoadingContainer { logState("child") })
        parent.loadForTest()
        assertLogged("child 0")

        parent.dispose()
        state.value = 1

        assertLogged()
    }

    @Test
    fun effectsDoNotTrackWhatIsReadWhileLoadingAChild() {
        val parent = Container()
        parent.loadForTest()
        val effect = effect {
            log += "effect"
            parent.add(LoadingContainer { log += "loaded with ${state.value}" })
        }
        assertLogged("effect", "loaded with 0")

        state.value = 1
        assertLogged()

        effect.dispose()
    }

    @Test
    fun disposingWhileLoadingCancelsTheLoad() = runTest {
        val gate = CompletableDeferred<Unit>()
        val drawable = LoadingContainer {
            logState("before")
            try {
                gate.await()
                logState("after")
            } finally {
                log += "cleaned up"
            }
        }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { drawable.loadAsyncForTest() }
        assertLogged("before 0")

        drawable.dispose()
        job.join()
        assertLogged("cleaned up")

        state.value = 1
        assertLogged()
    }
}
