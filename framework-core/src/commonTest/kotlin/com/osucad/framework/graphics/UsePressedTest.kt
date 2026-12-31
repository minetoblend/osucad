// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.input.InputManager
import com.osucad.framework.input.PointerButton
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

class UsePressedTest {
    private val log = mutableListOf<Boolean>()

    private val manager = InputManager().apply {
        load(FramedClock(ManualClock()), MutableDependencyContainer())
    }

    /** A 100x100 drawable at the top left. */
    private val target = manager.add(Container().apply { size = LayoutSize.Fixed(100f, 100f) })

    private fun logPressed(button: PointerButton = PointerButton.Left) = effectScope {
        val pressed by target.usePressed(button)
        effect { log += pressed }
    }

    private fun send(type: PointerEventType, x: Float, button: PointerButton?, pointerId: Int) {
        manager.enqueue(
            PointerEvent(
                type,
                Vector2(x, 50f),
                pointerId = pointerId,
                button = button,
                pointerType = PointerType.Touch,
            ),
        )
        manager.updateSubTree()
    }

    private fun down(x: Float = 50f, button: PointerButton = PointerButton.Left, pointerId: Int = 1) =
        send(PointerEventType.Down, x, button, pointerId)

    private fun up(x: Float = 50f, button: PointerButton = PointerButton.Left, pointerId: Int = 1) =
        send(PointerEventType.Up, x, button, pointerId)

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: Boolean) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun isPressedBetweenDownAndUp() {
        logPressed()
        assertLogged(false)

        down()
        assertLogged(true)

        up()
        assertLogged(false)
    }

    @Test
    fun endsWhenReleasedOutsideOfTheDrawable() {
        logPressed()
        down()
        send(PointerEventType.Move, 200f, button = null, pointerId = 1)
        assertLogged(false, true)

        up(x = 200f)
        assertLogged(false)
    }

    @Test
    fun pressesOutsideOfTheDrawableAreIgnored() {
        logPressed()
        assertLogged(false)

        down(x = 200f)
        up(x = 50f)

        assertLogged()
    }

    @Test
    fun staysPressedUntilTheLastPointerIsReleased() {
        logPressed()
        down(pointerId = 1)
        down(pointerId = 2)
        assertLogged(false, true)

        up(pointerId = 1)
        assertLogged()

        up(pointerId = 2)
        assertLogged(false)
    }

    @Test
    fun onlyReactsToTheGivenButton() {
        logPressed(PointerButton.Right)
        assertLogged(false)

        down(button = PointerButton.Left)
        up(button = PointerButton.Left)
        assertLogged()

        down(button = PointerButton.Right)
        down(button = PointerButton.Left)
        up(button = PointerButton.Left)
        assertLogged(true)

        up(button = PointerButton.Right)
        assertLogged(false)
    }

    @Test
    fun consumedPressesDoNotAffectLaterOnes() {
        var consume = true
        target.onPointerDown += { if (consume) it.consume() }
        logPressed()
        down()
        up()
        assertLogged(false)

        consume = false
        down()
        assertLogged(true)
        up()
        assertLogged(false)
    }

    @Test
    fun disposingTheScopeRemovesTheHandlers() {
        val scope = logPressed()
        assertLogged(false)
        assertNotNull(target.onPointerDown)
        assertNotNull(target.onPointerUp)

        scope.dispose()

        assertNull(target.onPointerDown)
        assertNull(target.onPointerUp)
        down()
        assertLogged()
    }
}
