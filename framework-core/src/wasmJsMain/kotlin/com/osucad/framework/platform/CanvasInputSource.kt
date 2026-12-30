// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.input.InputSource
import com.osucad.framework.input.PointerButton
import com.osucad.framework.input.PointerEvent
import com.osucad.framework.input.PointerEventType
import com.osucad.framework.input.PointerType.*
import com.osucad.framework.math.Vector2
import js.numbers.Bitmask
import js.numbers.contains
import web.device.devicePixelRatio
import web.dom.contextMenuEvent
import web.dom.pointerCancelEvent
import web.dom.pointerDownEvent
import web.dom.pointerMoveEvent
import web.dom.pointerUpEvent
import web.events.addHandler
import web.html.HTMLCanvasElement
import web.mouse.AUXILIARY
import web.mouse.FIFTH
import web.mouse.FOURTH
import web.mouse.MouseButtons
import web.mouse.NONE
import web.mouse.PRIMARY
import web.mouse.SECONDARY
import web.pointer.mouse
import web.pointer.pen
import web.pointer.touch
import web.pointer.PointerEvent as WebPointerEvent
import web.pointer.PointerType as WebPointerType

private class PointerState(
    var buttons: MouseButtons,
    var position: Vector2,
)


class CanvasInputSource(
    val canvas: HTMLCanvasElement
) : InputSource {
    override val onPointerEvent: EventSource<PointerEvent>
        field = Event()

    private val activePointers = HashMap<Int, PointerState>()

    init {
        canvas.style.touchAction = "none"

        canvas.pointerDownEvent.addHandler { event ->
            canvas.setPointerCapture(event.pointerId)

            dispatchSyntheticPointerEvents(event)
        }

        canvas.pointerUpEvent.addHandler { event ->
            dispatchSyntheticPointerEvents(event)
            activePointers.remove(event.pointerId)
        }

        canvas.pointerCancelEvent.addHandler { event ->
            dispatchSyntheticPointerEvents(event)
            activePointers.remove(event.pointerId)
        }

        canvas.pointerMoveEvent.addHandler { event ->
            val lastPosition = activePointers[event.pointerId]?.position
            val state = pointerState(event)
            val position = event.screenSpacePosition

            if (position != lastPosition) {
                onPointerEvent(event.toFrameworkEvent(Move, lastPosition = lastPosition ?: position))
                state.position = position
            }

            dispatchSyntheticPointerEvents(event)
        }

        canvas.contextMenuEvent.addHandler { it.preventDefault() }
    }

    private fun pointerState(event: WebPointerEvent) =
        activePointers.getOrPut(event.pointerId) { PointerState(MouseButtons.NONE, event.screenSpacePosition) }

    // The browser only sends pointerdown for the first button and pointerup for the last one, everything in between
    // is a pointermove. So every event compares the pressed buttons with the last known ones.
    private fun dispatchSyntheticPointerEvents(event: WebPointerEvent) {
        val state = pointerState(event)
        val newlyPressed = event.buttons - state.buttons
        val newlyReleased = state.buttons - event.buttons

        if (MouseButtons.PRIMARY in newlyPressed)
            onPointerEvent(event.toFrameworkEvent(Down, Left))
        if (MouseButtons.SECONDARY in newlyPressed)
            onPointerEvent(event.toFrameworkEvent(Down, Right))
        if (MouseButtons.AUXILIARY in newlyPressed)
            onPointerEvent(event.toFrameworkEvent(Down, Middle))
        if (MouseButtons.FOURTH in newlyPressed)
            onPointerEvent(event.toFrameworkEvent(Down, Back))
        if (MouseButtons.FIFTH in newlyPressed)
            onPointerEvent(event.toFrameworkEvent(Down, Forward))

        if (MouseButtons.PRIMARY in newlyReleased)
            onPointerEvent(event.toFrameworkEvent(Up, Left))
        if (MouseButtons.SECONDARY in newlyReleased)
            onPointerEvent(event.toFrameworkEvent(Up, Right))
        if (MouseButtons.AUXILIARY in newlyReleased)
            onPointerEvent(event.toFrameworkEvent(Up, Middle))
        if (MouseButtons.FOURTH in newlyReleased)
            onPointerEvent(event.toFrameworkEvent(Up, Back))
        if (MouseButtons.FIFTH in newlyReleased)
            onPointerEvent(event.toFrameworkEvent(Up, Forward))

        state.buttons = event.buttons
    }

    private fun WebPointerEvent.toFrameworkEvent(
        type: PointerEventType,
        button: PointerButton? = null,
        lastPosition: Vector2 = screenSpacePosition,
    ) = PointerEvent(
        type = type,
        pointerType = @Suppress("REDUNDANT_ELSE_IN_WHEN")
        when (pointerType) {
            WebPointerType.mouse -> Mouse
            WebPointerType.pen -> Pen
            WebPointerType.touch -> Touch
            else -> Unknown
        },
        button = button,
        pointerId = pointerId,
        screenSpacePosition = screenSpacePosition,
        lastScreenSpacePosition = lastPosition,
    )

    private val WebPointerEvent.screenSpacePosition
        get() = Vector2(
            offsetX.toFloat(),
            offsetY.toFloat()
        ) * devicePixelRatio.toFloat()
}

@Suppress("NOTHING_TO_INLINE")
private inline operator fun <T : Bitmask<T>> T.minus(other: T): T =
    unsafeBitwiseAndNot(this, other)

private fun <T : JsAny> unsafeBitwiseAndNot(a: T, b: T): T =
    js("a & ~b")
