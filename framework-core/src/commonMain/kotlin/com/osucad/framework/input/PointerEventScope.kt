// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Drawable
import kotlin.coroutines.*

@RestrictsSuspension
interface PointerEventScope {
    suspend fun awaitPointerEvent(): PointerEvent
}

suspend inline fun PointerEventScope.awaitPointerEvent(predicate: (PointerEvent) -> Boolean): PointerEvent {
    while (true) {
        val event = awaitPointerEvent()
        if (predicate(event)) {
            return event
        }
    }
}

suspend fun PointerEventScope.awaitPointerDown(button: PointerButton? = null): PointerEvent =
    awaitPointerEvent { it.type == Down && (button == null || it.button == button) }

suspend fun PointerEventScope.awaitPointerUp(button: PointerButton? = null): PointerEvent =
    awaitPointerEvent { it.type == Up && (button == null || it.button == button) }

class DragScope {
    internal var cancelled: Boolean = false

    fun cancelDrag() {
        cancelled = true
    }
}

suspend fun PointerEventScope.drag(
    down: PointerEvent,
    onDrag: DragScope.(PointerEvent) -> Unit,
) {
    val scope = DragScope()

    while (true) {
        val evt = awaitPointerEvent()
        if (evt.pointerId != down.pointerId) continue

        when (evt.type) {
            Move -> {
                with(scope) { onDrag(evt) }
                if (scope.cancelled) return
            }

            Up if evt.button == down.button -> return

            else -> Unit
        }
    }
}

suspend fun PointerEventScope.detectDragGestures(
    button: PointerButton? = Left,
    touchSlopDistance: Float = 10f,
    onStart: DragScope.(PointerEvent) -> Unit = {},
    onDrag: DragScope.(PointerEvent) -> Unit,
) {
    while (true) {
        val down = awaitPointerDown(button = button).also { it.consume() }
        val scope = DragScope()

        scope.onStart(down)
        if (scope.cancelled)
            continue

        val firstMove = awaitTouchSlop(down, touchSlopDistance) ?: continue

        scope.onDrag(
            firstMove.copy(
                type = Move,
                lastScreenSpacePosition = down.screenSpacePosition
            ).also {
                it.target = down.target
            }
        )

        if (scope.cancelled)
            continue

        drag(down, onDrag)
    }
}

suspend fun PointerEventScope.awaitTouchSlop(down: PointerEvent, threshold: Float): PointerEvent? =
    awaitPointerEvent { (val type, val button, val screenSpacePosition, val pointerId) ->
        if (pointerId != down.pointerId)
            return@awaitPointerEvent false

        if (type == Up && button == down.button)
            return null

        type == Move && screenSpacePosition distanceTo down.screenSpacePosition >= threshold
    }

internal class PointerEventScopeImpl(
    val block: suspend PointerEventScope.() -> Unit
) : PointerEventScope {
    private var continuation: Continuation<PointerEvent>? = null

    override suspend fun awaitPointerEvent(): PointerEvent {
        @Suppress("SuspendCoroutineLacksCancellationGuarantees")
        return suspendCoroutine { continuation = it }
    }

    fun resume(event: PointerEvent) {
        continuation?.let {
            continuation = null
            it.resume(event)
        }
    }

    fun start() {
        val completion = Continuation(EmptyCoroutineContext) { it.getOrThrow() }

        block.startCoroutine(this, completion)
    }
}

fun Drawable.pointerInput(block: suspend PointerEventScope.() -> Unit) {
    val scope = PointerEventScopeImpl(block)
    scope.start()

    onPointerEvent += { event ->
        val cloned = event.copy()
        cloned.target = this
        scope.resume(cloned)
        if (cloned.isConsumed)
            event.consume()
    }
}