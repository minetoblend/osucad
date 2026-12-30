// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

fun <T> watch(source: () -> T, immediate: Boolean = false, callback: (T) -> Unit): Effect {
    var previous: T? = null
    var isFirstRun = true

    return effect {
        val current = source()

        @Suppress("UNCHECKED_CAST")
        val old = if (isFirstRun) current else previous as T
        previous = current

        val shouldRun = when {
            isFirstRun -> immediate
            else -> current != old
        }

        isFirstRun = false

        if (shouldRun)
            untracked { callback(current) }
    }
}

fun <T> watchWithPrevious(
    source: () -> T,
    immediate: Boolean = false,
    callback: (newValue: T, oldValue: T) -> Unit
): Effect {
    var previous: T? = null
    var isFirstRun = true

    return effect {
        val current = source()

        @Suppress("UNCHECKED_CAST")
        val old = if (isFirstRun) current else previous as T
        previous = current

        val shouldRun = when {
            isFirstRun -> immediate
            else -> current != old
        }

        isFirstRun = false

        if (shouldRun)
            untracked { callback(current, old) }
    }
}

fun <T> watch(source: ReadonlyRef<T>, immediate: Boolean = false, callback: (T) -> Unit): Effect =
    watch({ source.value }, immediate, callback)

fun <T> watchWithPrevious(
    source: ReadonlyRef<T>,
    immediate: Boolean = false,
    callback: (newValue: T, oldValue: T) -> Unit
): Effect =
    watchWithPrevious({ source.value }, immediate, callback)
