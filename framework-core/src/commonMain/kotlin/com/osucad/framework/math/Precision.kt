// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.abs

internal const val FLOAT_SIGMA = 1e-3f
internal const val DOUBLE_SIGMA = 1e-7

fun Float.almostEquals(other: Float, tolerance: Float) = abs(this - other) < tolerance
infix fun Float.almostEquals(other: Float) = almostEquals(other, FLOAT_SIGMA)

fun Double.almostEquals(other: Double, tolerance: Double) = abs(this - other) < tolerance
infix fun Double.almostEquals(other: Double) = almostEquals(other, DOUBLE_SIGMA)
fun Vector2.almostEquals(other: Vector2, tolerance: Float) =
    x.almostEquals(other.x, tolerance) && y.almostEquals(other.y, tolerance)

infix fun Vector2.almostEquals(other: Vector2) = almostEquals(other, FLOAT_SIGMA)
