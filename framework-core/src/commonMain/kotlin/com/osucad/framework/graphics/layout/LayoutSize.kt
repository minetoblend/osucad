// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

import com.osucad.framework.graphics.Direction
import com.osucad.framework.math.Vector2

class LayoutSize(
    val width: Dimension,
    val height: Dimension,
) {
    @Suppress("FunctionName")
    companion object {
        val Fill = LayoutSize(Dimension.Fill, Dimension.Fill)
        val Wrap = LayoutSize(Dimension.Wrap, Dimension.Wrap)

        fun Fixed(width: Float, height: Float) = LayoutSize(Dimension.Fixed(width), Dimension.Fixed(height))
        fun Fixed(size: Float) = LayoutSize(Dimension.Fixed(size), Dimension.Fixed(size))
        fun Fixed(size: Vector2) = LayoutSize(Dimension.Fixed(size.x), Dimension.Fixed(size.y))
    }

    operator fun get(direction: Direction) = when (direction) {
        Horizontal -> width
        Vertical -> height
    }
}
