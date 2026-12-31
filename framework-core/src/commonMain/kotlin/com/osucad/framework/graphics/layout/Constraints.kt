// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

import com.osucad.framework.graphics.Direction
import com.osucad.framework.math.Vector2

data class Constraints(
    val minWidth: Float = 0f,
    val minHeight: Float = 0f,
    val maxWidth: Float = POSITIVE_INFINITY,
    val maxHeight: Float = POSITIVE_INFINITY,
) {
    val isExact: Boolean get() = minWidth == maxWidth && minHeight == maxHeight

    fun min(direction: Direction): Float = when (direction) {
        Horizontal -> minWidth
        Vertical -> minHeight
    }

    fun max(direction: Direction): Float = when (direction) {
        Horizontal -> maxWidth
        Vertical -> maxHeight
    }

    fun constrain(size: Vector2): Vector2 = Vector2(
        size.x.coerceIn(minWidth, maxWidth),
        size.y.coerceIn(minHeight, maxHeight),
    )

    fun constrain(value: Float, direction: Direction) = when (direction) {
        Horizontal -> value.coerceIn(minWidth, maxWidth)
        Vertical -> value.coerceIn(minHeight, maxHeight)
    }

    fun loosen(): Constraints = copy(minWidth = 0f, minHeight = 0f)

    operator fun minus(size: Vector2) = Constraints(
        minWidth = (minWidth - size.x).coerceAtLeast(0f),
        minHeight = (minHeight - size.y).coerceAtLeast(0f),
        maxWidth = (maxWidth - size.x).coerceAtLeast(0f),
        maxHeight = (maxHeight - size.y).coerceAtLeast(0f),
    )

    fun withMax(direction: Direction, value: Float) = when (direction) {
        Horizontal -> copy(maxWidth = value)
        Vertical -> copy(maxHeight = value)
    }

    companion object {
        fun exact(size: Vector2): Constraints = Constraints(
            minWidth = size.x,
            minHeight = size.y,
            maxWidth = size.x,
            maxHeight = size.y,
        )
    }
}
