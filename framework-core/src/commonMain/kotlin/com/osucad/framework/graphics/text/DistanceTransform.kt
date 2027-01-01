// SPDX-License-Identifier: AGPL-3.0-only AND BSD-2-Clause
// SPDX-FileCopyrightText: 2027 Marvin Schürz
// SPDX-FileCopyrightText: 2016-2024 Mapbox, Inc.
// Ported from TinySDF (github.com/mapbox/tiny-sdf, commit 8661e36);
// see TINY_SDF_LICENSE in this directory

package com.osucad.framework.graphics.text

/** Distance of a cell that isn't part of the shape, large enough to lose against every real distance. */
internal const val INFINITE_DISTANCE = 1e20

/**
 * Replaces each cell with its squared distance to the closest cell that is part of the shape.
 * Cells in the shape start as 0 (or a small squared distance for partially covered ones), all others as [INFINITE_DISTANCE].
 *
 * Felzenszwalb & Huttenlocher, "Distance Transforms of Sampled Functions"
 */
internal fun squaredDistanceTransform(grid: DoubleArray, width: Int, height: Int) {
    require(grid.size == width * height) { "Incorrectly sized grid (${grid.size} vs $width * $height)" }

    val maxLength = maxOf(width, height)
    val values = DoubleArray(maxLength)
    val parabolas = IntArray(maxLength)
    val boundaries = DoubleArray(maxLength + 1)

    for (x in 0 until width)
        transformLine(grid, x, width, height, values, parabolas, boundaries)

    for (y in 0 until height)
        transformLine(grid, y * width, 1, width, values, parabolas, boundaries)
}

/**
 * Every cell spans a parabola `(x - cell)² + value`, and the distance at x is the lowest of them.
 *
 * @param values copy of the line's original values
 * @param parabolas cells whose parabolas are the lowest somewhere, from left to right
 * @param boundaries `parabolas[i]` is the lowest one between `boundaries[i]` and `boundaries[i + 1]`
 */
private fun transformLine(
    grid: DoubleArray,
    offset: Int,
    stride: Int,
    length: Int,
    values: DoubleArray,
    parabolas: IntArray,
    boundaries: DoubleArray,
) {
    if (length == 0)
        return

    parabolas[0] = 0
    boundaries[0] = -INFINITE_DISTANCE
    boundaries[1] = INFINITE_DISTANCE
    values[0] = grid[offset]

    var last = 0
    for (cell in 1 until length) {
        val value = grid[offset + cell * stride]
        values[cell] = value

        // drop parabolas that are hidden by the new one
        var intersection: Double
        do {
            val other = parabolas[last]
            intersection = (value - values[other] + cell * cell - other * other) / (cell - other) / 2
        } while (intersection <= boundaries[last] && --last > -1)

        last++
        parabolas[last] = cell
        boundaries[last] = intersection
        boundaries[last + 1] = INFINITE_DISTANCE
    }

    var current = 0
    for (cell in 0 until length) {
        while (boundaries[current + 1] < cell)
            current++

        val closest = parabolas[current]
        val distance = cell - closest
        grid[offset + cell * stride] = values[closest] + distance * distance
    }
}
