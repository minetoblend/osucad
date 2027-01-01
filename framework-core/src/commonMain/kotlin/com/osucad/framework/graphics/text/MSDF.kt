// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2027 Marvin Schürz
// SPDX-FileCopyrightText: 2014-2026 Viktor Chlumsky
// Ported from msdfgen (github.com/Chlumsky/msdfgen, commit 231498f);
// see MSDFGEN_LICENSE in this directory

package com.osucad.framework.graphics.text

import com.osucad.framework.math.Vector2
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Generates a multi-channel distance field with the regular distance in the alpha channel.
 * The outline is at 0.75, and values change by 1 over a distance of [radius] pixels.
 *
 * Contours are in pixels and can't overlap each other. A contour inside of another one is a hole, no matter which
 * way around it goes.
 *
 * @return RGBA pixels
 */
internal fun generateMsdf(contours: List<Contour>, width: Int, height: Int, radius: Float): ByteArray {
    val distances = MultiDistanceField(width, height)
    distances.generate(contours)
    distances.correctErrors()

    return ByteArray(width * height * 4) { i ->
        (255 * (0.75 + distances.values[i] / radius)).coerceIn(0.0, 255.0).roundToInt().toByte()
    }
}

/** Makes outer contours go one way around and holes the other, which is what gives the distances their sign. */
private fun orientContours(contours: List<Contour>): List<List<Edge>> {
    val outlines = contours.map { contour -> contour.edges.mapNotNull { it.simplify() } }.filter { it.isNotEmpty() }
    val polygons = outlines.map { edges ->
        edges.flatMap { edge -> List(POLYGON_STEPS) { edge.pointAt(it / POLYGON_STEPS.toFloat()) } }
    }

    return outlines.mapIndexed { i, edges ->
        // not a corner, since contours can touch each other there
        val point = edges[0].pointAt(0.5f)
        val depth = polygons.indices.count { it != i && polygons[it].containsPoint(point) }

        val isHole = depth % 2 == 1
        val isPositive = edges.sumOf { it.area } > 0
        if (isPositive == isHole) edges.asReversed().map { it.reversed() } else edges
    }
}

private const val POLYGON_STEPS = 8

private fun List<Vector2>.containsPoint(point: Vector2): Boolean {
    var inside = false
    var a = last()
    for (b in this) {
        if ((a.y > point.y) != (b.y > point.y) && point.x < a.x + (b.x - a.x) * (point.y - a.y) / (b.y - a.y))
            inside = !inside
        a = b
    }
    return inside
}

private const val CHANNELS = 4
private const val ALPHA = 3

private const val BLOCK_SIZE = 8

/** Distances in pixels, positive inside the shape. */
private class MultiDistanceField(private val width: Int, private val height: Int) {
    val values = DoubleArray(width * height * CHANNELS)

    fun generate(contours: List<Contour>) {
        val coloring = EdgeColoring()
        val edges = mutableListOf<EdgeSampler>()

        for (contour in orientContours(contours)) {
            val colored = coloring.colorEdges(contour)
            colored.mapIndexedTo(edges) { i, edge ->
                EdgeSampler(
                    previous = colored[(i + colored.size - 1) % colored.size].edge,
                    edge = edge.edge,
                    next = colored[(i + 1) % colored.size].edge,
                    color = edge.color,
                )
            }
        }

        for (top in 0 until height step BLOCK_SIZE) {
            for (left in 0 until width step BLOCK_SIZE)
                generateBlock(edges, left, top, min(left + BLOCK_SIZE, width), min(top + BLOCK_SIZE, height))
        }
    }

    private val channels = Array(3) { ChannelDistance(1 shl it) }
    private val result = EdgeDistance()
    private val nearbyEdges = mutableListOf<EdgeSampler>()
    private var previousX = 0.0
    private var previousY = 0.0

