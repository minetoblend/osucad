// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BatchTest {
    private val log = mutableListOf<String>()

    private val a = Ref(0)
    private val b = Ref(0)

    private fun logBoth() = effect { log += "${a.value} ${b.value}" }

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun effectsRunOnceAfterTheBatch() {
        logBoth()
        assertLogged("0 0")

        val result = batch {
            a.value = 1
            b.value = 1
            assertLogged()
            "result"
        }

        assertLogged("1 1")
        assertEquals("result", result)
    }

    @Test
    fun nestedBatchesWaitForTheOuterOne() {
        logBoth()
        assertLogged("0 0")

        batch {
            batch { a.value = 1 }
            assertLogged()
            b.value = 1
        }

        assertLogged("1 1")
    }

    @Test
    fun valuesAreUpToDateInsideTheBatch() {
        val sum = computed { a.value + b.value }

        batch {
            a.value = 1
            b.value = 2
            assertEquals(3, sum.value)
        }
    }

    @Test
    fun effectsStillRunWhenTheBatchThrows() {
        logBoth()
        assertLogged("0 0")

        assertFailsWith<IllegalStateException> {
            batch {
                a.value = 1
                error("failed")
            }
        }
        assertLogged("1 0")

        b.value = 1
        assertLogged("1 1")
    }
}
