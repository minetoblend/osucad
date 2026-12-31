// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.assertAlmostEquals
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import com.osucad.framework.timing.ms
import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PointerEventScopeTest {
    private val log = mutableListOf<String>()

    private val source = ManualClock()

    private val testClock = FramedClock(source)

    private val manager = InputManager().apply {
        load(testClock, MutableDependencyContainer())
    }

    private fun updateAt(time: Int) {
        source.time = time.ms
        testClock.processFrame()
        manager.updateSubTree()
    }

    /** Large enough to stay under the pointer while it's being dragged. */
    private fun target(): Container {
        val drawable = Container()
        drawable.size = LayoutSize.Fixed(500f, 500f)
        return drawable
    }

    private fun send(type: PointerEventType, x: Float, pointerId: Int, button: PointerButton?) {
        manager.enqueue(PointerEvent(type, Vector2(x, 50f), lastPosition(pointerId, x), pointerId, button))
        manager.updateSubTree()
    }

    private val lastPositions = mutableMapOf<Int, Vector2>()

    private fun lastPosition(pointerId: Int, x: Float): Vector2 {
        val position = Vector2(x, 50f)
        return lastPositions.put(pointerId, position) ?: position
    }

    private fun down(x: Float, pointerId: Int = 0, button: PointerButton = PointerButton.Left) =
        send(PointerEventType.Down, x, pointerId, button)

    private fun up(x: Float, pointerId: Int = 0, button: PointerButton = PointerButton.Left) =
        send(PointerEventType.Up, x, pointerId, button)

    private fun move(x: Float, pointerId: Int = 0) =
        send(PointerEventType.Move, x, pointerId, null)

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    /** Adds a drawable that follows the pointer while it's dragged. */
    private fun addDraggable(button: PointerButton? = PointerButton.Left): Container {
        val drawable = target()
        drawable.pointerInput {
            detectDragGestures(button) { drawable.position += it.delta }
        }
        manager.add(drawable)
        return drawable
    }

    @Test
    fun blocksRunUntilTheyAwaitAnEvent() {
        val drawable = target()
        drawable.pointerInput {
            log += "started"
            while (true) log += "${awaitPointerEvent().type}"
        }
        manager.add(drawable)
        assertLogged("started")

        down(50f)
        assertLogged("Down")

        move(60f)
        up(60f)
        assertLogged("Move", "Up")
    }

    @Test
    fun finishedBlocksIgnoreFurtherEvents() {
        val drawable = target()
        drawable.pointerInput { log += "${awaitPointerEvent().type}" }
        manager.add(drawable)

        down(50f)
        up(50f)

        assertLogged("Down")
    }

    @Test
    fun eventsCanBeConsumed() {
        val back = target()
        back.onPointerEvent += { log += "back ${it.type}" }
        val front = target()
        front.pointerInput {
            awaitPointerEvent().consume()
            awaitPointerEvent()
        }
        manager.children = listOf(back, front)

        move(50f)
        assertLogged()

        move(60f)
        assertLogged("back Move")
    }

    @Test
    fun stoppingPropagationStillReachesOtherBlocks() {
        val back = target()
        back.onPointerEvent += { log += "back ${it.type}" }
        val front = target()
        front.pointerInput {
            while (true) awaitPointerEvent().stopPropagation()
        }
        front.pointerInput {
            while (true) log += "second block ${awaitPointerEvent().type}"
        }
        manager.children = listOf(back, front)

        down(50f)
        move(60f)
        up(60f)

        assertLogged("second block Down", "second block Move", "second block Up")
    }

    @Test
    fun keptEventsStayRelativeToTheirDrawable() {
        val positions = mutableListOf<Vector2>()
        val front = target()
        front.pointerInput {
            val down = awaitPointerDown()
            awaitPointerUp()
            positions += down.position
            positions += down.localPosition
        }
        front.position = Vector2(10f, 0f)
        val parent = Container()
        parent.position = Vector2(20f, 0f)
        parent.add(front)
        // handles the same event afterwards, in a different space
        val back = target()
        back.onPointerEvent += {}
        manager.children = listOf(back, parent)

        down(50f)
        up(50f)

        assertEquals(2, positions.size)
        assertAlmostEquals(Vector2(30f, 50f), positions[0])
        assertAlmostEquals(Vector2(20f, 50f), positions[1])
    }

    @Test
    fun exceptionsAreNotLost() {
        val drawable = target()
        assertFailsWith<IllegalStateException> {
            drawable.pointerInput { error("before the first event") }
        }

        drawable.pointerInput {
            awaitPointerEvent()
            error("while handling an event")
        }
        manager.add(drawable)
        assertFailsWith<IllegalStateException> { move(50f) }
    }

    @Test
    fun awaitingPressesAndReleasesFiltersByButton() {
        val drawable = target()
        drawable.pointerInput {
            log += "${awaitPointerDown(PointerButton.Right).button} pressed"
            log += "${awaitPointerUp(PointerButton.Right).button} released"
            log += "${awaitPointerDown().button} pressed"
        }
        manager.add(drawable)

        down(50f, button = PointerButton.Left)
        move(50f)
        assertLogged()

        down(50f, button = PointerButton.Right)
        up(50f, button = PointerButton.Left)
        assertLogged("Right pressed")

        up(50f, button = PointerButton.Right)
        down(50f, button = PointerButton.Middle)
        assertLogged("Right released", "Middle pressed")
    }

    @Test
    fun dragReturnsOnRelease() {
        val drawable = target()
        drawable.pointerInput {
            drag(awaitPointerDown()) { log += "dragged" }
            log += "ended"
        }
        manager.add(drawable)

        down(50f)
        move(51f)
        up(51f, button = PointerButton.Right)
        move(52f)
        assertLogged("dragged", "dragged")

        up(52f)
        assertLogged("ended")
    }

    @Test
    fun draggingStartsAfterTheTouchSlop() {
        val drawable = addDraggable()

        down(50f)
        move(55f)
        move(45f)
        // small movements must not add up
        move(55f)
        assertAlmostEquals(Vector2.Zero, drawable.position)

        // catches up with the pointer, then follows it exactly
        move(70f)
        assertAlmostEquals(Vector2(20f, 0f), drawable.position)
        move(71f)
        assertAlmostEquals(Vector2(21f, 0f), drawable.position)

        up(71f)
        move(100f)
        assertAlmostEquals(Vector2(21f, 0f), drawable.position)
    }

    @Test
    fun draggingWorksRepeatedly() {
        val drawable = addDraggable()

        repeat(2) {
            down(50f)
            move(70f)
            up(70f)
        }

        assertAlmostEquals(Vector2(40f, 0f), drawable.position)
    }

    @Test
    fun draggingFollowsThePointerInsideAScaledParent() {
        val drawable = target()
        drawable.pointerInput { detectDragGestures { drawable.position += it.delta } }
        val parent = Container()
        parent.scale = Vector2(2f, 2f)
        parent.add(drawable)
        manager.add(parent)

        down(50f)
        move(70f)
        move(80f)

        assertAlmostEquals(Vector2(15f, 0f), drawable.position)
    }

    @Test
    fun hoveringAfterATapDoesNotDrag() {
        val drawable = addDraggable()

        down(50f)
        up(50f)
        move(80f)

        assertAlmostEquals(Vector2.Zero, drawable.position)
    }

    @Test
    fun releasingAnotherButtonDoesNotEndTheDrag() {
        val drawable = addDraggable()

        down(50f)
        down(50f, button = PointerButton.Right)
        up(50f, button = PointerButton.Right)
        move(70f)
        assertAlmostEquals(Vector2(20f, 0f), drawable.position)

        down(70f, button = PointerButton.Right)
        up(70f, button = PointerButton.Right)
        move(80f)
        assertAlmostEquals(Vector2(30f, 0f), drawable.position)
    }

    @Test
    fun draggingOnlyReactsToTheRequestedButton() {
        val drawable = addDraggable(PointerButton.Right)

        down(50f)
        move(70f)
        up(70f)
        assertAlmostEquals(Vector2.Zero, drawable.position)

        down(50f, button = PointerButton.Right)
        move(70f)
        up(70f, button = PointerButton.Right)
        move(90f)
        assertAlmostEquals(Vector2(20f, 0f), drawable.position)
    }

    @Test
    fun otherPointersDoNotAffectTheDrag() {
        val drawable = addDraggable()

        down(50f, pointerId = 1)
        down(200f, pointerId = 2)
        move(250f, pointerId = 2)
        assertAlmostEquals(Vector2.Zero, drawable.position)

        move(70f, pointerId = 1)
        move(300f, pointerId = 2)
        up(300f, pointerId = 2)
        move(80f, pointerId = 1)
        assertAlmostEquals(Vector2(30f, 0f), drawable.position)
    }

    @Test
    fun draggingConsumesThePress() {
        val back = target()
        back.onPointerEvent += { log += "back ${it.type}" }
        manager.add(back)
        addDraggable()

        down(50f)
        move(70f)
        up(70f)

        assertLogged()
    }

    @Test
    fun cancellingADragIgnoresThePointerUntilTheNextPress() {
        val drawable = target()
        drawable.pointerInput {
            detectDragGestures {
                log += "dragged to ${it.screenSpacePosition.x.toInt()}"
                if (it.screenSpacePosition.x >= 80f) cancelDrag()
            }
        }
        manager.add(drawable)

        down(50f)
        move(70f)
        move(80f)
        move(75f)
        up(75f)
        assertLogged("dragged to 70", "dragged to 80")

        // cancelled by the move that starts the drag
        down(50f)
        move(90f)
        move(70f)
        up(70f)
        assertLogged("dragged to 90")

        down(50f)
        move(70f)
        assertLogged("dragged to 70")
    }

    /** Adds a drawable that logs long presses of 500ms. */
    private fun addLongPressable() {
        val drawable = target()
        drawable.pointerInput {
            while (true) {
                val down = awaitLongPress(500.ms)
                log += "long press at ${down.screenSpacePosition.x.toInt()}"
            }
        }
        manager.add(drawable)
    }

    @Test
    fun timeoutsReturnTheResultOfTheBlock() {
        val drawable = target()
        drawable.pointerInput {
            log += "${withTimeoutOrNull(100.ms) { awaitPointerEvent().type }}"
            // must not be interrupted by the first timeout
            log += "${awaitPointerEvent().type}"
        }
        manager.add(drawable)

        down(50f)
        updateAt(200)
        assertLogged("Down")

        up(50f)
        assertLogged("Up")
    }

    @Test
    fun timeoutsReturnNullWhenTheTimeIsUp() {
        val drawable = target()
        drawable.pointerInput {
            awaitPointerDown()
            log += "${withTimeoutOrNull(100.ms) { awaitPointerUp().type }}"
            log += "${awaitPointerUp().type}"
        }
        manager.add(drawable)

        down(50f)
        updateAt(99)
        assertLogged()
        updateAt(100)
        assertLogged("null")

        up(50f)
        assertLogged("Up")
    }

    @Test
    fun outerTimeoutsEndInnerOnes() {
        val drawable = target()
        drawable.pointerInput {
            awaitPointerDown()
            val result = withTimeoutOrNull(100.ms) {
                withTimeoutOrNull(200.ms) { awaitPointerUp() }
                log += "after inner"
            }
            log += "outer: $result"
        }
        manager.add(drawable)

        down(50f)
        updateAt(100)
        assertLogged("outer: null")

        updateAt(300)
        assertLogged()
    }

    @Test
    fun longPressesNeedToBeHeld() {
        addLongPressable()

        down(50f)
        move(55f)
        updateAt(499)
        assertLogged()

        updateAt(500)
        assertLogged("long press at 50")

        updateAt(2000)
        assertLogged()
    }

    @Test
    fun timeoutsUseTheSchedulerOfTheDrawableUnlessGivenAnother() {
        val drawable = target()
        val drawableSource = ManualClock()
        val drawableClock = FramedClock(drawableSource)
        drawable.clock = drawableClock
        drawable.pointerInput {
            awaitLongPress(500.ms)
            log += "drawable"
        }
        drawable.pointerInput(scheduler = manager.scheduler) {
            awaitLongPress(500.ms)
            log += "manager"
        }
        manager.add(drawable)

        // the clock of the drawable is paused
        down(50f)
        updateAt(500)
        assertLogged("manager")

        drawableSource.time = 500.ms
        drawableClock.processFrame()
        updateAt(500)
        assertLogged("drawable")
    }

    @Test
    fun releasingOrMovingAwayPreventsALongPress() {
        addLongPressable()

        down(50f)
        updateAt(300)
        up(50f)
        updateAt(600)
        assertLogged()

        down(50f)
        move(70f)
        updateAt(1200)
        up(70f)
        assertLogged()

        // the time starts again with every press
        down(80f)
        updateAt(1699)
        assertLogged()
        updateAt(1700)
        assertLogged("long press at 80")
    }

    @Test
    fun longPressesCanTurnIntoADrag() {
        val drawable = target()
        drawable.pointerInput {
            while (true) drag(awaitLongPress(500.ms)) { drawable.position += it.delta }
        }
        manager.add(drawable)

        down(50f)
        move(70f)
        up(70f)
        assertAlmostEquals(Vector2.Zero, drawable.position)

        down(50f)
        updateAt(500)
        move(70f)
        up(70f)
        assertAlmostEquals(Vector2(20f, 0f), drawable.position)
    }

    @Test
    fun draggingAndLongPressesWorkOnTheSameDrawable() {
        val drawable = target()
        drawable.pointerInput { detectDragGestures { log += "dragged" } }
        drawable.pointerInput {
            while (true) {
                awaitLongPress(500.ms)
                log += "long press"
            }
        }
        manager.add(drawable)

        down(50f)
        updateAt(500)
        up(50f)
        assertLogged("long press")

        down(50f)
        move(70f)
        updateAt(1500)
        up(70f)
        assertLogged("dragged")
    }

    @Test
    fun draggingPreventsTheClick() {
        val drawable = addDraggable()
        drawable.onClick += { log += "clicked" }

        down(50f)
        move(70f)
        up(70f)
        assertLogged()

        // stays below the touch slop, and isn't affected by the previous press
        down(50f)
        move(55f)
        up(55f)
        assertLogged("clicked")
    }

    @Test
    fun draggingPreventsClicksOnDrawablesInFront() {
        addDraggable()
        val item = target()
        item.onClick += { log += "item clicked" }
        manager.add(item)

        down(50f)
        move(70f)
        up(70f)
        assertLogged()

        tap(50f)
        assertLogged("item clicked")
    }

    @Test
    fun draggingWithAnotherButtonDoesNotPreventTheClick() {
        val drawable = addDraggable(PointerButton.Right)
        drawable.onClick += { log += "clicked" }

        down(50f, button = PointerButton.Left)
        down(50f, button = PointerButton.Right)
        move(70f)
        up(70f, button = PointerButton.Right)
        assertLogged()

        up(70f, button = PointerButton.Left)
        assertLogged("clicked")
    }

    @Test
    fun longPressesPreventTheClick() {
        val drawable = target()
        drawable.onClick += { log += "clicked" }
        drawable.pointerInput {
            while (true) awaitLongPress(500.ms)
        }
        manager.add(drawable)

        down(50f)
        updateAt(500)
        up(50f)
        assertLogged()

        down(50f)
        updateAt(700)
        up(50f)
        assertLogged("clicked")
    }

    /** Adds a drawable that logs double taps with at most 250ms and 10px in between. */
    private fun addDoubleTappable() {
        val drawable = target()
        drawable.pointerInput {
            while (true) {
                val down = awaitDoubleTap(timeout = 250.ms, touchSlop = 10f)
                log += "double tap at ${down.screenSpacePosition.x.toInt()}"
            }
        }
        manager.add(drawable)
    }

    private fun tap(x: Float, button: PointerButton = PointerButton.Left) {
        down(x, button = button)
        up(x, button = button)
    }

    @Test
    fun doubleTapsAreDetectedOnTheSecondPress() {
        addDoubleTappable()

        tap(50f)
        updateAt(249)
        assertLogged()

        down(55f)
        assertLogged("double tap at 55")
        up(55f)
        assertLogged()
    }

    @Test
    fun slowTapsAreNotADoubleTap() {
        addDoubleTappable()

        tap(50f)
        updateAt(250)
        tap(50f)
        assertLogged()

        // the late tap counts as the first one of the next double tap
        updateAt(400)
        tap(50f)
        assertLogged("double tap at 50")
    }

    @Test
    fun tapsTooFarApartStartANewDoubleTap() {
        addDoubleTappable()

        tap(50f)
        tap(200f)
        assertLogged()

        tap(200f)
        assertLogged("double tap at 200")
    }

    @Test
    fun everyTapBelongsToOnlyOneDoubleTap() {
        addDoubleTappable()

        repeat(3) { tap(50f) }
        assertLogged("double tap at 50")

        tap(50f)
        assertLogged("double tap at 50")
    }

    @Test
    fun doubleTapsNeedTheSameButton() {
        addDoubleTappable()

        tap(50f)
        tap(50f, button = PointerButton.Right)
        assertLogged()

        tap(50f)
        assertLogged("double tap at 50")
    }

    @Test
    fun twoPointersAtOnceAreNotADoubleTap() {
        addDoubleTappable()

        down(50f, pointerId = 1)
        down(55f, pointerId = 2)
        up(55f, pointerId = 2)
        up(50f, pointerId = 1)

        assertLogged()
    }

    @Test
    fun doubleTapsCanTurnIntoADrag() {
        val drawable = target()
        drawable.pointerInput {
            while (true) drag(awaitDoubleTap()) { drawable.position += it.delta }
        }
        manager.add(drawable)

        tap(50f)
        down(50f)
        move(70f)
        up(70f)

        assertAlmostEquals(Vector2(20f, 0f), drawable.position)
    }

    @Test
    fun disposingCancelsTheBlock() {
        val drawable = target()
        drawable.pointerInput {
            try {
                withTimeoutOrNull(100.ms) { awaitPointerUp() }
                log += "finished"
            } finally {
                log += "cleaned up"
            }
        }
        manager.add(drawable)

        manager.remove(drawable)
        assertLogged("cleaned up")

        updateAt(200)
        assertLogged()
    }

    @Test
    fun cancelledBlocksCannotKeepWaiting() {
        val drawable = target()
        drawable.pointerInput {
            try {
                awaitPointerEvent()
            } catch (_: CancellationException) {
                log += "cancelled"
            }
            awaitPointerEvent()
            log += "continued"
        }

        drawable.dispose()

        assertLogged("cancelled")
    }

    @Test
    fun blocksCanDisposeTheirOwnDrawable() {
        val drawable = target()
        drawable.pointerInput {
            awaitPointerDown()
            manager.remove(drawable)
            log += "disposed"
            awaitPointerEvent()
            log += "continued"
        }
        manager.add(drawable)

        down(50f)
        up(50f)

        assertLogged("disposed")
    }

    @Test
    fun dragsCanBeRefusedOnPress() {
        val drawable = target()
        drawable.pointerInput {
            detectDragGestures(
                onStart = {
                    log += "start"
                    if (it.screenSpacePosition.x < 100f) cancelDrag()
                },
            ) { log += "dragged" }
        }
        manager.add(drawable)

        down(50f)
        move(90f)
        up(90f)
        assertLogged("start")

        down(150f)
        move(190f)
        assertLogged("start", "dragged")
    }
}
