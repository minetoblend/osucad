// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Quad(
    val topLeft: Vector2,
    val topRight: Vector2,
    val bottomRight: Vector2,
    val bottomLeft: Vector2
) {
    companion object {
        fun Matrix.transformQuad(quad: Quad): Quad = Quad(
            topLeft = transformPoint(quad.topLeft),
            topRight = transformPoint(quad.topRight),
            bottomRight = transformPoint(quad.bottomRight),
            bottomLeft = transformPoint(quad.bottomLeft)
        )
    }
}
