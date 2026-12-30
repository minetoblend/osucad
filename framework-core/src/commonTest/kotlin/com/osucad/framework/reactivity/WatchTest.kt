// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WatchTest {
    private val log = mutableListOf<String>()

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun runsWhenTheSourceChanges() {
        val state = Ref(0)
        watch(state) { log += "$it" }
        assertLogged()

        state.value = 1
        assertLogged("1")

        state.value = 1
        assertLogged()

        state.value = 2
        assertLogged("2")
    }

    @Test
    fun immediateAlsoRunsForTheInitialValue() {
        val state = Ref(0)
        watch(state, immediate = true) { log += "$it" }
        watchWithPrevious(state, immediate = true) { value, old -> log += "$old -> $value" }
        assertLogged("0", "0 -> 0")

        state.value = 1
        assertLogged("1", "0 -> 1")
    }

    @Test
    fun onlyRunsWhenTheResultOfTheSourceChanges() {
        val state = Ref(0)
        watch({ state.value > 10 }) { log += "$it" }
        watchWithPrevious({ state.value > 10 }) { value, old -> log += "$old -> $value" }

        state.value = 5
        assertLogged()

        state.value = 11
        assertLogged("true", "false -> true")

        state.value = 12
        assertLogged()
    }

    @Test
    fun nullIsAValueLikeAnyOther() {
        val state = Ref<String?>(null)
        watch(state) { log += "$it" }
        watchWithPrevious(state) { value, old -> log += "$old -> $value" }
        assertLogged()

        state.value = "a"
        assertLogged("a", "null -> a")

        state.value = null
        assertLogged("null", "a -> null")
    }

    @Test
    fun computedValuesCanBeWatched() {
        val state = Ref(1)
        val doubled = computed { state.value * 2 }
        watchWithPrevious(doubled) { value, old -> log += "$old -> $value" }

        state.value = 2

        assertLogged("2 -> 4")
    }

    @Test
    fun readsInTheCallbackAreNotTracked() {
        val state = Ref(0)
        val other = Ref(0)
        watch({ state.value }, immediate = true) { log += "$it ${other.value}" }
        assertLogged("0 0")

        other.value = 1
        assertLogged()

        state.value = 1
        assertLogged("1 1")
    }

    @Test
    fun stopsWhenDisposed() {
        val state = Ref(0)
        val watcher = watch(state) { log += "watcher $it" }
        val scope = effectScope {
            watch(state) { log += "scope $it" }
        }
        state.value = 1
        assertLogged("watcher 1", "scope 1")

        watcher.dispose()
        state.value = 2
        assertLogged("scope 2")

        scope.dispose()
        state.value = 3
        assertLogged()
    }

    @Test
    fun remembersTheValueWhenTheCallbackThrows() {
        val state = Ref(1)
        watchWithPrevious(state) { value, old ->
            log += "$old -> $value"
            if (value == 2) error("failed")
        }

        assertFailsWith<IllegalStateException> { state.value = 2 }
        assertLogged("1 -> 2")

        state.value = 1
        assertLogged("2 -> 1")
    }
}
