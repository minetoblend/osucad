// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Vector2
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HoverTest {
    private val log = mutableListOf<String>()

    private val manager = InputManager().apply {
        load(FramedClock(ManualClock()), MutableDependencyContainer())
    }

    /** A 100x100 drawable that logs when it's hovered. */
    private fun target(name: String, x: Float = 0f): Container {
        val drawable = Container()
        drawable.position = Vector2(x, 0f)
        drawable.size = LayoutSize.Fixed(100f, 100f)
        drawable.onHover += { log += "$name ${it.type}" }
        drawable.onHoverLost += { log += "$name ${it.type}" }
        return drawable
    }

    private fun send(type: PointerEventType, x: Float, button: PointerButton? = null, pointerType: PointerType) {
        manager.enqueue(
            PointerEvent(type, Vector2(x, 50f), pointerId = 1, button = button, pointerType = pointerType),
        )
        manager.updateSubTree()
    }

    private fun move(x: Float, pointerType: PointerType = PointerType.Mouse) =
        send(PointerEventType.Move, x, pointerType = pointerType)

    private fun down(x: Float, pointerType: PointerType = PointerType.Mouse) =
        send(PointerEventType.Down, x, PointerButton.Left, pointerType)

    private fun up(x: Float, pointerType: PointerType = PointerType.Mouse) =
        send(PointerEventType.Up, x, PointerButton.Left, pointerType)

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun hoverStartsAndEndsOnce() {
        val drawable = target("a")
        manager.add(drawable)

        move(50f)
        assertLogged("a Hover")
        assertTrue(drawable.isHovered)

        move(60f)
        manager.updateSubTree()
        assertLogged()

        move(150f)
        assertLogged("a HoverLost")
        assertFalse(drawable.isHovered)
    }

    @Test
    fun everythingUnderThePointerIsHovered() {
        val parent = target("parent")
        parent.add(target("child"))
        manager.children = listOf(target("back"), parent)

        move(50f)

        assertLogged("child Hover", "parent Hover", "back Hover")
    }

    @Test
    fun drawablesCanBlockTheHover() {
        val back = target("back")
        val front = target("front")
        front.onHover += { it.stopPropagation() }
        manager.children = listOf(back, front)

        move(50f)
        // keeps blocking while it stays hovered
        move(60f)
        assertLogged("front Hover")
        assertFalse(back.isHovered)

        front.visible = false
        manager.updateSubTree()
        assertLogged("back Hover", "front HoverLost")
    }

    @Test
    fun hoverIsUpdatedWithoutMovingThePointer() {
        val drawable = target("a", x = 200f)
        manager.add(drawable)
        move(50f)
        assertLogged()

        drawable.x = 0f
        manager.updateSubTree()
        assertLogged("a Hover")

        drawable.visible = false
        manager.updateSubTree()
        assertLogged("a HoverLost")
    }

    @Test
    fun removedDrawablesLoseTheirHover() {
        val removed = target("removed")
        val disposed = target("disposed")
        manager.children = listOf(removed, disposed)
        move(50f)
        assertLogged("disposed Hover", "removed Hover")

        manager.remove(removed, disposeImmediately = false)
        manager.remove(disposed)
        manager.updateSubTree()

        // disposed drawables don't receive events anymore
        assertLogged("removed HoverLost")
        assertFalse(removed.isHovered)
        assertFalse(disposed.isHovered)
    }

    @Test
    fun drawablesRemovedByAHoverHandlerAreSkipped() {
        val back = target("back")
        val front = target("front")
        front.onHover += { manager.remove(back) }
        manager.children = listOf(back, front)

        move(50f)

        assertLogged("front Hover")
        assertFalse(back.isHovered)
    }

    @Test
    fun onlyPressedDrawablesCanBeHoveredDuringAPress() {
        manager.children = listOf(target("a"), target("b", x = 200f))
        move(50f)
        down(50f)
        assertLogged("a Hover")

        move(250f)
        assertLogged("a HoverLost")

        move(50f)
        assertLogged("a Hover")

        move(250f)
        assertLogged("a HoverLost")
        up(250f)
        assertLogged("b Hover")
    }

    @Test
    fun drawablesBehindThePressedOneStayHovered() {
        val panel = target("panel")
        val button = target("button")
        button.onPointerDown += { it.stopPropagation() }
        panel.add(button)
        manager.add(panel)
        move(50f)
        assertLogged("button Hover", "panel Hover")

        down(50f)
        up(50f)

        assertLogged()
        assertTrue(panel.isHovered)
    }

    @Test
    fun hoverEndsWhenThePointerLeaves() {
        val drawable = target("a")
        manager.add(drawable)
        move(50f)
        assertLogged("a Hover")

        send(PointerEventType.Leave, 50f, pointerType = PointerType.Mouse)
        manager.updateSubTree()
        assertLogged("a HoverLost")
        assertFalse(drawable.isHovered)

        move(50f)
        assertLogged("a Hover")
    }

    @Test
    fun liftingAFingerDoesNotEndTheHoverOfTheMouse() {
        manager.add(target("a"))
        move(50f)
        assertLogged("a Hover")

        send(PointerEventType.Leave, 50f, pointerType = PointerType.Touch)

        assertLogged()
    }

    @Test
    fun touchDoesNotHover() {
        manager.add(target("a"))

        down(50f, PointerType.Touch)
        move(60f, PointerType.Touch)
        up(60f, PointerType.Touch)
        assertLogged()

        move(60f, PointerType.Pen)
        assertLogged("a Hover")
    }
}
