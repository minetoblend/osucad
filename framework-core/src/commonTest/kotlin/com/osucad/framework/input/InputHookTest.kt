// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InputHookTest {
    private val log = mutableListOf<String>()

    private var hook: InputHook<PointerEvent>? = null

    private fun move() = PointerEvent(PointerEventType.Move, Vector2.Zero, pointerId = 0)

    private fun up() = PointerEvent(PointerEventType.Up, Vector2.Zero, pointerId = 0, button = PointerButton.Left)

    @Test
    fun consumingSkipsLaterHandlers() {
        hook += { log += "first" }
        hook += {
            log += "second"
            it.consume()
        }
        hook += { log += "third" }

        hook?.handle(move())

        assertEquals(listOf("first", "second"), log.toList())
    }

    @Test
    fun releasesReachEveryHandler() {
        hook += {
            log += "first"
            it.consume()
        }
        hook += { log += "second" }

        hook?.handle(up())

        assertEquals(listOf("first", "second"), log.toList())
    }

    @Test
    fun removingTheLastHandlerClearsTheHook() {
        val first: InputHandler<PointerEvent> = { log += "first" }
        val second: InputHandler<PointerEvent> = { log += "second" }
        hook += first
        hook += second

        hook -= first
        hook?.handle(move())
        assertEquals(listOf("second"), log.toList())

        hook -= second
        assertNull(hook)
    }

    @Test
    fun handlersCanRemoveThemselves() {
        var once: InputHandler<PointerEvent>? = null
        once = {
            log += "once"
            hook -= once!!
        }
        hook += once
        hook += { log += "always" }

        hook?.handle(move())
        hook?.handle(move())

        assertEquals(listOf("once", "always", "always"), log.toList())
    }
}
