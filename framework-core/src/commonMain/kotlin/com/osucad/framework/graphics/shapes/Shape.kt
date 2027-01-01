// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.shapes

import com.osucad.framework.math.Vector2

/** Describes an outline for any size, for example rounded corners that always have the same radius. */
interface Shape {
    fun createOutline(size: Vector2): Outline
}

/** The outline of a [Shape] for one specific size. */
sealed interface Outline {
    data class Square(val size: Vector2) : Outline

    data class Rounded(
        val size: Vector2,
        val radius: Float
    ) : Outline
}

object SquareShape : Shape {
    override fun createOutline(size: Vector2): Outline = Outline.Square(size)
}

data class RoundedCornerShape(
    val radius: Float = Float.POSITIVE_INFINITY
) : Shape {
    companion object Full : Shape by RoundedCornerShape()

    override fun createOutline(size: Vector2): Outline =
        Outline.Rounded(size, radius.coerceAtMost(size.componentWiseMin() / 2))
}
