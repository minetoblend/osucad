// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.shapes.Shape
import com.osucad.framework.math.Matrix

data class MaskingInfo(
    val matrix: Matrix,
    val width: Float,
    val height: Float,
    val radius: Float,
    val borderWidth: Float,
)

internal fun createMaskingInfo(drawable: Drawable, shape: Shape, borderWidth: Float = 0f): MaskingInfo {
    val size = drawable.drawSize
    val radius = when (val outline = shape.createOutline(size)) {
        is Square -> 0f
        is Rounded -> outline.radius
    }

    return MaskingInfo(
        matrix = drawable.groupTransform,
        width = size.x,
        height = size.y,
        radius = radius,
        borderWidth = borderWidth,
    )
}
