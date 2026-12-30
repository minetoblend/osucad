// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScopeFunctionsTest {
    private val log = mutableListOf<String>()

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun onScopeDisposeRunsOnceWhenTheScopeIsDisposed() {
        val scope = effectScope {
            onScopeDispose { log += "disposed" }
        }
        assertLogged()

        scope.dispose()
        assertLogged("disposed")

        scope.dispose()
        assertLogged()
    }

    @Test
    fun onScopeDisposeInsideAnEffectRunsBeforeEachRerun() {
        val state = Ref(0)
        val effect = effect {
            val value = state.value
            log += "run $value"
            onScopeDispose { log += "disposed $value" }
        }
        assertLogged("run 0")

        state.value = 1
        assertLogged("disposed 0", "run 1")

        effect.dispose()
        assertLogged("disposed 1")
    }

    @Test
    fun untrackedReadsAreNotDependencies() {
        val tracked = Ref(0)
        val untracked = Ref(0)
        val doubled = computed { untracked.value * 2 }
        val effect = effect {
            log += "${tracked.value} ${untracked { untracked.value }} ${untracked { doubled.value }}"
        }
        assertLogged("0 0 0")

        untracked.value = 1
        assertLogged()

        tracked.value = 1
        assertLogged("1 1 2")

        effect.dispose()
    }

    @Test
    fun readsAfterAnUntrackedBlockAreTracked() {
        val state = Ref(0)
        val effect = effect {
            untracked { }
            log += "${state.value}"
        }
        assertLogged("0")

        state.value = 1
        assertLogged("1")

        effect.dispose()
    }

    @Test
    fun trackingContinuesWhenAnUntrackedBlockThrows() {
        val state = Ref(0)
        val effect = effect {
            assertFailsWith<IllegalStateException> { untracked { error("failed") } }
            log += "${state.value}"
        }
        assertLogged("0")

        state.value = 1
        assertLogged("1")

        effect.dispose()
    }
}
