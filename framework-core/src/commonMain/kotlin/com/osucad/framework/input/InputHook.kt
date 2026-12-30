// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.utils.fastForEach

typealias InputHandler<T> = (T) -> Unit

class InputHook<T : InputEvent> internal constructor(
    private val handlers: List<InputHandler<T>> = emptyList(),
) {
    fun handle(event: T) {
        handlers.fastForEach {
            if (event.isConsumed) return

            it.invoke(event)
        }
    }

    infix fun with(handler: InputHandler<T>): InputHook<T> = InputHook(handlers + handler)

    infix fun without(handler: InputHandler<T>): InputHook<T>? {
        val remaining = handlers - handler
        return when {
            remaining.isEmpty() -> null
            else -> InputHook(remaining)
        }
    }
}

operator fun <T : InputEvent> InputHook<T>?.plus(handler: InputHandler<T>): InputHook<T> = when (this) {
    null -> InputHook([handler])
    else -> this with handler
}

operator fun <T : InputEvent> InputHook<T>?.minus(handler: InputHandler<T>): InputHook<T>? = when (this) {
    null -> null
    else -> this without handler
}
