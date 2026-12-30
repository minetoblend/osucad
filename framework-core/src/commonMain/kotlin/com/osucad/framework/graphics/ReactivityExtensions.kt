// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.input.PointerEvent
import com.osucad.framework.input.minus
import com.osucad.framework.input.plus
import com.osucad.framework.reactivity.AsyncComputed
import com.osucad.framework.reactivity.ReadonlyRef
import com.osucad.framework.reactivity.Ref
import com.osucad.framework.reactivity.computedAsync
import com.osucad.framework.reactivity.onScopeDispose
import kotlinx.coroutines.CoroutineScope

fun Drawable.useHovered(): ReadonlyRef<Boolean> {
    requestsPositionalInput = true

    val hovered = Ref(isHovered)

    val hoverHandler = { _: PointerEvent -> hovered.value = true }
    val hoverLostHandler = { _: PointerEvent -> hovered.value = false }

    onHover += hoverHandler
    onHoverLost += hoverLostHandler

    onScopeDispose {
        onHover -= hoverHandler
        onHoverLost -= hoverLostHandler
    }

    return hovered
}

context(drawable: Drawable)
fun <T> computedAsync(
    initialValue: T,
    block: suspend CoroutineScope.() -> T,
): AsyncComputed<T> = computedAsync(drawable.coroutineScope, initialValue, block)
