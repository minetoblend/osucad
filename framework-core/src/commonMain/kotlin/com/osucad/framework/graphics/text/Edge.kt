// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2027 Marvin Schürz
// SPDX-FileCopyrightText: 2014-2026 Viktor Chlumsky
// Ported from msdfgen (github.com/Chlumsky/msdfgen, commit 231498f);
// see MSDFGEN_LICENSE in this directory

package com.osucad.framework.graphics.text

import com.osucad.framework.math.Vector2
import com.osucad.framework.math.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

/** A closed loop of edges, each one starting where the previous one ends. */
internal class Contour(val edges: List<Edge>)

/** One segment of a glyph's outline. */
internal sealed class Edge {
    abstract val start: Vector2
    abstract val end: Vector2

    /** Normalized direction in which the edge leaves [start]. */
    abstract val startDirection: Vector2

    /** Normalized direction in which the edge arrives at [end]. */
    abstract val endDirection: Vector2

    /** Signed area between the edge and the x-axis, its sum over a contour tells which way around the contour goes. */
    abstract val area: Double

    /** Writes the distance from the edge to a point into [result]. */
    abstract fun signedDistance(x: Double, y: Double, result: EdgeDistance)

    abstract fun pointAt(t: Float): Vector2

    abstract fun splitInThirds(): List<Edge>

    abstract fun reversed(): Edge

    /** Turns curves that are actually straight into lines, or returns null if the edge has no length. */
    abstract fun simplify(): Edge?

    data class Line(override val start: Vector2, override val end: Vector2) : Edge() {
        override val startDirection = (end - start).normalizedOrZero()
        override val endDirection get() = startDirection
        override val area get() = chordArea(start, end)

        override fun signedDistance(x: Double, y: Double, result: EdgeDistance) {
            val aqX = x - start.x
            val aqY = y - start.y
            val abX = end.x.toDouble() - start.x
            val abY = end.y.toDouble() - start.y
            val lengthSquared = dot(abX, abY, abX, abY)

            val param = dot(aqX, aqY, abX, abY) / lengthSquared
            val side = cross(aqX, aqY, abX, abY)

            val closest = if (param > 0.5) end else start
            val eqX = closest.x - x
            val eqY = closest.y - y
            val endpointDistance = length(eqX, eqY)

            if (param > 0 && param < 1) {
                val orthogonalDistance = side / sqrt(lengthSquared)
                if (abs(orthogonalDistance) < endpointDistance) {
                    result.set(orthogonalDistance, 0.0, param)
                    return
                }
            }

            result.set(nonZeroSign(side) * endpointDistance, alignment(abX, abY, eqX, eqY), param)
        }

        override fun splitInThirds(): List<Edge> {
            val a = lerp(start, end, 1 / 3f)
            val b = lerp(start, end, 2 / 3f)
            return [Line(start, a), Line(a, b), Line(b, end)]
        }

        override fun pointAt(t: Float) = lerp(start, end, t)

        override fun reversed() = Line(end, start)

        override fun simplify() = if (start == end) null else this
    }

