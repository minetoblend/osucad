// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val EPSILON = 1e-4f

private fun assertVec(expected: Vector2, actual: Vector2) {
    assertTrue(
        abs(expected.x - actual.x) < EPSILON && abs(expected.y - actual.y) < EPSILON,
        "expected $expected but was $actual",
    )
}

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
        assertVec(Vector2(3f, -4f), Matrix().transformPoint(3f, -4f))
    }

    @Test
    fun translate() {
        assertVec(Vector2(4f, 6f), Matrix().translate(3f, 4f).transformPoint(1f, 2f))
    }

    @Test
    fun scaleNonUniform() {
        assertVec(Vector2(2f, 6f), Matrix().scale(2f, 3f).transformPoint(1f, 2f))
    }

    @Test
    fun rotate90() {
        val m = Matrix().rotate(90.degrees)
        assertVec(Vector2(0f, 1f), m.transformPoint(1f, 0f))
        assertVec(Vector2(-1f, 0f), m.transformPoint(0f, 1f))
    }

    @Test
    fun shear() {
        assertVec(Vector2(2f, 1f), Matrix().shear(2f, 0f).transformPoint(0f, 1f))
        assertVec(Vector2(1f, 3f), Matrix().shear(0f, 3f).transformPoint(1f, 0f))
    }

    @Test
    fun shearByAngle() {
        // tan(45°) = 1
        assertVec(Vector2(1f, 1f), Matrix().shear(45.degrees, 0.degrees).transformPoint(0f, 1f))
    }

    @Test
    fun operationsApplyAfterExistingTransform() {
        // translate, then scale: (1+2)*2
        assertVec(Vector2(6f, 2f), Matrix().translate(2f, 0f).scale(2f).transformPoint(1f, 1f))
        // scale, then translate: 1*2+2
        assertVec(Vector2(4f, 2f), Matrix().scale(2f).translate(2f, 0f).transformPoint(1f, 1f))
        // rotate (1,0) -> (0,1), then translate
        assertVec(Vector2(10f, 1f), Matrix().rotate(90.degrees).translate(10f, 0f).transformPoint(1f, 0f))
        // translate, then rotate
        assertVec(Vector2(0f, 11f), Matrix().translate(10f, 0f).rotate(90.degrees).transformPoint(1f, 0f))
    }

    @Test
    fun appendAppliesArgumentFirst() {
        val parent = Matrix().translate(10f, 0f)
        val local = Matrix().scale(2f)
        val world = Matrix().copyFrom(parent).append(local)
        // local first: (2,2), then parent: (12,2)
        assertVec(Vector2(12f, 2f), world.transformPoint(1f, 1f))
    }

    @Test
    fun prependAppliesArgumentAfter() {
        val parent = Matrix().translate(10f, 0f)
        val local = Matrix().scale(2f)
        val world = Matrix().copyFrom(local).prepend(parent)
        assertVec(Vector2(12f, 2f), world.transformPoint(1f, 1f))
    }

    @Test
    fun appendWithItself() {
        // m(p) = 2p + (1,0)  =>  m(m(p)) = 4p + (3,0)
        val m = Matrix().scale(2f).translate(1f, 0f)
        m.append(m)
        assertVec(Vector2(7f, 4f), m.transformPoint(1f, 1f))
    }

    @Test
    fun prependWithItself() {
        val m = Matrix().scale(2f).translate(1f, 0f)
        m.prepend(m)
        assertVec(Vector2(7f, 4f), m.transformPoint(1f, 1f))
    }

    @Test
    fun invertRoundTrip() {
        val m = Matrix().scale(2f, 3f).rotate(30.degrees).shear(0.5f, 0.2f).translate(5f, -7f)
        val inv = m.copy().invert()

        val p = Vector2(3f, -2f)
        assertVec(p, inv.transformPoint(m.transformPoint(p)))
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
