// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.className
import com.osucad.framework.utils.fastForEach

open class InputManager : Container() {
    init {
        size = Fill
    }

    private val eventQueue = ArrayDeque<PointerEvent>()

    private val activePresses = LinkedHashMap<PointerKey, PointerPress>()


    fun enqueue(event: PointerEvent) {
        eventQueue.addLast(event)
    }

    private fun buildPositionalInputQueue(position: Vector2): List<Drawable> {
        val queue = mutableListOf<Drawable>()

        children.fastForEach {
            it.buildPositionalInputQueue(position, queue)
        }

        queue.reverse()

        return queue
    }

    override fun update() {
        super.update()

        while (eventQueue.isNotEmpty()) {
            val event = eventQueue.removeFirst()

            dispatchEvent(event)
        }

        updateHover()
    }

    protected open val handleHoverEvents: Boolean get() = true
    private var hoverConsumingDrawable: Drawable? = null
    private var lastMouseEvent: PointerEvent? = null
    private var hoveredDrawablesBacking = mutableListOf<Drawable>()

    private fun updateHover() {
        val lastHoverHandled = hoverConsumingDrawable
        hoverConsumingDrawable = null
        val lastHovered = hoveredDrawablesBacking.toMutableList()
        hoveredDrawablesBacking.clear()

        val last = lastMouseEvent ?: return
        val press = activePresses.entries.firstOrNull { it.key.pointerId == last.pointerId }?.value

        if (handleHoverEvents) {
            val inputQueue = when (last.type) {
                Leave -> emptyList()
                else -> buildPositionalInputQueue(last.screenSpacePosition)
            }

            val event = last.copy(type = Hover, button = null)

            for (drawable in inputQueue) {
                if (press != null && drawable !in press.inputQueue && !drawable.isHovered) continue
                if (!drawable.canReceiveInput()) continue

                hoveredDrawablesBacking.add(drawable)
                lastHovered.remove(drawable)
                if (drawable.isHovered) {
                    if (drawable === lastHoverHandled) {
                        hoverConsumingDrawable = drawable
                        break
                    }
                    continue
                }
                drawable.isHovered = true
                event.target = drawable
                drawable.handle(event)
                if (event.shouldStopPropagation) {
                    hoverConsumingDrawable = drawable
                    break
                }
            }
        }

        for (drawable in lastHovered) {
            val event = last.copy(type = HoverLost, button = null)

            drawable.isHovered = false
            if (drawable.isDisposed) continue

            event.target = drawable
            drawable.handle(event)
        }
    }

    private fun dispatchEvent(event: PointerEvent) {
        val press = when (event.type) {
            Leave -> {
                if (event.pointerType == Mouse || event.pointerType == Pen)
                    lastMouseEvent = event
                return
            }

            Down -> PointerPress(buildPositionalInputQueue(event.screenSpacePosition))
                .also { activePresses[event.key()] = it }

            Up -> activePresses.remove(event.key()) ?: return

            Move -> activePresses.entries.firstOrNull { it.key.pointerId == event.pointerId }?.value
                ?: PointerPress(buildPositionalInputQueue(event.screenSpacePosition))

            Click, Hover, HoverLost -> error("Cannot dispatch ${event.className}")
        }

        if (event.pointerType == Mouse || event.pointerType == Pen)
            lastMouseEvent = event

        event.press = press

        for (i in press.inputQueue.indices) {
            val drawable = press.inputQueue[i]

            if (!drawable.canReceiveInput())
                continue

            event.target = drawable
            drawable.handle(event)

            if (event.shouldStopPropagation) {
                if (event.type == Down)
                    press.inputQueue = press.inputQueue.take(i + 1)

                break
            }
        }

        if (event.type == Up && event.button == Left && !press.clickPrevented)
            dispatchClick(event, press.inputQueue)
    }

    private fun dispatchClick(event: PointerEvent, inputQueue: List<Drawable>) {
        val click = event.copy(type = Click)

        inputQueue.fastForEach { drawable ->
            if (!drawable.canReceiveInput() || !drawable.globallyVisible) return@fastForEach
            if (click.screenSpacePosition !in drawable) return@fastForEach

            click.target = drawable
            drawable.onClick?.handle(click)

            if (click.shouldStopPropagation) return
        }
    }

    private fun Drawable.canReceiveInput() = !isDisposed && isRootedAt(this@InputManager)

    private fun PointerEvent.key() = PointerKey(pointerId, button!!)

    private data class PointerKey(val pointerId: Int, val button: PointerButton)
}

class PointerPress internal constructor(
    internal var inputQueue: List<Drawable>,
) {
    internal var clickPrevented = false
}
