// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.math.Vector2

data class Insets(
    val left: Float = 0f,
    val right: Float = 0f,
    val top: Float = 0f,
    val bottom: Float = 0f,
) {
    val totalHorizontal: Float get() = left + right
    val totalVertical: Float get() = top + bottom

    val total: Vector2 get() = Vector2(totalHorizontal, totalVertical)

    companion object {
        val Zero = Insets()

        fun of(all: Float) = Insets(all, all, all, all)

        fun symmetric(horizontal: Float, vertical: Float) = Insets(horizontal, horizontal, vertical, vertical)
    }
}
