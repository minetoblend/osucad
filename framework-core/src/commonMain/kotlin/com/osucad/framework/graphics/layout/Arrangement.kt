// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

interface Arrangement {
    /** Fixed space between children, already reserved while measuring */
    val spacing: Float get() = 0f

    /** Offset of the first child */
    fun leading(free: Float, count: Int): Float

    /** Extra space between children, on top of [spacing] */
    fun gap(free: Float, count: Int): Float

    object SpaceBetween : Arrangement {
        override fun leading(free: Float, count: Int) = 0f
        override fun gap(free: Float, count: Int) = if (count == 1) 0f else free / (count - 1)
    }

    object SpaceEvenly : Arrangement {
        override fun leading(free: Float, count: Int) = free / (count + 1)
        override fun gap(free: Float, count: Int) = free / (count + 1)
    }

    object SpaceAround : Arrangement {
        override fun leading(free: Float, count: Int) = free / count / 2
        override fun gap(free: Float, count: Int) = free / count
    }

    private data class SpacedBy(
        override val spacing: Float,
        val alignment: Alignment = Alignment.Start,
    ) : Arrangement {
        override fun leading(free: Float, count: Int) = alignment.offset(free)

        override fun gap(free: Float, count: Int) = 0f
    }

    companion object {
        val Start: Arrangement = SpacedBy(0f, Alignment.Start)
        val Center: Arrangement = SpacedBy(0f, Alignment.Center)
        val End: Arrangement = SpacedBy(0f, Alignment.End)

        fun spacedBy(spacing: Float, alignment: Alignment = Alignment.Start): Arrangement = SpacedBy(spacing, alignment)
    }
}

enum class Alignment(private val fraction: Float) {
    Start(0f),
    Center(0.5f),
    End(1f);

    fun offset(free: Float) = free * fraction
}
