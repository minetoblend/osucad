// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Vector2I(
    val x: Int,
    val y: Int
) {
    constructor(xy: Int) : this(xy, xy)

    operator fun plus(other: Vector2I) = Vector2I(x + other.x, y + other.y)
    operator fun minus(other: Vector2I) = Vector2I(x - other.x, y - other.y)

    fun toVector2() = Vector2(x, y)

    companion object {
        val Zero = Vector2I(0, 0)
    }
}
