// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.timing.Milliseconds
import com.osucad.framework.timing.Scheduler
import com.osucad.framework.timing.ms
import com.osucad.framework.timing.toMilliseconds
import kotlinx.coroutines.CancellationException
import kotlin.coroutines.*
import kotlin.onFailure
import kotlin.time.Duration

@RestrictsSuspension
interface PointerEventScope {
    suspend fun awaitPointerEvent(): PointerEvent

    suspend fun <T> withTimeoutOrNull(duration: Milliseconds, block: suspend PointerEventScope.() -> T): T?
}

suspend fun <T> PointerEventScope.withTimeoutOrNull(duration: Duration, block: suspend PointerEventScope.() -> T): T? =
    withTimeoutOrNull(duration.toMilliseconds(), block)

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
    shouldStopPropagation: Boolean = true,
    onStart: DragScope.(PointerEvent) -> Unit = {},
    onDrag: DragScope.(PointerEvent) -> Unit,
) {
    while (true) {
        val down = awaitPointerDown(button = button)
        if (shouldStopPropagation)
            down.stopPropagation()

        val scope = DragScope()

        scope.onStart(down)
        if (scope.cancelled)
            continue

        val firstMove = awaitTouchSlop(down, touchSlopDistance) ?: continue

        down.preventClick()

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

suspend fun PointerEventScope.awaitLongPress(
    duration: Milliseconds,
    button: PointerButton = Left,
    touchSlop: Float = 10f,
): PointerEvent {
    while (true) {
        val down = awaitPointerDown(button = button)

        val canceledBy = withTimeoutOrNull(duration) {
            awaitPointerEvent {
                when {
                    it.pointerId != down.pointerId -> false
                    it.screenSpacePosition distanceTo down.screenSpacePosition >= touchSlop -> true
                    it.type == Up && it.button == down.button -> true
                    else -> false
                }
            }
        }

        if (canceledBy == null)
            return down.also { down.preventClick() }
    }
}

suspend fun PointerEventScope.awaitLongPress(
    duration: Duration,
    button: PointerButton = Left,
    touchSlop: Float = 10f,
): PointerEvent = awaitLongPress(duration.toMilliseconds(), button, touchSlop)

suspend fun PointerEventScope.awaitDoubleTap(
    timeout: Milliseconds = 250.ms,
    button: PointerButton = Left,
    touchSlop: Float = 10f,
): PointerEvent {
    var first = awaitPointerDown(button)
    while (true) {
        val second = withTimeoutOrNull(timeout) {
            awaitPointerUp(button)
            awaitPointerDown(button)
        }

        first = when {
            second == null -> awaitPointerDown(button)
            second.screenSpacePosition distanceTo first.screenSpacePosition < touchSlop -> return second
            else -> second
        }
    }
}

suspend fun PointerEventScope.awaitDoubleTap(
    timeout: Duration,
    button: PointerButton = Left,
    touchSlop: Float = 10f,
): PointerEvent = awaitDoubleTap(timeout.toMilliseconds(), button, touchSlop)

suspend fun PointerEventScope.awaitTouchSlop(down: PointerEvent, threshold: Float): PointerEvent? =
    awaitPointerEvent { (val type, val button, val screenSpacePosition, val pointerId) ->
        if (pointerId != down.pointerId)
            return@awaitPointerEvent false

        if (type == Up && button == down.button)
            return null

        type == Move && screenSpacePosition distanceTo down.screenSpacePosition >= threshold
    }

internal class PointerEventScopeImpl(
    val block: suspend PointerEventScope.() -> Unit,
    val scheduler: Scheduler,
) : PointerEventScope {
    private var cancelled = false

    fun cancel() {
        if (cancelled) return
        cancelled = true

        continuation?.let {
            continuation = null
            it.resumeWithException(PointerInputCancelledException())
        }
    }

    private var continuation: Continuation<PointerEvent>? = null

    override suspend fun awaitPointerEvent(): PointerEvent {
        if (cancelled) throw PointerInputCancelledException()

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
        val completion = Continuation<Unit>(EmptyCoroutineContext) { result ->
            result.onFailure { if (it !is PointerInputCancelledException) throw it }
        }

        block.startCoroutine(this, completion)
    }

    override suspend fun <T> withTimeoutOrNull(duration: Milliseconds, block: suspend PointerEventScope.() -> T): T? {
        val timeout = PointerTimeoutException()
        val task = scheduler.addDelayed(duration) {
            continuation?.let {
                continuation = null
                it.resumeWithException(timeout)
            }
        }

        return try {
            block()
        } catch (e: PointerTimeoutException) {
            if (e !== timeout) throw e
            null
        } finally {
            task.cancel()
        }
    }
}

fun Drawable.pointerInput(
    scheduler: Scheduler = this.scheduler,
    block: suspend PointerEventScope.() -> Unit
) {
    val scope = PointerEventScopeImpl(block, scheduler)
    scope.start()

    onPointerEvent += { event ->
        val cloned = event.copy()
        cloned.target = this
        scope.resume(cloned)
        event.copyFlags(cloned)
    }

    onDispose += { scope.cancel() }
}

class PointerTimeoutException : CancellationException("Pointer timeout")

class PointerInputCancelledException : CancellationException("Pointer input cancelled")
