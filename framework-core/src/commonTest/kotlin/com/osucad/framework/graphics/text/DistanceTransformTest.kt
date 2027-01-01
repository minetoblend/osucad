// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DistanceTransformTest {
    @Test
    fun testDistancesToSingleCell() {
        val grid = DoubleArray(7 * 5) { INFINITE_DISTANCE }
        grid[2 * 7 + 3] = 0.0

        squaredDistanceTransform(grid, 7, 5)

        for (y in 0 until 5) {
            for (x in 0 until 7) {
                val expected = (x - 3) * (x - 3) + (y - 2) * (y - 2)
                assertEquals(expected.toDouble(), grid[y * 7 + x], "at $x, $y")
            }
        }
    }

    @Test
    fun testMatchesBruteForce() {
        val random = Random(1)

        repeat(20) {
            val width = random.nextInt(1, 24)
            val height = random.nextInt(1, 24)
            val grid = DoubleArray(width * height) {
                when (random.nextInt(10)) {
                    0 -> 0.0
                    1 -> random.nextDouble(0.25) // partially covered
                    else -> INFINITE_DISTANCE
                }
            }
            grid[random.nextInt(grid.size)] = 0.0

            val expected = bruteForce(grid, width, height)
            squaredDistanceTransform(grid, width, height)

            for (i in grid.indices)
                assertEquals(expected[i], grid[i], 1e-6, "at ${i % width}, ${i / width} of $width x $height")
        }
    }

    @Test
    fun testStaysInfiniteWithoutShape() {
        val grid = DoubleArray(6 * 4) { INFINITE_DISTANCE }

        squaredDistanceTransform(grid, 6, 4)

        assertTrue(grid.all { it >= INFINITE_DISTANCE })
    }

    private fun bruteForce(grid: DoubleArray, width: Int, height: Int) = DoubleArray(grid.size) { cell ->
        grid.indices.minOf { other ->
            val dx = (cell % width - other % width).toDouble()
            val dy = (cell / width - other / width).toDouble()
            grid[other] + dx * dx + dy * dy
        }
    }
}
