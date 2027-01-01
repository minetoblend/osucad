// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class RectangleI(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
) {
    constructor(position: Vector2I, size: Vector2I) : this(position.x, position.y, size.x, size.y)

    val position: Vector2I get() = Vector2I(x, y)
    val size: Vector2I get() = Vector2I(width, height)

    val left: Int get() = x
    val top: Int get() = y
    val right: Int get() = x + width
    val bottom: Int get() = y + height

    fun padded(padding: Int): RectangleI = RectangleI(
        x = x - padding,
        y = y - padding,
        width = width + padding * 2,
        height = height + padding * 2,
    )

    fun growToFit(other: RectangleI): RectangleI {
        val minX = minOf(x, other.x)
        val minY = minOf(y, other.y)
        val maxX = maxOf(right, other.right)
        val maxY = maxOf(bottom, other.bottom)

        return RectangleI(
            x = minX,
            y = minY,
            width = maxX - minX,
            height = maxY - minY,
        )
    }

    operator fun contains(v: Vector2I): Boolean =
        v.x in left until right && v.y in top until bottom

    operator fun contains(v: Vector2): Boolean =
        v.x >= left && v.y >= top && v.x <= right && v.y <= bottom

    fun toRectangle(): Rectangle = Rectangle(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat())
}
