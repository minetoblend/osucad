// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

import kotlin.jvm.JvmInline
import kotlin.time.Duration

@JvmInline
value class Milliseconds(val value: Double) {
    companion object {
        val Zero = Milliseconds(0.0)

        val MinValue = Milliseconds(-Double.MAX_VALUE)
        val MaxValue = Milliseconds(Double.MAX_VALUE)
    }

    operator fun plus(other: Milliseconds): Milliseconds = Milliseconds(value + other.value)
    operator fun minus(other: Milliseconds): Milliseconds = Milliseconds(value - other.value)

    operator fun times(other: Double): Milliseconds = Milliseconds(value * other)
    operator fun times(other: Float): Milliseconds = Milliseconds(value * other)
    operator fun times(other: Int): Milliseconds = Milliseconds(value * other)

    operator fun div(other: Double): Milliseconds = Milliseconds(value / other)
    operator fun div(other: Float): Milliseconds = Milliseconds(value / other)
    operator fun div(other: Int): Milliseconds = Milliseconds(value / other)

    operator fun rem(other: Milliseconds): Milliseconds = Milliseconds(value % other.value)
    operator fun compareTo(other: Milliseconds): Int = value.compareTo(other.value)

    operator fun unaryMinus(): Milliseconds = Milliseconds(-value)
}

val Double.ms get() = Milliseconds(this)
val Float.ms get() = Milliseconds(this.toDouble())
val Int.ms get() = Milliseconds(this.toDouble())

fun Duration.toMilliseconds(): Milliseconds = Milliseconds(toDouble(MILLISECONDS))
