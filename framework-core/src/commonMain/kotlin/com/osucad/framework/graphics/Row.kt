// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.Alignment
import com.osucad.framework.graphics.layout.Arrangement
import com.osucad.framework.graphics.layout.Dimension.Fill
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2.Companion.Zero
import kotlin.math.max

private fun measureChildren(
    children: List<Drawable>,
    constraints: Constraints,
    spacing: Float,
    direction: Direction,
): Vector2 {
    if (children.isEmpty()) return Zero

    val perpendicular = direction.opposite

    var alongAxis = spacing * (children.size - 1)
    var acrossAxis = 0f

    val childConstraints = constraints.loosen()
    var filledCount = 0
    var totalFillWeight = 0f

    for (node in children) {
        val size = node.size(direction)
        if (size is Fill) {
            filledCount++
            totalFillWeight += size.weight
            continue
        }

        val childSize = node.measure(childConstraints)
        alongAxis += childSize[direction]
        acrossAxis = max(acrossAxis, childSize[perpendicular])
    }

    val remaining = (constraints.max(direction) - alongAxis).coerceAtLeast(0f)

    for (node in children) {
        val size = node.size(direction)
        if (size !is Fill)
            continue

        val share = when {
            remaining.isInfinite() -> remaining
            totalFillWeight == 0f -> remaining / filledCount
            else -> remaining * size.weight / totalFillWeight
        }
        val fillConstraints = childConstraints.withMax(direction, share)

        val childSize = node.measure(fillConstraints)
        alongAxis += childSize[direction]
        acrossAxis = max(acrossAxis, childSize[perpendicular])
    }


    return vector2(direction, alongAxis, acrossAxis)
}

private fun placeChildren(
    children: List<Drawable>,
    arrangement: Arrangement,
    alignment: Alignment,
    available: Vector2,
    direction: Direction,
) {
    val perpendicular = direction.opposite

    var free = available[direction] - arrangement.spacing * (children.size - 1)
    for (node in children)
        free -= node.layoutSize[direction]

    free = free.coerceAtLeast(0f)
    val gap = arrangement.spacing + arrangement.gap(free, children.size)

    var alongAxis = arrangement.leading(free, children.size)
    for (node in children) {
        val acrossAxis = alignment.offset(available[perpendicular] - node.layoutSize[perpendicular])

        node.place(vector2(direction, alongAxis, acrossAxis))

        alongAxis += node.layoutSize[direction] + gap
    }
}

private fun vector2(direction: Direction, alongAxis: Float, acrossAxis: Float) = when (direction) {
    Horizontal -> Vector2(alongAxis, acrossAxis)
    Vertical -> Vector2(acrossAxis, alongAxis)
}

open class Row : Container() {
    var horizontalArrangement: Arrangement = Start
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var verticalAlignment: Alignment = Start
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun measureContent(constraints: Constraints): Vector2 = measureChildren(
        children = children,
        constraints = constraints,
        spacing = horizontalArrangement.spacing,
        direction = Horizontal,
    )

    override fun placeChildren() = placeChildren(
        children = children,
        arrangement = horizontalArrangement,
        alignment = verticalAlignment,
        available = measuredSize,
        direction = Horizontal,
    )

    companion object {
        inline operator fun invoke(block: Row.() -> Unit) = Row().apply(block)
    }
}

open class Column : Container() {
    var verticalArrangement: Arrangement = Start
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var horizontalAlignment: Alignment = Start
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun measureContent(constraints: Constraints): Vector2 = measureChildren(
        children = children,
        constraints = constraints,
        spacing = verticalArrangement.spacing,
        direction = Vertical,
    )

    override fun placeChildren() = placeChildren(
        children = children,
        arrangement = verticalArrangement,
        alignment = horizontalAlignment,
        available = measuredSize,
        direction = Vertical,
    )

    companion object {
        inline operator fun invoke(block: Column.() -> Unit) = Column().apply(block)
    }
}
