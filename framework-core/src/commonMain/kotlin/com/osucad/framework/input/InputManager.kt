// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.fastForEach

open class InputManager : Container() {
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
    }

    private fun dispatchEvent(event: PointerEvent) {
        val press = when (event.type) {
            Down -> PointerPress(buildPositionalInputQueue(event.screenSpacePosition))
                .also { activePresses[event.key()] = it }

            Up -> activePresses.remove(event.key()) ?: return

            Move -> activePresses.entries.firstOrNull { it.key.pointerId == event.pointerId }?.value
                ?: PointerPress(buildPositionalInputQueue(event.screenSpacePosition))

            Click -> error("Cannot dispatch ${event::class.simpleName}")
        }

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
