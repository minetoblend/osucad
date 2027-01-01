// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SdfTest {
    @Test
    fun testEmptyShapeIsFullyOutside() {
        val sdf = generateSdf(ByteArray(8 * 6), 8, 6, radius = 4f)

        assertEquals(8 * 6, sdf.size)
        assertTrue(sdf.all { it == 0.toByte() })
    }

    @Test
    fun testFilledShapeIsFullyInside() {
        val sdf = generateSdf(ByteArray(8 * 6) { alphaOf(1f) }, 8, 6, radius = 4f)

        assertTrue(sdf.all { it == 255.toByte() })
    }

    @Test
    fun testHalfCoveredPixelIsOnTheEdge() {
        // left half is filled, and the edge goes through the middle of column 8
        val sdf = generateSdf(ByteArray(16 * 4) { alphaAt(it % 16) }, 16, 4, radius = 8f)

        assertEquals(191, sdf.valueAt(8), absoluteTolerance = 1)
    }

    @Test
    fun testValuesFallFromInsideToOutside() {
        val sdf = generateSdf(ByteArray(16 * 4) { alphaAt(it % 16) }, 16, 4, radius = 8f)

        for (x in 1 until 16)
            assertTrue(sdf.valueAt(x) <= sdf.valueAt(x - 1), "at $x")

        // the lowest value is reached at 0.75 * radius from the edge, the highest at 0.25 * radius
        assertEquals(0, sdf.valueAt(14), absoluteTolerance = 1)
        assertEquals(255, sdf.valueAt(6), absoluteTolerance = 1)
    }

    @Test
    fun testCircle() {
        val size = 48
        val center = 23.5f
        val circleRadius = 12f
        val radius = 8f

        fun distanceToEdge(x: Int, y: Int) = hypot(x - center, y - center) - circleRadius

        val alpha = ByteArray(size * size) {
            alphaOf((0.5f - distanceToEdge(it % size, it / size)).coerceIn(0f, 1f))
        }

        val sdf = generateSdf(alpha, size, size, radius)

        for (y in 0 until size) {
            for (x in 0 until size) {
                val expected = distanceToEdge(x, y).coerceIn(-0.25f * radius, 0.75f * radius)
                val actual = (0.75f - sdf.valueAt(y * size + x) / 255f) * radius

                assertTrue(abs(expected - actual) < 0.6f, "Expected $expected but was $actual at $x, $y")
            }
        }
    }

    private fun alphaAt(x: Int) = when {
        x < 8 -> alphaOf(1f)
        x == 8 -> alphaOf(0.5f)
        else -> alphaOf(0f)
    }

    private fun alphaOf(coverage: Float) = (coverage * 255).roundToInt().toByte()

    private fun ByteArray.valueAt(index: Int) = this[index].toUByte().toInt()

    private fun assertEquals(expected: Int, actual: Int, absoluteTolerance: Int) =
        assertTrue(abs(expected - actual) <= absoluteTolerance, "Expected $expected but was $actual")
}
