// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val alphaTable = DoubleArray(256) { i ->
    when (i) {
        255 -> -INFINITE_DISTANCE
        else -> {
            val d = 0.5 - (i / 255.0)
            d * abs(d)
        }
    }
}


fun generateSdf(alpha: ByteArray, width: Int, height: Int, radius: Float): ByteArray {
    val inner = DoubleArray(alpha.size)
    val outer = DoubleArray(alpha.size) { INFINITE_DISTANCE }

    for (i in alpha.indices) {
        val a = alpha[i].toUByte().toInt()
        if (a == 0) continue
        val t = alphaTable[a]
        outer[i] = max(0.0, t)
        inner[i] = max(0.0, -t)
    }

    squaredDistanceTransform(outer, width, height)
    squaredDistanceTransform(inner, width, height)

    return ByteArray(alpha.size) { i ->
        val value = 255 - 255 * ((sqrt(outer[i]) - sqrt(inner[i])) /  radius + 0.25)

        value.coerceIn(0.0, 255.0).roundToInt().toByte()
    }
}
