// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.math.Vector2

enum class Direction {
    Horizontal,
    Vertical;

    val opposite get() = when (this) {
        Horizontal -> Vertical
        Vertical -> Horizontal
    }
}

operator fun Vector2.get(direction: Direction) = when (direction) {
    Horizontal -> x
    Vertical -> y
}

fun Vector2.with(direction: Direction, value: Float) = when (direction) {
    Horizontal -> copy(x = value)
    Vertical -> copy(y = value)
}