    data class Quadratic(
        override val start: Vector2,
        val control: Vector2,
        override val end: Vector2,
    ) : Edge() {
        override val startDirection = firstDirection(control - start, end - start)
        override val endDirection = firstDirection(end - control, end - start)

        override val area
            get() = chordArea(start, end) - 2 / 3.0 * cross(control - start, end - start)

        override fun signedDistance(x: Double, y: Double, result: EdgeDistance) {
            val qaX = start.x - x
            val qaY = start.y - y
            val abX = control.x.toDouble() - start.x
            val abY = control.y.toDouble() - start.y
            val bcX = end.x.toDouble() - control.x
            val bcY = end.y.toDouble() - control.y
            val brX = bcX - abX
            val brY = bcY - abY

            val endX = end.x - x
            val endY = end.y - y

            var distance = nonZeroSign(cross(abX, abY, qaX, qaY)) * length(qaX, qaY)
            var param = -dot(qaX, qaY, abX, abY) / dot(abX, abY, abX, abY)

            val endDistance = length(endX, endY)
            if (endDistance < abs(distance)) {
                distance = nonZeroSign(cross(bcX, bcY, endX, endY)) * endDistance
                param = 1 - dot(endX, endY, bcX, bcY) / dot(bcX, bcY, bcX, bcY)
            }

            val roots = result.roots
            val count = solveCubic(
                roots,
                a = dot(brX, brY, brX, brY),
                b = 3 * dot(abX, abY, brX, brY),
                c = 2 * dot(abX, abY, abX, abY) + dot(qaX, qaY, brX, brY),
                d = dot(qaX, qaY, abX, abY),
            )

            for (i in 0 until count) {
                val t = roots[i]
                if (t <= 0 || t >= 1)
                    continue

                val qeX = qaX + 2 * t * abX + t * t * brX
                val qeY = qaY + 2 * t * abY + t * t * brY
                val curveDistance = length(qeX, qeY)
                if (curveDistance <= abs(distance)) {
                    distance = nonZeroSign(cross(abX + t * brX, abY + t * brY, qeX, qeY)) * curveDistance
                    param = t
                }
            }

            val alignment = when {
                param in 0.0..1.0 -> 0.0
                param < 0.5 -> alignment(abX, abY, qaX, qaY)
                else -> alignment(bcX, bcY, endX, endY)
            }
            result.set(distance, alignment, param)
        }

        override fun splitInThirds(): List<Edge> {
            val a = blossom(1 / 3f, 1 / 3f)
            val b = blossom(2 / 3f, 2 / 3f)
            return [
                Quadratic(start, blossom(0f, 1 / 3f), a),
                Quadratic(a, blossom(1 / 3f, 2 / 3f), b),
                Quadratic(b, blossom(2 / 3f, 1f), end),
            ]
        }

        /** The point at t for `blossom(t, t)`, and the control point of the part between t and u for `blossom(t, u)`. */
        private fun blossom(t: Float, u: Float) = lerp(lerp(start, control, t), lerp(control, end, t), u)

        override fun pointAt(t: Float) = blossom(t, t)

        override fun reversed() = Quadratic(end, control, start)

        override fun simplify() = when {
            cross(control - start, end - control) == 0.0 -> Line(start, end).simplify()
            else -> this
        }
    }

