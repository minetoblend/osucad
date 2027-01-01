// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.text.Edge.Cubic
import com.osucad.framework.graphics.text.Edge.Line
import com.osucad.framework.graphics.text.Edge.Quadratic
import com.osucad.framework.math.Vector2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MsdfTest {
    private val square = polygon(Vector2(8, 8), Vector2(24, 8), Vector2(24, 24), Vector2(8, 24))

    @Test
    fun testCurveDistancesMatchSampledCurve() {
        val random = Random(1)
        fun point() = Vector2(random.nextFloat() * 32, random.nextFloat() * 32)

        repeat(50) {
            for (edge in listOf(Line(point(), point()), Quadratic(point(), point(), point()), Cubic(point(), point(), point(), point()))) {
                val x = random.nextDouble(32.0)
                val y = random.nextDouble(32.0)
                val expected = (0..4000).minOf { i ->
                    val point = edge.pointAt(i / 4000f)
                    hypot(point.x - x, point.y - y)
                }

                val result = EdgeDistance()
                edge.signedDistance(x, y, result)
                assertEquals(expected, abs(result.distance), 0.05, "$edge at $x, $y")
            }
        }
    }

    @Test
    fun testSplitFollowsSameCurve() {
        val edges = listOf(
            Line(Vector2(1, 2), Vector2(20, 9)),
            Quadratic(Vector2(1, 2), Vector2(20, 3), Vector2(9, 30)),
            Cubic(Vector2(1, 2), Vector2(20, 3), Vector2(9, 30), Vector2(2, 12)),
        )

        for (edge in edges) {
            val parts = edge.splitInThirds()
            assertEquals(3, parts.size)
            assertEquals(edge.start, parts.first().start)
            assertEquals(edge.end, parts.last().end)

            for ([i, part] in parts.withIndex()) {
                val expected = edge.pointAt((i + 0.5f) / 3)
                assertTrue(part.pointAt(0.5f) distanceTo expected < 0.001f, "part $i of $edge")
            }
        }
    }

    @Test
    fun testStraightCurvesAreSimplified() {
        val a = Vector2(0, 0)
        val b = Vector2(4, 4)

        assertEquals(Line(a, b), Quadratic(a, Vector2(1, 1), b).simplify())
        assertEquals(Line(a, b), Cubic(a, a, b, b).simplify())
        assertEquals(null, Line(a, a).simplify())
        assertEquals(null, Quadratic(a, a, a).simplify())
    }

    @Test
    fun testEdgesAtCornersShareOneChannel() {
        for (corners in 2..7) {
            val edges = List(corners) { i ->
                val angle = i * 2 * PI / corners
                Vector2(cos(angle).toFloat(), sin(angle).toFloat())
            }.let { points -> points.indices.map { Line(points[it], points[(it + 1) % points.size]) } }

            val colors = EdgeColoring().colorEdges(edges).map { it.color }
            for (i in colors.indices) {
                assertEquals(2, colors[i].countOneBits())
                assertEquals(1, (colors[i] and colors[(i + 1) % corners]).countOneBits(), "$corners corners: $colors")
            }
        }
    }

    @Test
    fun testSmoothContourHasOneColor() {
        val colored = EdgeColoring().colorEdges(circle(Vector2(16, 16), 8f).edges)

        assertEquals(1, colored.map { it.color }.distinct().size)
        assertEquals(2, colored.first().color.countOneBits())
    }

    @Test
    fun testTeardropIsSplit() {
        val teardrop = Cubic(Vector2(16, 4), Vector2(36, 28), Vector2(-4, 28), Vector2(16, 4))
        val colors = EdgeColoring().colorEdges(listOf(teardrop)).map { it.color }

        assertEquals(3, colors.size)
        assertEquals(WHITE, colors[1])
        assertEquals(1, (colors[0] and colors[2]).countOneBits())
    }

    @Test
    fun testAlphaIsTrueDistance() {
        val field = Field(listOf(square))

        for (y in 0 until 32) {
            for (x in 0 until 32) {
                val dx = max(8 - (x + 0.5), x + 0.5 - 24)
                val dy = max(8 - (y + 0.5), y + 0.5 - 24)
                val outside = hypot(max(dx, 0.0), max(dy, 0.0)) + min(max(dx, dy), 0.0)
                assertEquals(expectedValue(-outside), field.alpha(x, y), 1, "at $x, $y")
            }
        }
    }

    @Test
    fun testMedianHasSharpCorners() {
        val field = Field(listOf(square))

        // the distance to a sharp square is the larger one of both axes, even diagonally past the corner
        for (y in 6 until 26) {
            for (x in 6 until 26) {
                val dx = max(8 - (x + 0.5), x + 0.5 - 24)
                val dy = max(8 - (y + 0.5), y + 0.5 - 24)
                assertEquals(expectedValue(-max(dx, dy)), field.median(x, y), 1, "at $x, $y")
            }
        }
        assertTrue(field.alpha(6, 6) < field.median(6, 6))
    }

    @Test
    fun testCircleMatchesTrueDistance() {
        val field = Field(listOf(circle(Vector2(16, 16), 10f)))

        for (y in 0 until 32) {
            for (x in 0 until 32) {
                val inside = 10 - hypot(x + 0.5 - 16, y + 0.5 - 16)
                assertEquals(expectedValue(inside), field.median(x, y), 2, "at $x, $y")
            }
        }
    }

    @Test
    fun testDirectionDoesNotMatter() {
        val hole = polygon(Vector2(13, 13), Vector2(19, 13), Vector2(19, 19), Vector2(13, 19))
        val island = circle(Vector2(16, 16), 1.5f)

        for (outer in listOf(square, square.reversed())) {
            for (inner in listOf(hole, hole.reversed())) {
                for (center in listOf(island, island.reversed())) {
                    val field = Field(listOf(center, outer, inner))

                    assertTrue(field.median(4, 16) < EDGE, "outside")
                    assertTrue(field.median(10, 16) > EDGE, "ring")
                    assertTrue(field.median(14, 14) < EDGE, "hole")
                    assertTrue(field.median(16, 16) > EDGE, "island")
                }
            }
        }
    }

    @Test
    fun testSkippingEdgesDoesNotChangeDistances() {
        val random = Random(4)

        repeat(20) {
            val center = Vector2(16, 16)
            val points = List(random.nextInt(3, 12)) { i -> i }.let { indices ->
                indices.map { i ->
                    val angle = i * 2 * PI / indices.size
                    val distance = random.nextDouble(4.0, 15.0)
                    center + Vector2((cos(angle) * distance).toFloat(), (sin(angle) * distance).toFloat())
                }
            }
            val contour = polygon(*points.toTypedArray())
            val field = Field(listOf(contour))

            for (y in 0 until 32) {
                for (x in 0 until 32) {
                    val result = EdgeDistance()
                    val closest = contour.edges.minOf { edge ->
                        edge.signedDistance(x + 0.5, y + 0.5, result)
                        abs(result.distance)
                    }
                    val isInside = contour.contains(x + 0.5, y + 0.5)
                    assertEquals(expectedValue(if (isInside) closest else -closest), field.alpha(x, y), 1, "at $x, $y of $points")

                    if (closest > 0.1)
                        assertEquals(isInside, field.median(x, y) > EDGE, "median at $x, $y of $points")
                }
            }
        }
    }

    @Test
    fun testEmptyOutline() {
        assertTrue(generateMsdf(emptyList(), 4, 4, RADIUS).all { it == 0.toByte() })
    }

    private class Field(contours: List<Contour>) {
        private val pixels = generateMsdf(contours, 32, 32, RADIUS)

        private fun channel(x: Int, y: Int, channel: Int) = pixels[(y * 32 + x) * 4 + channel].toUByte().toInt()

        fun alpha(x: Int, y: Int) = channel(x, y, 3)

        fun median(x: Int, y: Int) = listOf(channel(x, y, 0), channel(x, y, 1), channel(x, y, 2)).sorted()[1]
    }

    private fun expectedValue(inside: Double) = (255 * (0.75 + inside / RADIUS)).coerceIn(0.0, 255.0).toInt()

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int, message: String) =
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected but was $actual $message")

    private fun polygon(vararg points: Vector2) =
        Contour(points.indices.map { Line(points[it], points[(it + 1) % points.size]) })

    private fun circle(center: Vector2, radius: Float): Contour {
        val k = 0.5522848f
        val axes = listOf(Vector2(1, 0), Vector2(0, 1), Vector2(-1, 0), Vector2(0, -1))
        return Contour(
            axes.indices.map { i ->
                val a = axes[i]
                val b = axes[(i + 1) % 4]
                Cubic(
                    center + a * radius,
                    center + (a + b * k) * radius,
                    center + (b + a * k) * radius,
                    center + b * radius,
                )
            },
        )
    }

    private fun Contour.reversed() = Contour(edges.reversed().map { it.reversed() })

    private fun Contour.contains(x: Double, y: Double) = edges.count { edge ->
        val a = edge.start
        val b = edge.end
        (a.y > y) != (b.y > y) && x < a.x + (b.x - a.x) * (y - a.y) / (b.y - a.y)
    } % 2 == 1

    private companion object {
        const val RADIUS = 8f
        const val EDGE = 191
    }
}
