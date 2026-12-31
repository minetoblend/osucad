// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class Vector2(
    val x: Float,
    val y: Float,
) {
    companion object {
        val Zero = Vector2(0f, 0f)
        val One = Vector2(1f, 1f)

        val TopLeft = Vector2(0f, 0f)
        val TopCenter = Vector2(0.5f, 0f)
        val TopRight = Vector2(1f, 0f)
        val CenterLeft = Vector2(0f, 0.5f)
        val Center = Vector2(0.5f, 0.5f)
        val CenterRight = Vector2(1f, 0.5f)
        val BottomLeft = Vector2(0f, 1f)
        val BottomCenter = Vector2(0.5f, 1f)
        val BottomRight = Vector2(1f, 1f)
    }

    constructor() : this(0f, 0f)
    constructor(xy: Float) : this(xy, xy)
    constructor(x: Int, y: Int) : this(x.toFloat(), y.toFloat())
    constructor(xy: Int) : this(xy, xy)

    operator fun unaryMinus() = Vector2(-x, -y)
    operator fun plus(v: Vector2) = Vector2(x + v.x, y + v.y)
    operator fun minus(v: Vector2) = Vector2(x - v.x, y - v.y)
    operator fun times(v: Vector2) = Vector2(x * v.x, y * v.y)
    operator fun div(v: Vector2) = Vector2(x / v.x, y / v.y)
    operator fun times(f: Float) = Vector2(x * f, y * f)
    operator fun div(f: Float) = Vector2(x / f, y / f)
    operator fun times(i: Int) = Vector2(x * i, y * i)
    operator fun div(i: Int) = Vector2(x / i, y / i)

    val xx: Vector2 get() = Vector2(x, x)
    val xy: Vector2 get() = Vector2(x, y)
    val yy: Vector2 get() = Vector2(y, y)
    val yx: Vector2 get() = Vector2(y, x)

    val length: Float get() = sqrt(x * x + y * y)
    val lengthSquared: Float get() = x * x + y * y

    infix fun distanceTo(v: Vector2): Float {
        val dx = x - v.x
        val dy = y - v.y
        return sqrt(dx * dx + dy * dy)
    }

    infix fun distanceToSquared(v: Vector2): Float {
        val dx = x - v.x
        val dy = y - v.y
        return dx * dx + dy * dy
    }

    infix fun dot(v: Vector2) = x * v.x + y * v.y

    fun componentWiseMin() = min(x, y)
    fun componentWiseMax() = max(x, y)

    fun roundToVector2I() = Vector2I(
        x.roundToInt(),
        y.roundToInt(),
    )
}

operator fun Float.times(v: Vector2) = Vector2(this * v.x, this * v.y)
operator fun Int.times(v: Vector2) = Vector2(this * v.x, this * v.y)

fun lerp(a: Vector2, b: Vector2, t: Float) = a + (b - a) * t
