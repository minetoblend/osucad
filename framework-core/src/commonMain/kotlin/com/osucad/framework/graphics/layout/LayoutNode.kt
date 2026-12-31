// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

import com.osucad.framework.graphics.Direction
import com.osucad.framework.math.Vector2

sealed interface Dimension {
    data class Fixed(val value: Float) : Dimension
    data object Fill : Dimension
    data object Wrap : Dimension

    fun fixedValueOr(default: Float): Float = when(this) {
        is Fixed -> value
        else -> default
    }
}

abstract class LayoutNode {
    protected abstract val parent: LayoutNode?

    var width: Dimension = Wrap
        set(value) {
            if (field == value) return
            field = value
            needsLayout = true
            parent?.requestLayout()
            onDrawSizeChanged()
        }

    var height: Dimension = Wrap
        set(value) {
            if (field == value) return
            field = value
            needsLayout = true
            parent?.requestLayout()
            onDrawSizeChanged()
        }

    fun size(direction: Direction) = when (direction) {
        Horizontal -> width
        Vertical -> height
    }

    var measuredSize: Vector2 = Vector2.Zero
        private set (value) {
            if (field == value) return
            field = value
            onDrawSizeChanged()
        }

    val drawSize: Vector2
        get() {
            var current: LayoutNode? = this
            var topMostLayoutNeeded: LayoutNode? = null
            while (current != null) {
                if (current.needsLayout)
                    topMostLayoutNeeded = current
                current = current.parent
            }

            topMostLayoutNeeded?.updateLayout()

            if (lastConstraints == null) {
                return Vector2(
                    x = width.fixedValueOr(0f),
                    y = height.fixedValueOr(0f),
                )
            }

            return measuredSize
        }

    val drawWidth: Float get() = drawSize.x
    val drawHeight: Float get() = drawSize.y

    var layoutPosition: Vector2? = null
        internal set(value) {
            if (field == value) return
            field = value
            onLayoutPositionChanged()
        }

    private var lastConstraints: Constraints? = null
    private var contentConstraints: Constraints? = null

    private var needsLayout = true
    private var descendantNeedsLayout = false

    private val isLayoutBoundary: Boolean get() = contentConstraints?.isExact ?: false

    fun measure(constraints: Constraints): Vector2 {
        if (constraints != lastConstraints || needsLayout) {
            val minWidth = when (val layoutWidth = width) {
                is Fixed -> layoutWidth.value
                Fill -> if (constraints.maxWidth.isInfinite()) constraints.minWidth else constraints.maxWidth
                Wrap -> constraints.minWidth
            }

            val maxWidth = when (val layoutWidth = width) {
                is Fixed -> layoutWidth.value
                Fill, Wrap -> constraints.maxWidth
            }


            val minHeight = when (val layoutHeight = height) {
                is Fixed -> layoutHeight.value
                Fill -> if (constraints.maxHeight.isInfinite()) constraints.minHeight else constraints.maxHeight
                Wrap -> constraints.minHeight
            }

            val maxHeight = when (val layoutHeight = height) {
                is Fixed -> layoutHeight.value
                Fill, Wrap -> constraints.maxHeight
            }

            contentConstraints = Constraints(
                minWidth = minWidth,
                minHeight = minHeight,
                maxWidth = maxWidth,
                maxHeight = maxHeight,
            ).also {
                measuredSize = it.constrain(measureContent(it))
            }

            lastConstraints = constraints
            needsLayout = false
            descendantNeedsLayout = false
            placeChildren()
        } else if (descendantNeedsLayout) {
            updateLayout()
        }

        return measuredSize
    }

    protected open fun measureContent(constraints: Constraints): Vector2 = Vector2.Zero

    protected open fun placeChildren() {}

    protected open fun updateChildrenLayout() {}

    protected open fun onDrawSizeChanged() {}

    protected open fun onLayoutPositionChanged() {}

    fun place(position: Vector2) {
        layoutPosition = position
    }

    fun requestLayout() {
        if (needsLayout) return
        needsLayout = true

        if (isLayoutBoundary) {
            var current = parent
            while (current != null && !current.descendantNeedsLayout) {
                current.descendantNeedsLayout = true
                current = current.parent
            }
        } else {
            parent?.requestLayout()
        }
    }

    fun updateLayout() {
        if (needsLayout) {
            val constraints = lastConstraints ?: return
            measure(constraints)
        } else if (descendantNeedsLayout) {
            descendantNeedsLayout = false
            updateChildrenLayout()
        }
    }
}
