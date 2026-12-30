// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Vector2I(
    val x: Int,
    val y: Int
) {
    companion object {
        val Zero = Vector2I(0, 0)
    }

    fun toVector2() = Vector2(x, y)
}