    /** Generates a small part of the image, where most edges can be ruled out for all pixels at once. */
    private fun generateBlock(edges: List<EdgeSampler>, left: Int, top: Int, right: Int, bottom: Int) {
        findNearbyEdges(edges, left, top, right, bottom)

        for (row in top until bottom) {
            for (i in 0 until right - left) {
                // going back and forth keeps consecutive pixels next to each other, so more edges can be skipped
                val column = if ((row - top) % 2 == 0) left + i else right - 1 - i
                val x = column + 0.5
                val y = row + 0.5

                val moved = length(x - previousX, y - previousY) * DELTA_FACTOR
                for (channel in channels)
                    channel.reset(moved)
                previousX = x
                previousY = y

                for (e in nearbyEdges.indices)
                    nearbyEdges[e].addTo(channels, x, y, result)

                val index = (row * width + column) * CHANNELS
                var closest = channels[0]
                for (c in channels.indices) {
                    values[index + c] = channels[c].resolve(x, y)
                    if (channels[c].isCloserThan(closest))
                        closest = channels[c]
                }
                values[index + ALPHA] = closest.distance
            }
        }
    }

    /**
     * Collects the edges that can affect any pixel in the block.
     *
     * Distances change by at most 1 per pixel, so the ones from the center tell us how close or far away an edge can
     * be from all other pixels.
     */
    private fun findNearbyEdges(edges: List<EdgeSampler>, left: Int, top: Int, right: Int, bottom: Int) {
        val centerX = (left + right) / 2.0
        val centerY = (top + bottom) / 2.0
        val blockRadius = length(right - left - 1.0, bottom - top - 1.0) / 2 * DELTA_FACTOR

        for (channel in channels)
            channel.centerDistance = Double.MAX_VALUE

        for (edge in edges) {
            edge.measureCenter(centerX, centerY, result)
            for (channel in channels) {
                if (channel.color and edge.color != 0)
                    channel.centerDistance = min(channel.centerDistance, edge.centerDistance)
            }
        }

        nearbyEdges.clear()
        for (edge in edges) {
            var reach = 0.0
            for (channel in channels) {
                if (channel.color and edge.color != 0)
                    reach = max(reach, channel.centerDistance)
            }

            // once since the closest edge can be further away from a pixel, and once since this one can be closer
            if (edge.isNearCenter(centerX, centerY, reach + 2 * blockRadius, blockRadius))
                nearbyEdges += edge
        }
    }

    /** Falls back to a single distance for pixels that would show up as specks when they're interpolated. */
    fun correctErrors() {
        for (i in 0 until width * height) {
            val index = i * CHANNELS
            val trueDistance = values[index + ALPHA]
            if (median(index) * trueDistance < 0)
                setChannels(index, trueDistance)
        }

        equalizeClashes(MAX_CHANGE, straightNeighbors)
        equalizeClashes(MAX_CHANGE * 2, diagonalNeighbors)
    }

    private fun equalizeClashes(threshold: Double, neighbors: List<IntArray>) {
        val clashes = mutableListOf<Int>()

        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = (y * width + x) * CHANNELS
                val isClash = neighbors.any { [dx, dy] ->
                    x + dx in 0 until width && y + dy in 0 until height &&
                        isClash(index, index + (dy * width + dx) * CHANNELS, threshold)
                }
                if (isClash)
                    clashes += index
            }
        }

        for (index in clashes)
            setChannels(index, median(index))
    }

    /** Whether two of the channels change by more than is possible for the distance between the pixels. */
    private fun isClash(a: Int, b: Int, threshold: Double): Boolean {
        val change0 = abs(values[a] - values[b])
        val change1 = abs(values[a + 1] - values[b + 1])
        val change2 = abs(values[a + 2] - values[b + 2])

        val middle = max(min(change0, change1), min(max(change0, change1), change2))
        if (middle < threshold)
            return false

        // the other pixel has already been equalized
        if (values[b] == values[b + 1] && values[b] == values[b + 2])
            return false

        // only the pixel that's further away from the outline gets changed
        val smallest = when {
            change2 <= change0 && change2 <= change1 -> 2
            change1 <= change0 -> 1
            else -> 0
        }
        return abs(values[a + smallest]) >= abs(values[b + smallest])
    }

    private fun median(index: Int): Double {
        val r = values[index]
        val g = values[index + 1]
        val b = values[index + 2]
        return max(min(r, g), min(max(r, g), b))
    }

    private fun setChannels(index: Int, distance: Double) {
        for (c in 0 until ALPHA)
            values[index + c] = distance
    }
}

