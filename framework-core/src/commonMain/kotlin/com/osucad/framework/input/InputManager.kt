// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.fastForEach

open class InputManager : Container() {
    private val queue = ArrayDeque<PointerEvent>()

    fun enqueue(event: PointerEvent) {
        queue.addLast(event)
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

        while (queue.isNotEmpty()) {
            val event = queue.removeFirst()

            dispatchEvent(event)
        }
    }

    private val pointerDownInputQueues = LinkedHashMap<PointerKey, List<Drawable>>()

    private fun dispatchEvent(event: PointerEvent) {
        val inputQueue = when (event.type) {
            Down -> buildPositionalInputQueue(event.screenSpacePosition)
                .also { pointerDownInputQueues[event.key()] = it }

            Up -> pointerDownInputQueues.remove(event.key()) ?: return

            Move -> pointerDownInputQueues.entries.firstOrNull { it.key.pointerId == event.pointerId }?.value
                ?: buildPositionalInputQueue(event.screenSpacePosition)
        }

        for (i in inputQueue.indices) {
            val drawable = inputQueue[i]

            if (drawable.isDisposed || !drawable.isRootedAt(this))
                continue

            event.target = drawable
            drawable.onPointerEvent?.handle(event)

            if (event.shouldStop) {
                if (event.type == Down)
                    pointerDownInputQueues[event.key()] = inputQueue.take(i + 1)

                break
            }
        }
    }

    private fun PointerEvent.key() = PointerKey(pointerId, button!!)

    private data class PointerKey(val pointerId: Int, val button: PointerButton)
}
