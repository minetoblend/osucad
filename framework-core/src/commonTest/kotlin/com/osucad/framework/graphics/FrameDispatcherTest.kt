// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals

class FrameDispatcherTest {
    private val log = mutableListOf<String>()

    private val dispatcher = FrameDispatcher()

    private val scope = CoroutineScope(dispatcher)

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun coroutinesRunInOrderOnTheNextUpdate() {
        scope.launch { log += "a" }
        scope.launch { log += "b" }
        scope.launch { log += "c" }
        assertLogged()

        dispatcher.update()
        assertLogged("a", "b", "c")

        dispatcher.update()
        assertLogged()
    }

    @Test
    fun workAddedDuringAnUpdateWaitsForTheNextOne() {
        scope.launch {
            var i = 0
            while (true) {
                log += "${i++}"
                yield()
            }
        }

        dispatcher.update()
        assertLogged("0")

        dispatcher.update()
        assertLogged("1")

        scope.cancel()
    }

    @Test
    fun failingCoroutinesDoNotStopTheOthers() {
        val failing = scope.launch(SupervisorJob() + ignoreErrors) { error("failed") }
        scope.launch { log += "a" }

        dispatcher.update()

        assertEquals(true, failing.isCancelled)
        assertLogged("a")
    }

    private val ignoreErrors = CoroutineExceptionHandler { _, _ -> }
}
