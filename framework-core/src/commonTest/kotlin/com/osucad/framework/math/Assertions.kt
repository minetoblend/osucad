// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.test.assertTrue

fun assertAlmostEquals(expected: Vector2, actual: Vector2, tolerance: Float = FLOAT_SIGMA) {
    assertTrue(expected.almostEquals(actual, tolerance), "expected $expected but was $actual")
}
