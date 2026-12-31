// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.input.InputManager
import com.osucad.framework.input.PointerEvent
import com.osucad.framework.input.PointerEventType
import com.osucad.framework.input.PointerType
import com.osucad.framework.input.plus
import com.osucad.framework.math.Vector2
import com.osucad.framework.reactivity.effect
import com.osucad.framework.reactivity.effectScope
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseHoveredTest {
    /** Logs whether [watched] is hovered, from an effect created in its own `load()`. */
    private inner class Watcher(private val watched: Drawable) : Container() {
        override suspend fun load() {
            super.load()
            val hovered by watched.useHovered()
            effect { log += hovered }
        }
    }

    private val log = mutableListOf<Boolean>()

    private val manager = InputManager().apply {
        load(FramedClock(ManualClock()), MutableDependencyContainer())
    }

    /** A 100x100 drawable at the top left. */
    private val button = Container().apply { size = LayoutSize.Fixed(100f, 100f) }

    private fun move(x: Float) {
        manager.enqueue(
            PointerEvent(
                PointerEventType.Move,
                Vector2(x, 50f),
                pointerId = 1,
                button = null,
                pointerType = PointerType.Mouse,
            ),
        )
        manager.updateSubTree()
    }

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: Boolean) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun effectsRerunWhenTheHoverChanges() {
        manager.children = listOf(button, Watcher(button))
        assertLogged(false)

        move(50f)
        assertLogged(true)

        move(60f)
        assertLogged()

        move(150f)
        assertLogged(false)
    }

    @Test
    fun startsWithTheCurrentHoverState() {
        button.onHover += { }
        manager.add(button)
        move(50f)

        manager.add(Watcher(button))

        assertLogged(true)
    }

    /** Drawables without input handlers aren't hovered, so the state is only known after the next update. */
    @Test
    fun noticesThatThePointerWasAlreadyThere() {
        manager.add(button)
        move(50f)

        manager.add(Watcher(button))
        assertLogged(false)

        manager.updateSubTree()
        assertLogged(true)
    }

    @Test
    fun disposingTheWatcherRemovesItsHandlers() {
        val watcher = Watcher(button)
        manager.children = listOf(button, watcher)
        assertLogged(false)
        assertNotNull(button.onHover)
        assertNotNull(button.onHoverLost)

        manager.remove(watcher)
        assertNull(button.onHover)
        assertNull(button.onHoverLost)

        move(50f)
        assertTrue(button.isHovered)
        assertLogged()
    }

    @Test
    fun otherHandlersAreKept() {
        var hovers = 0
        button.onHover += { hovers++ }
        manager.add(button)
        val first = effectScope { button.useHovered() }
        val second = effectScope {
            val hovered by button.useHovered()
            effect { log += hovered }
        }
        assertLogged(false)

        first.dispose()
        move(50f)

        assertLogged(true)
        assertEquals(1, hovers)

        second.dispose()
    }
}