/** Distances can't change by more than 1 per pixel, with some room for rounding errors. */
private const val MAX_CHANGE = 1.001

private val straightNeighbors: List<IntArray> = [
    intArrayOf(-1, 0),
    intArrayOf(1, 0),
    intArrayOf(0, -1),
    intArrayOf(0, 1),
]

private val diagonalNeighbors: List<IntArray> = [
    intArrayOf(-1, -1),
    intArrayOf(1, -1),
    intArrayOf(-1, 1),
    intArrayOf(1, 1),
]

private const val DELTA_FACTOR = 1.001

/** The distance of one channel for the current pixel. */
private class ChannelDistance(val color: Int) {
    /** Distance from the current block's center to the closest edge in this channel. */
    var centerDistance = 0.0

    var distance = -Double.MAX_VALUE
        private set
    private var alignment = 0.0
    private var nearestEdge: Edge? = null
    private var nearestParam = 0.0

    // closest distances to the edges' extensions past their ends
    private var negativePerpendicular = -Double.MAX_VALUE
    private var positivePerpendicular = Double.MAX_VALUE

    /** Starts the next pixel, where the distance can at most be the previous one plus how far we [moved]. */
    fun reset(moved: Double) {
        distance += nonZeroSign(distance) * moved
        alignment = 1.0
        nearestEdge = null
        nearestParam = 0.0
        negativePerpendicular = -abs(distance)
        positivePerpendicular = abs(distance)
    }

    fun isCloserThan(other: ChannelDistance) = isCloser(distance, alignment, other.distance, other.alignment)

    fun isWithinReach(distance: Double) = distance <= abs(this.distance)

    fun isPerpendicularWithinReach(distance: Double, moved: Double) =
        if (distance < 0)
            distance + moved >= negativePerpendicular
        else
            distance - moved <= positivePerpendicular

    fun add(edge: Edge, result: EdgeDistance) {
        if (isCloser(result.distance, result.alignment, distance, alignment)) {
            distance = result.distance
            alignment = result.alignment
            nearestEdge = edge
            nearestParam = result.param
        }
    }

    fun addPerpendicular(distance: Double) {
        if (distance <= 0 && distance > negativePerpendicular)
            negativePerpendicular = distance
        if (distance >= 0 && distance < positivePerpendicular)
            positivePerpendicular = distance
    }

    fun resolve(x: Double, y: Double): Double {
        val closest = if (distance < 0) negativePerpendicular else positivePerpendicular
        val edge = nearestEdge ?: return closest

        val perpendicular = when {
            nearestParam < 0 -> perpendicularDistance(x, y, edge.start, edge.startDirection, before = true)
            nearestParam > 1 -> perpendicularDistance(x, y, edge.end, edge.endDirection, before = false)
            else -> distance
        }
        return if (abs(perpendicular) < abs(closest)) perpendicular else closest
    }

    /** Distance to the edge's extension if the point is next to it, otherwise the regular [distance]. */
    private fun perpendicularDistance(
        x: Double,
        y: Double,
        corner: Vector2,
        direction: Vector2,
        before: Boolean,
    ): Double {
        val dx = x - corner.x
        val dy = y - corner.y
        val along = dot(dx, dy, direction.x.toDouble(), direction.y.toDouble())
        if (if (before) along >= 0 else along <= 0)
            return distance

        val perpendicular = cross(dx, dy, direction.x.toDouble(), direction.y.toDouble())
        return if (abs(perpendicular) <= abs(distance)) perpendicular else distance
    }

    private fun isCloser(distance: Double, alignment: Double, otherDistance: Double, otherAlignment: Double): Boolean {
        val a = abs(distance)
        val b = abs(otherDistance)
        return a < b || (a == b && alignment < otherAlignment)
    }
}

/** Adds an edge's distance to its channels, and remembers it to skip pixels where the edge is too far away. */
private class EdgeSampler(previous: Edge, private val edge: Edge, next: Edge, val color: Int) {
    private val startX = edge.start.x.toDouble()
    private val startY = edge.start.y.toDouble()
    private val endX = edge.end.x.toDouble()
    private val endY = edge.end.y.toDouble()

    private val startDirX = edge.startDirection.x.toDouble()
    private val startDirY = edge.startDirection.y.toDouble()
    private val endDirX = edge.endDirection.x.toDouble()
    private val endDirY = edge.endDirection.y.toDouble()