    data class Cubic(
        override val start: Vector2,
        val control1: Vector2,
        val control2: Vector2,
        override val end: Vector2,
    ) : Edge() {
        override val startDirection = firstDirection(control1 - start, control2 - start, end - start)
        override val endDirection = firstDirection(end - control2, end - control1, end - start)

        override val area: Double
            get() {
                val a = control1 - start
                val b = control2 - start
                val c = end - start
                return chordArea(start, end) - 0.3 * (cross(a, b) + cross(a + b * 2, c))
            }

        override fun signedDistance(x: Double, y: Double, result: EdgeDistance) {
            val qaX = start.x - x
            val qaY = start.y - y
            val abX = control1.x.toDouble() - start.x
            val abY = control1.y.toDouble() - start.y
            val brX = control2.x.toDouble() - control1.x - abX
            val brY = control2.y.toDouble() - control1.y - abY
            val asX = (end.x.toDouble() - control2.x) - (control2.x.toDouble() - control1.x) - brX
            val asY = (end.y.toDouble() - control2.y) - (control2.y.toDouble() - control1.y) - brY

            val endX = end.x - x
            val endY = end.y - y

            // the parameter only has to be right about being outside 0..1, so normalized directions are enough here
            val startDirX = startDirection.x.toDouble()
            val startDirY = startDirection.y.toDouble()
            val endDirX = endDirection.x.toDouble()
            val endDirY = endDirection.y.toDouble()

            var distance = nonZeroSign(cross(startDirX, startDirY, qaX, qaY)) * length(qaX, qaY)
            var param = -dot(qaX, qaY, startDirX, startDirY)

            val endDistance = length(endX, endY)
            if (endDistance < abs(distance)) {
                distance = nonZeroSign(cross(endDirX, endDirY, endX, endY)) * endDistance
                param = 1 - dot(endX, endY, endDirX, endDirY)
            }

            // there's no closed-form solution for cubics, so search from a few starting points with Newton's method
            for (i in 0..CUBIC_SEARCH_STARTS) {
                var t = i.toDouble() / CUBIC_SEARCH_STARTS
                var steps = 0

                while (true) {
                    val qeX = qaX + 3 * t * abX + 3 * t * t * brX + t * t * t * asX
                    val qeY = qaY + 3 * t * abY + 3 * t * t * brY + t * t * t * asY
                    val d1X = 3 * abX + 6 * t * brX + 3 * t * t * asX
                    val d1Y = 3 * abY + 6 * t * brY + 3 * t * t * asY

                    val d2X = 6 * brX + 6 * t * asX
                    val d2Y = 6 * brY + 6 * t * asY
                    val improved = t - dot(qeX, qeY, d1X, d1Y) /
                        (dot(d1X, d1Y, d1X, d1Y) + dot(qeX, qeY, d2X, d2Y))

                    if (steps < CUBIC_SEARCH_STEPS && improved > 0 && improved < 1) {
                        t = improved
                        steps++
                        continue
                    }

                    // without a step we're still at the starting point, which isn't a closest point
                    if (steps > 0) {
                        val curveDistance = length(qeX, qeY)
                        if (curveDistance < abs(distance)) {
                            distance = nonZeroSign(cross(d1X, d1Y, qeX, qeY)) * curveDistance
                            param = t
                        }
                    }
                    break
                }
            }

            val alignment = when {
                param in 0.0..1.0 -> 0.0
                param < 0.5 -> alignment(startDirX, startDirY, qaX, qaY)
                else -> alignment(endDirX, endDirY, endX, endY)
            }
            result.set(distance, alignment, param)
        }

        override fun splitInThirds(): List<Edge> {
            val t = 1 / 3f
            val u = 2 / 3f
            val a = blossom(t, t, t)
            val b = blossom(u, u, u)
            return [
                Cubic(start, blossom(0f, 0f, t), blossom(0f, t, t), a),
                Cubic(a, blossom(t, t, u), blossom(t, u, u), b),
                Cubic(b, blossom(u, u, 1f), blossom(u, 1f, 1f), end),
            ]
        }

        private fun blossom(t: Float, u: Float, v: Float): Vector2 {
            val middle = lerp(control1, control2, t)
            return lerp(
                lerp(lerp(start, control1, t), middle, u),
                lerp(middle, lerp(control2, end, t), u),
                v,
            )
        }

        override fun pointAt(t: Float) = blossom(t, t, t)

        override fun reversed() = Cubic(end, control2, control1, start)

        override fun simplify(): Edge? {
            val a = control1 - start
            val b = control2 - control1
            val c = end - control2
            val isStraight = cross(a, b) == 0.0 && cross(b, c) == 0.0 && cross(a, c) == 0.0
            return if (isStraight) Line(start, end).simplify() else this
        }
    }
}

/** Result of [Edge.signedDistance], reused between calls since there's one for every pixel and edge. */
internal class EdgeDistance {
    /** Negative on one side of the edge and positive on the other. */
    var distance = 0.0
        private set

    /**
     * How much the edge points at the point if it's past one of the ends, otherwise 0.
     * Two edges are equally far away from everything that's closest to their shared corner, the lower value wins then.
     */
    var alignment = 0.0
        private set

    /** Where on the edge the closest point is, below 0 or above 1 if it's past the ends. */
    var param = 0.0
        private set

    val roots = DoubleArray(3)

