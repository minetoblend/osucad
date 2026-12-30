// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import kotlin.jvm.JvmInline

@JvmInline
value class ReactiveFlags private constructor(private val value: Int) {
    operator fun plus(other: ReactiveFlags) = ReactiveFlags(value or other.value)
    operator fun minus(other: ReactiveFlags) = ReactiveFlags(value and other.value.inv())
    operator fun contains(other: ReactiveFlags) = (value and other.value) == other.value
    infix fun and(other: ReactiveFlags) = ReactiveFlags(value and other.value)

    fun hasAny(mask: ReactiveFlags) = (value and mask.value) != 0
    fun hasNone(mask: ReactiveFlags) = (value and mask.value) == 0

    companion object {
        val None = ReactiveFlags(0)
        val Mutable = ReactiveFlags(1)
        val Watching = ReactiveFlags(1 shl 1)
        val RecursedCheck = ReactiveFlags(1 shl 2)
        val Recursed = ReactiveFlags(1 shl 3)
        val Dirty = ReactiveFlags(1 shl 4)
        val Pending = ReactiveFlags(1 shl 5)
        val HasChildEffect = ReactiveFlags(1 shl 6)

        val Stale = Dirty + Pending
        val Recursion = RecursedCheck + Recursed
    }
}
