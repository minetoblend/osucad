// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2027 Marvin Schürz
// SPDX-FileCopyrightText: 2014-2026 Viktor Chlumsky
// Ported from msdfgen (github.com/Chlumsky/msdfgen, commit 231498f);
// see MSDFGEN_LICENSE in this directory

package com.osucad.framework.graphics.text

import com.osucad.framework.math.Vector2
import kotlin.math.abs
import kotlin.math.sin

internal const val RED = 1
internal const val GREEN = 2
internal const val BLUE = 4
internal const val WHITE = RED or GREEN or BLUE

/** @param color the channels that the edge is part of */
internal class ColoredEdge(val edge: Edge, val color: Int)

/**
 * Decides which channels each edge goes into.
 *
 * Every edge gets two of the three, and they change at each corner. The edges on both sides of a corner then have
 * only one channel in common, which is what makes it possible to get the exact corner back from the median.
 */
internal class EdgeColoring {
    private var color = GREEN or BLUE

    fun colorEdges(edges: List<Edge>): List<ColoredEdge> {
        val corners = edges.indices.filter { i ->
            val previous = if (i == 0) edges.last() else edges[i - 1]
            isCorner(previous.endDirection, edges[i].startDirection)
        }

        return when (corners.size) {
            0 -> {
                switchColor()
                edges.map { ColoredEdge(it, color) }
            }

            1 -> colorTeardrop(edges.startingAt(corners[0]))
            else -> colorBetweenCorners(edges.startingAt(corners[0]), corners.map { it - corners[0] })
        }
    }

    /** With a single corner the color has to change somewhere along the way, which is done by going through white. */
    private fun colorTeardrop(edges: List<Edge>): List<ColoredEdge> {
        switchColor()
        val first = color
        switchColor()
        val colors = [first, WHITE, color]

        val parts = if (edges.size < 3) edges.flatMap { it.splitInThirds() } else edges
        return parts.mapIndexed { i, edge -> ColoredEdge(edge, colors[(3 * i + 1) / parts.size]) }
    }

    private fun colorBetweenCorners(edges: List<Edge>, corners: List<Int>): List<ColoredEdge> {
        switchColor()
        val initialColor = color

        return edges.mapIndexed { i, edge ->
            if (i != 0 && i in corners) {
                // the last section also touches the first one
                if (i == corners.last())
                    switchColor(avoid = initialColor)
                else
                    switchColor()
            }
            ColoredEdge(edge, color)
        }
    }

    private fun switchColor() {
        val shifted = color shl 1
        color = (shifted or (shifted shr 3)) and WHITE
    }

    private fun switchColor(avoid: Int) {
        when (val shared = color and avoid) {
            RED, GREEN, BLUE -> color = shared xor WHITE
            else -> switchColor()
        }
    }
}

/** Anything that turns by more than about 8 degrees. */
private val cornerThreshold = sin(3.0)

private fun isCorner(a: Vector2, b: Vector2) = (a dot b) <= 0 || abs(cross(a, b)) > cornerThreshold

private fun List<Edge>.startingAt(index: Int) = drop(index) + take(index)
