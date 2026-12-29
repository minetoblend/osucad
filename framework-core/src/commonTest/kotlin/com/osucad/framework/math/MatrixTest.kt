// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val EPSILON = 1e-4f

private fun assertMatrix(expected: Matrix, actual: Matrix) {
    val ok = abs(expected.a - actual.a) < EPSILON &&
        abs(expected.b - actual.b) < EPSILON &&
        abs(expected.c - actual.c) < EPSILON &&
        abs(expected.d - actual.d) < EPSILON &&
        abs(expected.tx - actual.tx) < EPSILON &&
        abs(expected.ty - actual.ty) < EPSILON
    assertTrue(ok, "expected $expected but was $actual")
}

class MatrixTest {
    @Test
    fun identityLeavesPointUnchanged() {
        assertAlmostEquals(Vector2(3f, -4f), Matrix().transformPoint(3f, -4f))
    }

    @Test
    fun translate() {
        assertAlmostEquals(Vector2(4f, 6f), Matrix().translate(3f, 4f).transformPoint(1f, 2f))
    }

    @Test
    fun scaleNonUniform() {
        assertAlmostEquals(Vector2(2f, 6f), Matrix().scale(2f, 3f).transformPoint(1f, 2f))
    }

    @Test
    fun rotate90() {
        val m = Matrix().rotate(90.degrees)
        assertAlmostEquals(Vector2(0f, 1f), m.transformPoint(1f, 0f))
        assertAlmostEquals(Vector2(-1f, 0f), m.transformPoint(0f, 1f))
    }

    @Test
    fun shear() {
        assertAlmostEquals(Vector2(2f, 1f), Matrix().shear(2f, 0f).transformPoint(0f, 1f))
        assertAlmostEquals(Vector2(1f, 3f), Matrix().shear(0f, 3f).transformPoint(1f, 0f))
    }

    @Test
    fun shearByAngle() {
        // tan(45°) = 1
        assertAlmostEquals(Vector2(1f, 1f), Matrix().shear(45.degrees, 0.degrees).transformPoint(0f, 1f))
    }

    @Test
    fun operationsApplyAfterExistingTransform() {
        // translate, then scale: (1+2)*2
        assertAlmostEquals(Vector2(6f, 2f), Matrix().translate(2f, 0f).scale(2f).transformPoint(1f, 1f))
        // scale, then translate: 1*2+2
        assertAlmostEquals(Vector2(4f, 2f), Matrix().scale(2f).translate(2f, 0f).transformPoint(1f, 1f))
        // rotate (1,0) -> (0,1), then translate
        assertAlmostEquals(Vector2(10f, 1f), Matrix().rotate(90.degrees).translate(10f, 0f).transformPoint(1f, 0f))
        // translate, then rotate
        assertAlmostEquals(Vector2(0f, 11f), Matrix().translate(10f, 0f).rotate(90.degrees).transformPoint(1f, 0f))
    }

    @Test
    fun appendAppliesArgumentFirst() {
        val parent = Matrix().translate(10f, 0f)
        val local = Matrix().scale(2f)
        val world = Matrix().copyFrom(parent).append(local)
        // local first: (2,2), then parent: (12,2)
        assertAlmostEquals(Vector2(12f, 2f), world.transformPoint(1f, 1f))
    }

    @Test
    fun prependAppliesArgumentAfter() {
        val parent = Matrix().translate(10f, 0f)
        val local = Matrix().scale(2f)
        val world = Matrix().copyFrom(local).prepend(parent)
        assertAlmostEquals(Vector2(12f, 2f), world.transformPoint(1f, 1f))
    }

    @Test
    fun appendWithItself() {
        // m(p) = 2p + (1,0)  =>  m(m(p)) = 4p + (3,0)
        val m = Matrix().scale(2f).translate(1f, 0f)
        m.append(m)
        assertAlmostEquals(Vector2(7f, 4f), m.transformPoint(1f, 1f))
    }

    @Test
    fun prependWithItself() {
        val m = Matrix().scale(2f).translate(1f, 0f)
        m.prepend(m)
        assertAlmostEquals(Vector2(7f, 4f), m.transformPoint(1f, 1f))
    }

    @Test
    fun transformPointInverseMatchesInvert() {
        val m = Matrix().scale(2f, 3f).rotate(30.degrees).shear(0.5f, 0f).translate(10f, -5f)
        val p = Vector2(7f, 11f)

        assertAlmostEquals(m.copy().invert().transformPoint(p), m.transformPointInverse(p))
        assertAlmostEquals(p, m.transformPointInverse(m.transformPoint(p)))
    }

    @Test
    fun invertRoundTrip() {
        val m = Matrix().scale(2f, 3f).rotate(30.degrees).shear(0.5f, 0.2f).translate(5f, -7f)
        val inv = m.copy().invert()

        val p = Vector2(3f, -2f)
        assertAlmostEquals(p, inv.transformPoint(m.transformPoint(p)))
        assertMatrix(Matrix(), inv.copy().append(m))
        assertMatrix(Matrix(), inv.copy().prepend(m))
    }

    @Test
    fun determinantZeroWhenScaledToZero() {
        assertEquals(0f, Matrix().scale(0f, 1f).determinant)
    }

    @Test
    fun copyFromAndCopyTo() {
        val source = Matrix(1f, 2f, 3f, 4f, 5f, 6f)

        val target = Matrix()
        assertSame(target, target.copyFrom(source))
        assertMatrix(source, target)

        val other = Matrix()
        assertSame(other, source.copyTo(other))
        assertMatrix(source, other)
    }
}
