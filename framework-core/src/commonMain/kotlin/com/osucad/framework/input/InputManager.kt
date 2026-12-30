// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.fastForEach

open class InputManager : Container() {
    private val eventQueue = ArrayDeque<PointerEvent>()
    private val pointerDownInputQueues = LinkedHashMap<PointerKey, List<Drawable>>()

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
        val inputQueue = when (event.type) {
            Down -> buildPositionalInputQueue(event.screenSpacePosition)
                .also { pointerDownInputQueues[event.key()] = it }

            Up -> pointerDownInputQueues.remove(event.key()) ?: return

            Move -> pointerDownInputQueues.entries.firstOrNull { it.key.pointerId == event.pointerId }?.value
                ?: buildPositionalInputQueue(event.screenSpacePosition)

            Click -> error("Cannot dispatch ${event::class.simpleName}")
        }

        for (i in inputQueue.indices) {
            val drawable = inputQueue[i]

            if (!drawable.canReceiveInput())
                continue

            event.target = drawable
            drawable.handle(event)

            if (event.shouldStopPropagation) {
                if (event.type == Down)
                    pointerDownInputQueues[event.key()] = inputQueue.take(i + 1)

                break
            }
        }

        if (event.type == Up && event.button == Left)
            dispatchClick(event, inputQueue)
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
