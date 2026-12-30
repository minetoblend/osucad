// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import kotlin.jvm.JvmInline

@JvmInline
value class Invalidation private constructor(val value: Int) {
    operator fun plus(other: Invalidation) = Invalidation(value or other.value)
    operator fun minus(other: Invalidation) = Invalidation(value and other.value.inv())
    operator fun contains(other: Invalidation) = (value and other.value) == other.value
    infix fun and(other: Invalidation) = Invalidation(value and other.value)

    fun hasAny(mask: Invalidation) = (value and mask.value) != 0
    fun hasNone(mask: Invalidation) = (value and mask.value) == 0

    companion object {
        val None = Invalidation(0)

        /** Signals to the drawable's [RenderPipe] that the drawable has updated */
        val RenderPipe = Invalidation(1 shl 0)

        /** Signals that [Drawable.groupTransform] or [Drawable.globalTransform] have been invalidated */
        val Transform = Invalidation(1 shl 1)

        /** Signals that [Drawable.size] has changed */
        val DrawSize = Invalidation(1 shl 2)

        /** Signals that [Drawable.groupColorAlpha] or [Drawable.globalColorAlpha] have been invalidated */
        val Color = Invalidation(1 shl 3)

        /** Signals that a drawable's parent has changed */
        val Parent = Invalidation(1 shl 4)


        val All = RenderPipe + Transform + DrawSize + Color + Parent
    }
}
