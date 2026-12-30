// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlin.test.Test
import kotlin.test.assertEquals

class WheneverTest {
    private var runs = 0

    @Test
    fun runsEachTimeTheSourceBecomesTrue() {
        val state = Ref(false)
        whenever(state) { runs++ }
        assertEquals(0, runs)

        state.value = true
        assertEquals(1, runs)

        state.value = false
        assertEquals(1, runs)

        state.value = true
        assertEquals(2, runs)
    }

    @Test
    fun runsImmediatelyWhenTheSourceIsAlreadyTrue() {
        whenever(Ref(true)) { runs++ }

        assertEquals(1, runs)
    }

    @Test
    fun doesNotRunAgainWhileTheSourceStaysTrue() {
        val state = Ref(0)
        whenever({ state.value > 10 }) { runs++ }

        state.value = 11
        state.value = 12
        assertEquals(1, runs)
    }

    @Test
    fun stopsWhenDisposed() {
        val state = Ref(false)
        val effect = whenever(state) { runs++ }

        effect.dispose()
        state.value = true

        assertEquals(0, runs)
    }
}
