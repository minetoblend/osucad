// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Vector4
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotEquals

/** Checks that arrays end up in the buffer the way a std140 uniform block expects them. */
class UniformArrayTest {
    private class FloatGroup : UniformGroup("Floats") {
        var before by f32("uBefore", 1f)
        val array = f32Array("uArray", 3, initialValue = 2f)
        var after by f32("uAfter", 3f)
    }

    private class VectorGroup : UniformGroup("Vectors") {
        val array = vec4Array("uArray", 4)
    }

    private class MatrixGroup : UniformGroup("Matrices") {
        val array = mat3Array("uArray", 2)
    }

    private fun UniformGroup.floatAt(offset: Int) = buffer.data.getFloat(offset)

    @Test
    fun elementsOfAFloatArrayArePaddedTo16Bytes() {
        val group = FloatGroup()

        assertEquals(16, group.array.offset)
        assertEquals(1f, group.floatAt(0))
        assertEquals([2f, 2f, 2f], [16, 32, 48].map { group.floatAt(it) })
        assertEquals(3f, group.floatAt(64))
        assertEquals(80, group.byteSize)
    }

    @Test
    fun settingAnElementOnlyWritesThatElement() {
        val group = FloatGroup()
        group.array[1] = 5f

        assertEquals(5f, group.array[1])
        assertEquals([1f, 2f, 5f, 2f, 3f], [0, 16, 32, 48, 64].map { group.floatAt(it) })
    }

    @Test
    fun vectorsAreTightlyPacked() {
        val group = VectorGroup()
        group.array[3] = Vector4(1f, 2f, 3f, 4f)

        assertEquals(64, group.byteSize)
        assertEquals([0f, 1f, 2f, 3f, 4f], [44, 48, 52, 56, 60].map { group.floatAt(it) })
    }

    @Test
    fun onlyChangesInvalidateTheBuffer() {
        val group = VectorGroup()
        val version = group.buffer.version

        group.array[0] = Vector4(0f, 0f, 0f, 0f)
        assertEquals(version, group.buffer.version)

        group.array[0] = Vector4(1f, 0f, 0f, 0f)
        assertNotEquals(version, group.buffer.version)
    }

    @Test
    fun changingAMatrixAfterwardsDoesNotChangeTheArray() {
        val group = MatrixGroup()
        val matrix = Matrix(tx = 5f)
        group.array[1] = matrix

        // tx is the first value of the third column, and a matrix takes up 48 bytes
        val offset = 48 + 32
        assertEquals(5f, group.floatAt(offset))

        matrix.tx = 10f
        group.array[1].tx = 20f
        assertEquals(5f, group.array[1].tx)

        group.array[1] = matrix
        assertEquals(10f, group.floatAt(offset))
    }

    @Test
    fun indicesOutsideOfTheArray() {
        val group = FloatGroup()

        assertFails { group.array[3] = 1f }
        assertFails { group.array[-1] = 1f }
        assertEquals(3f, group.after)
        assertEquals(3f, group.floatAt(64))
    }
}
