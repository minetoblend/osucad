// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.shapes

import com.osucad.framework.math.Vector2

// TODO: create an Outline for a size

/** Describes an outline for any size, for example rounded corners that always have the same radius. */
interface Shape {
    fun createOutline(size: Vector2): Outline
}

// TODO: RoundedRect with a radius for each corner, plain rectangles just have a radius of 0

/** The outline of a [Shape] for one specific size. */
sealed interface Outline {
    data class Rounded(
        val size: Vector2,
        val radius: Float
    ) : Outline
}

// TODO: same radius for all corners, or a different one for each
// TODO: limit the radii to half of the smaller side, so that a very large radius results in a pill

data class RoundedCornerShape(
    val radius: Float = Float.POSITIVE_INFINITY
) : Shape {
    companion object Full : Shape by RoundedCornerShape()

    override fun createOutline(size: Vector2): Outline =
        Outline.Rounded(size, radius.coerceAtMost(size.componentWiseMin() / 2))
}
