// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.events.Event
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.assertAlmostEquals
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InputManagerTest {
    private val log = mutableListOf<String>()

    private val manager = InputManager().apply { loadForTest() }

    /** A 100x100 drawable that logs the events it receives, and consumes those of type [consumes]. */
    private inner class Target(
        private val name: String,
        x: Float = 0f,
        consumes: PointerEventType? = null,
    ) : Drawable() {
        init {
            position = Vector2(x, 0f)
            size = LayoutSize.Fixed(100f, 100f)
            onPointerEvent += { event ->
                log += "$name ${event.type}"
                if (event.type == consumes) event.consume()
            }
        }
    }

    private fun Drawable.loadForTest() = load(FramedClock(ManualClock()), MutableDependencyContainer())

    private fun event(
        type: PointerEventType,
        x: Float,
        y: Float = 50f,
        pointerId: Int = 0,
        button: PointerButton? = null,
    ) = PointerEvent(type, Vector2(x, y), pointerId = pointerId, button = button)

    private fun send(vararg events: PointerEvent) {
        for (event in events) manager.enqueue(event)
        manager.updateSubTree()
    }

    private fun down(x: Float, pointerId: Int = 0, button: PointerButton = PointerButton.Left) =
        send(event(PointerEventType.Down, x, pointerId = pointerId, button = button))

    private fun up(x: Float, pointerId: Int = 0, button: PointerButton = PointerButton.Left) =
        send(event(PointerEventType.Up, x, pointerId = pointerId, button = button))

    private fun move(x: Float, pointerId: Int = 0) =
        send(event(PointerEventType.Move, x, pointerId = pointerId))

    /** Checks what was logged since the last call. */
    private fun assertReceived(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun frontmostDrawablesComeFirst() {
        val container = Container()
        container.size = LayoutSize.Fixed(100f, 100f)
        container.onPointerEvent += { log += "container ${it.type}" }
        container.children = listOf(Target("b"), Target("c"))
        manager.children = listOf(Target("a"), container, Target("d"))

        move(50f)

        assertReceived("d Move", "c Move", "b Move", "container Move", "a Move")
    }

    @Test
    fun onlyVisibleDrawablesUnderThePointerReceiveEvents() {
        val hidden = Target("hidden")
        val hiddenParent = Container()
        hiddenParent.add(Target("hidden child"))
        manager.children = listOf(Target("a"), Target("b", x = 200f), hidden, hiddenParent)
        hidden.visible = false
        hiddenParent.visible = false

        move(50f)
        assertReceived("a Move")

        move(150f)
        assertReceived()

        move(250f)
        assertReceived("b Move")
    }

    @Test
    fun childrenOutsideTheirParentReceiveEvents() {
        val parent = Container()
        parent.size = LayoutSize.Fixed(10f, 10f)
        parent.add(Target("a", x = 200f))
        manager.add(parent)

        move(250f)

        assertReceived("a Move")
    }

    @Test
    fun handlersCanBeAddedAfterTheDrawable() {
        val child = Container()
        child.size = LayoutSize.Fixed(100f, 100f)
        val parent = Container()
        parent.add(child)
        manager.add(parent)

        child.onPointerEvent += { log += "child ${it.type}" }
        move(50f)

        assertReceived("child Move")
    }

    @Test
    fun consumingStopsPropagation() {
        manager.children = listOf(Target("a"), Target("b", consumes = PointerEventType.Move))

        move(50f)

        assertReceived("b Move")
    }

    @Test
    fun eventsAreHandledInOrder() {
        manager.add(Target("a"))

        send(
            event(PointerEventType.Move, 50f),
            event(PointerEventType.Down, 50f, button = PointerButton.Left),
            event(PointerEventType.Up, 50f, button = PointerButton.Left),
        )

        assertReceived("a Move", "a Down", "a Up")
    }

    @Test
    fun positionsAreRelativeToTheTarget() {
        val positions = mutableListOf<Vector2>()
        val child = Target("a", x = 5f)
        child.onPointerEvent += {
            positions += it.position
            positions += it.localPosition
        }
        val parent = Container()
        parent.position = Vector2(10f, 20f)
        parent.scale = Vector2(2f, 2f)
        parent.add(child)
        manager.add(parent)

        send(event(PointerEventType.Move, x = 50f, y = 60f))

        assertEquals(2, positions.size)
        assertAlmostEquals(Vector2(20f, 20f), positions[0])
        assertAlmostEquals(Vector2(15f, 20f), positions[1])
    }

    @Test
    fun deltasAreInParentSpace() {
        val deltas = mutableListOf<Vector2>()
        val child = Target("a")
        // must not affect the delta, unlike the scale of the parent
        child.scale = Vector2(4f, 4f)
        child.onPointerEvent += {
            deltas += it.screenSpaceDelta
            deltas += it.delta
        }
        val parent = Container()
        parent.position = Vector2(10f, 20f)
        parent.scale = Vector2(2f, 2f)
        parent.add(child)
        manager.add(parent)

        send(
            PointerEvent(
                PointerEventType.Move,
                screenSpacePosition = Vector2(50f, 60f),
                lastScreenSpacePosition = Vector2(40f, 64f),
                pointerId = 0,
            ),
            event(PointerEventType.Down, x = 50f, y = 60f, button = PointerButton.Left),
        )

        assertEquals(4, deltas.size)
        assertAlmostEquals(Vector2(10f, -4f), deltas[0])
        assertAlmostEquals(Vector2(5f, -2f), deltas[1])
        assertAlmostEquals(Vector2.Zero, deltas[2])
        assertAlmostEquals(Vector2.Zero, deltas[3])
    }

    @Test
    fun pressedDrawablesKeepReceivingEvents() {
        manager.children = listOf(Target("a"), Target("b", x = 200f))

        down(50f)
        move(250f)
        up(250f)
        assertReceived("a Down", "a Move", "a Up")

        move(250f)
        assertReceived("b Move")
    }

    @Test
    fun unconsumedPressesAreReleasedEverywhere() {
        manager.children = listOf(Target("a"), Target("b", consumes = PointerEventType.Up))

        down(50f)
        up(50f)

        assertReceived("b Down", "a Down", "b Up", "a Up")
    }

    @Test
    fun drawablesBehindTheConsumerDoNotTakePartInThePress() {
        manager.children = listOf(
            Target("a"),
            Target("b", consumes = PointerEventType.Down),
            Target("c"),
        )

        down(50f)
        move(50f)
        up(50f)

        assertReceived("c Down", "b Down", "c Move", "b Move", "c Up", "b Up")
    }

    @Test
    fun releasesWithoutAPressAreIgnored() {
        manager.add(Target("a"))

        up(50f)
        assertReceived()

        down(50f)
        up(50f, button = PointerButton.Right)
        assertReceived("a Down")
    }

    @Test
    fun pointersArePressedIndependently() {
        manager.children = listOf(Target("a"), Target("b", x = 200f))

        down(50f, pointerId = 1)
        down(250f, pointerId = 2)
        assertReceived("a Down", "b Down")

        move(150f, pointerId = 2)
        move(150f, pointerId = 1)
        assertReceived("b Move", "a Move")

        up(150f, pointerId = 1)
        move(150f, pointerId = 2)
        up(150f, pointerId = 2)
        assertReceived("a Up", "b Move", "b Up")
    }

    @Test
    fun movesFollowTheFirstPressedButton() {
        manager.children = listOf(Target("a"), Target("b", x = 200f))

        down(50f, button = PointerButton.Left)
        down(250f, button = PointerButton.Right)
        move(150f)
        assertReceived("a Down", "b Down", "a Move")

        up(150f, button = PointerButton.Left)
        move(150f)
        up(150f, button = PointerButton.Right)
        assertReceived("a Up", "b Move", "b Up")
    }

    @Test
    fun drawablesRemovedDuringAPressAreSkipped() {
        val removed = Target("removed")
        val parent = Container()
        parent.add(Target("child"))
        manager.children = listOf(Target("a"), removed, parent)

        down(50f)
        assertReceived("child Down", "removed Down", "a Down")

        manager.remove(removed)
        // not disposed, and the child itself still has a parent
        manager.remove(parent, disposeImmediately = false)
        up(50f)

        assertReceived("a Up")
    }

    @Test
    fun drawablesHiddenDuringAPressAreStillReleased() {
        val target = Target("a")
        target.onClick += { log += "a clicked" }
        manager.add(target)

        down(50f)
        target.visible = false
        up(50f)

        assertReceived("a Down", "a Up")
    }

    @Test
    fun drawablesCanRemoveThemselvesWhileHandlingAnEvent() {
        val front = Target("front")
        front.onPointerEvent += { manager.remove(front) }
        manager.children = listOf(Target("back"), front)

        down(50f)
        up(50f)

        assertReceived("front Down", "back Down", "back Up")
    }

    /** A 100x100 drawable that only has a click handler. */
    private fun clickable(name: String, x: Float = 0f, consumes: Boolean = false): Container {
        val drawable = Container()
        drawable.position = Vector2(x, 0f)
        drawable.size = LayoutSize.Fixed(100f, 100f)
        drawable.onClick += {
            log += "$name ${it.type}"
            if (consumes) it.consume()
        }
        return drawable
    }

    @Test
    fun specificHandlersOnlyReceiveTheirType() {
        val target = Container()
        target.size = LayoutSize.Fixed(100f, 100f)
        target.onPointerDown += { log += "down handler ${it.type}" }
        target.onPointerMove += { log += "move handler ${it.type}" }
        target.onPointerUp += { log += "up handler ${it.type}" }
        manager.add(target)

        down(50f)
        move(50f)
        up(50f)

        assertReceived("down handler Down", "move handler Move", "up handler Up")
    }

    @Test
    fun specificHandlersRunAfterTheGeneralOne() {
        val target = Target("general", consumes = PointerEventType.Down)
        target.onPointerDown += { log += "specific Down" }
        target.onPointerMove += { log += "specific Move" }
        manager.add(target)

        move(50f)
        assertReceived("general Move", "specific Move")

        down(50f)
        assertReceived("general Down")
    }

    @Test
    fun consumingInASpecificHandlerStopsPropagation() {
        val front = Container()
        front.size = LayoutSize.Fixed(100f, 100f)
        front.onPointerDown += { it.consume() }
        manager.children = listOf(Target("back"), front)

        down(50f)
        up(50f)

        assertReceived()
    }

    @Test
    fun stoppingPropagationOnlyAffectsOtherDrawables() {
        val front = Container()
        front.size = LayoutSize.Fixed(100f, 100f)
        front.onPointerEvent += {
            log += "first ${it.type}"
            it.stopPropagation()
        }
        front.onPointerEvent += { log += "second ${it.type}" }
        front.onPointerDown += { log += "specific ${it.type}" }
        manager.children = listOf(Target("back"), front)

        down(50f)
        assertReceived("first Down", "second Down", "specific Down")

        // the drawable behind doesn't take part in the press either
        up(50f)
        assertReceived("first Up", "second Up")
    }

    @Test
    fun releasesCannotBeStopped() {
        val front = Container()
        front.size = LayoutSize.Fixed(100f, 100f)
        front.onPointerEvent += {
            if (it.type == PointerEventType.Up) {
                it.consume()
                it.stopPropagation()
                log += "front Up, consumed: ${it.isConsumed}"
            }
        }
        front.onPointerUp += { log += "front specific Up" }
        manager.children = listOf(Target("back"), front)

        down(50f)
        up(50f)

        assertReceived("back Down", "front Up, consumed: false", "front specific Up", "back Up")
    }

    @Test
    fun clicksAreSentAfterEveryRelease() {
        val front = Target("front")
        front.onClick += { log += "front clicked" }
        manager.children = listOf(Target("back"), front)

        down(50f)
        assertReceived("front Down", "back Down")

        up(50f)
        // the general handler doesn't see the click
        assertReceived("front Up", "back Up", "front clicked")
    }

    @Test
    fun clicksCanBePreventedUntilTheRelease() {
        for (type in listOf(PointerEventType.Down, PointerEventType.Move, PointerEventType.Up)) {
            val front = clickable("front")
            front.onPointerEvent += { if (it.type == type) it.preventClick() }
            manager.children = listOf(clickable("back"), front)

            down(50f)
            move(50f)
            up(50f)

            assertReceived()
        }
    }

    @Test
    fun preventingAClickWhileHoveringHasNoEffect() {
        val target = clickable("a")
        target.onPointerMove += { it.preventClick() }
        manager.add(target)

        move(50f)
        down(50f)
        up(50f)

        assertReceived("a Click")
    }

    @Test
    fun clicksPropagateUntilConsumed() {
        manager.children = listOf(
            clickable("a"),
            clickable("b", consumes = true),
            clickable("c"),
        )

        down(50f)
        up(50f)

        assertReceived("c Click", "b Click")
    }

    @Test
    fun clicksNeedPressAndReleaseOnTheSameDrawable() {
        manager.children = listOf(clickable("a"), clickable("b", x = 200f))

        down(50f)
        up(250f)
        assertReceived()

        // leaving in between is fine
        down(50f)
        move(250f)
        up(60f)
        assertReceived("a Click")
    }

    @Test
    fun onlyTheLeftButtonClicks() {
        manager.add(clickable("a"))

        for (button in PointerButton.entries) {
            down(50f, button = button)
            up(50f, button = button)
        }

        assertReceived("a Click")
    }

    @Test
    fun drawablesBehindTheConsumerOfThePressAreNotClicked() {
        manager.children = listOf(clickable("a"), Target("b", consumes = PointerEventType.Down))

        down(50f)
        up(50f)

        assertReceived("b Down", "b Up")
    }

    @Test
    fun consumingTheReleaseDoesNotPreventTheClick() {
        manager.children = listOf(clickable("a"), Target("b", consumes = PointerEventType.Up))

        down(50f)
        up(50f)

        assertReceived("b Down", "b Up", "a Click")
    }

    @Test
    fun drawablesRemovedOrHiddenByTheReleaseAreNotClicked() {
        val removed = clickable("removed")
        removed.onPointerUp += { manager.remove(removed) }
        val hidden = clickable("hidden")
        val hiddenParent = Container()
        hiddenParent.add(hidden)
        hidden.onPointerUp += { hiddenParent.visible = false }
        manager.children = listOf(clickable("a"), removed, hiddenParent)

        down(50f)
        up(50f)

        assertReceived("a Click")
    }

    @Test
    fun clickPositionsAreRelativeToTheTarget() {
        val positions = mutableListOf<Vector2>()
        val target = clickable("a", x = 20f)
        target.onClick += {
            positions += it.position
            positions += it.localPosition
        }
        manager.add(target)

        down(50f)
        up(60f)

        assertEquals(2, positions.size)
        assertAlmostEquals(Vector2(60f, 50f), positions[0])
        assertAlmostEquals(Vector2(40f, 50f), positions[1])
    }

    @Test
    fun pressesAndReleasesNeedAButton() {
        assertFailsWith<IllegalStateException> { event(PointerEventType.Down, 0f) }
        assertFailsWith<IllegalStateException> { event(PointerEventType.Up, 0f) }
    }

    @Test
    fun rootInputManagerReceivesEventsFromItsSource() {
        val source = object : InputSource {
            override val onPointerEvent = Event<PointerEvent>()
        }
        val root = RootInputManager(source)
        root.add(Target("a"))
        root.loadForTest()

        // only subscribes on the first update
        source.onPointerEvent(event(PointerEventType.Move, 50f))
        root.updateSubTree()
        assertReceived()

        source.onPointerEvent(event(PointerEventType.Move, 50f))
        assertReceived()
        root.updateSubTree()
        assertReceived("a Move")
    }
}
