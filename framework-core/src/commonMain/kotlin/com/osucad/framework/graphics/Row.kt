// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.Dimension.Fill
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2.Companion.Zero
import kotlin.math.max

private fun measureChildren(
    children: List<Drawable>,
    constraints: Constraints,
    direction: Direction,
) : Vector2 {
    if (children.isEmpty()) return Zero

    val perpendicular = direction.opposite

    var alongAxis = 0f
    var acrossAxis = 0f

    val childConstraints = constraints.loosen()
    var filledCount = 0

    for (node in children) {
        if (node.size(direction) == Fill) {
            filledCount++
            continue
        }

        val childSize = node.measure(childConstraints)
        alongAxis += childSize[direction]
        acrossAxis = max(acrossAxis, childSize[perpendicular])
    }

    val remaining = (constraints.max(direction) - alongAxis).coerceAtLeast(0f)
    val fillConstraints = when (direction) {
        Horizontal -> childConstraints.copy(maxWidth = remaining / filledCount)
        Vertical -> childConstraints.copy(maxHeight = remaining / filledCount)
    }

    for (node in children) {
        if (node.size(direction) != Fill)
            continue

        val childSize = node.measure(fillConstraints)
        alongAxis += childSize[direction]
        acrossAxis = max(acrossAxis, childSize[perpendicular])
    }


    return when (direction) {
        Horizontal -> Vector2(alongAxis, acrossAxis)
        Vertical -> Vector2(acrossAxis, alongAxis)
    }
}

private fun placeChildren(
    children: List<Drawable>,
    direction: Direction,
) {
    var position = 0f
    for (node in children) {
        node.place(when (direction) {
            Horizontal -> Vector2(position, 0f)
            Vertical -> Vector2(0f, position)
        })
        position += node.measuredSize[direction]
    }
}

open class Row : Container() {
    override fun measureContent(constraints: Constraints): Vector2 {
        return measureChildren(children, constraints, Horizontal)
    }

    override fun placeChildren() = placeChildren(children, Horizontal)

    companion object {
        inline operator fun invoke(block: Row.() -> Unit) = Row().apply(block)
    }
}

open class Column : Container() {
    override fun measureContent(constraints: Constraints): Vector2 {
        return measureChildren(children, constraints, Vertical)
    }

    override fun placeChildren() = placeChildren(children, Vertical)

    companion object {
        inline operator fun invoke(block: Column.() -> Unit) = Column().apply(block)
    }
}