    // directions halfway between this edge and the ones next to it, perpendicular to the line that separates them
    private val startSplit = (previous.endDirection + edge.startDirection).normalizedOrZero()
    private val endSplit = (edge.endDirection + next.startDirection).normalizedOrZero()

    // from the last pixel where this wasn't skipped
    private var lastX = 0.0
    private var lastY = 0.0
    private var lastDistance = 0.0
    private var lastStartSide = 0.0
    private var lastEndSide = 0.0
    private var lastStartPerpendicular = 0.0
    private var lastEndPerpendicular = 0.0

    /** Distance from the current block's center. */
    var centerDistance = 0.0
        private set

    fun measureCenter(x: Double, y: Double, result: EdgeDistance) {
        edge.signedDistance(x, y, result)
        centerDistance = abs(result.distance)
    }

    /** Whether the edge or one of its extensions past the ends is within [reach] of the block's center. */
    fun isNearCenter(x: Double, y: Double, reach: Double, blockRadius: Double): Boolean {
        if (centerDistance <= reach)
            return true

        val apX = x - startX
        val apY = y - startY
        if (abs(cross(apX, apY, startDirX, startDirY)) <= reach &&
            dot(apX, apY, startDirX, startDirY) < blockRadius &&
            dot(apX, apY, startSplit.x.toDouble(), startSplit.y.toDouble()) > -blockRadius
        ) return true

        val bpX = x - endX
        val bpY = y - endY
        return abs(cross(bpX, bpY, endDirX, endDirY)) <= reach &&
            dot(bpX, bpY, endDirX, endDirY) > -blockRadius &&
            dot(bpX, bpY, endSplit.x.toDouble(), endSplit.y.toDouble()) < blockRadius
    }

    fun addTo(channels: Array<ChannelDistance>, x: Double, y: Double, result: EdgeDistance) {
        if (!isRelevant(channels, x, y))
            return

        edge.signedDistance(x, y, result)
        for (channel in channels) {
            if (channel.color and color != 0)
                channel.add(edge, result)
        }

        lastX = x
        lastY = y
        lastDistance = abs(result.distance)

        val apX = x - startX
        val apY = y - startY
        val bpX = x - endX
        val bpY = y - endY

        lastStartSide = dot(apX, apY, startSplit.x.toDouble(), startSplit.y.toDouble())
        lastEndSide = -dot(bpX, bpY, endSplit.x.toDouble(), endSplit.y.toDouble())

        if (lastStartSide > 0) {
            lastStartPerpendicular = result.distance
            if (dot(apX, apY, startDirX, startDirY) < 0) {
                val perpendicular = cross(apX, apY, startDirX, startDirY)
                if (abs(perpendicular) < lastDistance) {
                    lastStartPerpendicular = perpendicular
                    addPerpendicular(channels, perpendicular)
                }
            }
        }

        if (lastEndSide > 0) {
            lastEndPerpendicular = result.distance
            if (dot(bpX, bpY, endDirX, endDirY) > 0) {
                val perpendicular = cross(bpX, bpY, endDirX, endDirY)
                if (abs(perpendicular) < lastDistance) {
                    lastEndPerpendicular = perpendicular
                    addPerpendicular(channels, perpendicular)
                }
            }
        }
    }

    private fun addPerpendicular(channels: Array<ChannelDistance>, distance: Double) {
        for (channel in channels) {
            if (channel.color and color != 0)
                channel.addPerpendicular(distance)
        }
    }

    private fun isRelevant(channels: Array<ChannelDistance>, x: Double, y: Double): Boolean {
        val moved = length(x - lastX, y - lastY) * DELTA_FACTOR

        if (abs(lastStartSide) < moved || abs(lastEndSide) < moved)
            return true

        for (channel in channels) {
            if (channel.color and color == 0)
                continue

            if (channel.isWithinReach(lastDistance - moved) ||
                lastStartSide > 0 && channel.isPerpendicularWithinReach(lastStartPerpendicular, moved) ||
                lastEndSide > 0 && channel.isPerpendicularWithinReach(lastEndPerpendicular, moved)
            ) return true
        }

        return false
    }
}
