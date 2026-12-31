// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

sealed interface Dimension {
    fun fixedValueOr(default: Float): Float = when(this) {
        is Fixed -> value
        else -> default
    }


    data class Fixed(val value: Float) : Dimension
    data class Fill(val weight: Float) : Dimension {
        init {
            require(weight >= 0f) { "weight must be non-negative" }
        }
    }
    data object Wrap : Dimension

    companion object {
        val Fill = Fill(1f)
    }
}

val Float.px get() = Dimension.Fixed(this)
val Int.px get() = Dimension.Fixed(this.toFloat())