    fun set(distance: Double, alignment: Double, param: Double) {
        this.distance = distance
        this.alignment = alignment
        this.param = param
    }
}

private const val CUBIC_SEARCH_STARTS = 4
private const val CUBIC_SEARCH_STEPS = 4

internal fun dot(aX: Double, aY: Double, bX: Double, bY: Double) = aX * bX + aY * bY

internal fun cross(aX: Double, aY: Double, bX: Double, bY: Double) = aX * bY - aY * bX

internal fun cross(a: Vector2, b: Vector2) = a.x.toDouble() * b.y - a.y.toDouble() * b.x

internal fun length(x: Double, y: Double) = sqrt(x * x + y * y)

internal fun nonZeroSign(value: Double) = if (value > 0) 1.0 else -1.0

internal fun Vector2.normalizedOrZero(): Vector2 {
    val length = length
    return if (length == 0f) Vector2.Zero else this / length
}

/** The first direction with a length, since control points can sit right on top of the ends. */
private fun firstDirection(vararg directions: Vector2) =
    (directions.firstOrNull { it != Vector2.Zero } ?: Vector2.Zero).normalizedOrZero()

private fun chordArea(a: Vector2, b: Vector2) = (b.x.toDouble() - a.x) * (a.y.toDouble() + b.y)

/** 1 if the directions are parallel, 0 if they're perpendicular. */
private fun alignment(aX: Double, aY: Double, bX: Double, bY: Double): Double {
    val lengths = length(aX, aY) * length(bX, bY)
    return if (lengths == 0.0) 0.0 else abs(dot(aX, aY, bX, bY)) / lengths
}

/** Writes the solutions of `ax³ + bx² + cx + d = 0` into [roots] and returns how many there are. */
internal fun solveCubic(roots: DoubleArray, a: Double, b: Double, c: Double, d: Double): Int {
    if (a != 0.0) {
        val bn = b / a
        val cn = c / a
        // above this ratio, the numerical error gets larger than if we treated a as zero
        if (abs(bn) < 1e6 && abs(cn) < 1e12)
            return solveNormedCubic(roots, bn, cn, d / a)
    }
    return solveQuadratic(roots, b, c, d)
}

private fun solveQuadratic(roots: DoubleArray, a: Double, b: Double, c: Double): Int {
    if (a == 0.0 || abs(b) > 1e12 * abs(a)) {
        if (b == 0.0)
            return 0
        roots[0] = -c / b
        return 1
    }

    val discriminant = b * b - 4 * a * c
    return when {
        discriminant > 0 -> {
            val root = sqrt(discriminant)
            roots[0] = (-b + root) / (2 * a)
            roots[1] = (-b - root) / (2 * a)
            2
        }

        discriminant == 0.0 -> {
            roots[0] = -b / (2 * a)
            1
        }

        else -> 0
    }
}

private fun solveNormedCubic(roots: DoubleArray, a: Double, b: Double, c: Double): Int {
    val q = (a * a - 3 * b) / 9
    val r = (a * (2 * a * a - 9 * b) + 27 * c) / 54
    val q3 = q * q * q
    val shift = a / 3

    if (r * r < q3) {
        val angle = acos((r / sqrt(q3)).coerceIn(-1.0, 1.0))
        val scale = -2 * sqrt(q)
        roots[0] = scale * cos(angle / 3) - shift
        roots[1] = scale * cos((angle + 2 * PI) / 3) - shift
        roots[2] = scale * cos((angle - 2 * PI) / 3) - shift
        return 3
    }

    val u = (if (r < 0) 1 else -1) * (abs(r) + sqrt(r * r - q3)).pow(1 / 3.0)
    val v = if (u == 0.0) 0.0 else q / u
    roots[0] = (u + v) - shift
    if (u == v || abs(u - v) < 1e-12 * abs(u + v)) {
        roots[1] = -0.5 * (u + v) - shift
        return 2
    }
    return 1
}
