// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Rectangle(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    constructor(position: Vector2, size: Vector2) : this(position.x, position.y, size.x, size.y)

    operator fun times(f: Float): Rectangle = Rectangle(x * f, y * f, width * f, height * f)
    operator fun times(v: Vector2I): Rectangle = Rectangle(x * v.x, y * v.y, width * v.x, height * v.y)
    operator fun times(v: Vector2): Rectangle = Rectangle(x * v.x, y * v.y, width * v.x, height * v.y)

    operator fun div(f: Float): Rectangle = Rectangle(x / f, y / f, width / f, height / f)
    operator fun div(v: Vector2I): Rectangle = Rectangle(x / v.x, y / v.y, width / v.x, height / v.y)
    operator fun div(v: Vector2): Rectangle = Rectangle(x / v.x, y / v.y, width / v.x, height / v.y)

    val left: Float get() = x
    val top: Float get() = y
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    fun toQuad(): Quad = Quad(
        topLeft = Vector2(left, top),
        topRight = Vector2(right, top),
        bottomLeft = Vector2(left, bottom),
        bottomRight = Vector2(right, bottom)
    )

    operator fun contains(v: Vector2): Boolean =
        v.x in left..right && v.y in top..bottom

    companion object {
        fun Matrix.transformRect(rect: Rectangle): Quad {
            (val left, val right, val top, val bottom) = rect

            return Quad(
                topLeft = transformPoint(left, top),
                topRight = transformPoint(right, top),
                bottomRight = transformPoint(right, bottom),
                bottomLeft = transformPoint(left, bottom)
            )
        }
    }
}

