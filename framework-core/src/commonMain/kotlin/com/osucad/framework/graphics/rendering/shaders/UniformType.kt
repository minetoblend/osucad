// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Matrix4
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector3
import com.osucad.framework.math.Vector4

sealed class UniformType<T : Any>(
    val std140Size: Int,
    val alignment: Int,
) {
    abstract fun writeValue(buffer: NativeBuffer, offset: Int, value: T)

    open fun copyValue(value: T): T = value

    object F32 : UniformType<Float>(4, 4) {
        override fun writeValue(buffer: NativeBuffer, offset: Int, value: Float) {
            buffer.setFloat(offset, value)
        }
    }

    object Vec2 : UniformType<Vector2>(8, 8) {
        override fun writeValue(buffer: NativeBuffer, offset: Int, value: Vector2) {
            buffer.setFloat(offset, value.x)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.y)
        }
    }

    object Vec3 : UniformType<Vector3>(12, 16) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Vector3
        ) {
            buffer.setFloat(offset, value.x)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.y)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, value.z)
        }
    }

    object Vec4 : UniformType<Vector4>(16, 16) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Vector4,
        ) {
            buffer.setFloat(offset, value.x)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.y)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, value.z)
            buffer.setFloat(offset + Float.SIZE_BYTES * 3, value.w)
        }
    }

    object Color : UniformType<Color4>(16, 16) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Color4,
        ) {
            buffer.setFloat(offset, value.r)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.g)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, value.b)
            buffer.setFloat(offset + Float.SIZE_BYTES * 3, value.a)
        }
    }

    object PremultipliedColor : UniformType<Color4>(16, 16) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Color4,
        ) {
            val a = value.a

            buffer.setFloat(offset, value.r * a)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.g * a)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, value.b * a)
            buffer.setFloat(offset + Float.SIZE_BYTES * 3, a)
        }
    }

    object I32 : UniformType<Int>(4, 4) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Int
        ) {
            buffer.setInt(offset, value)
        }
    }

    object Mat3 : UniformType<Matrix>(48, 16) {
        override fun writeValue(buffer: NativeBuffer, offset: Int, value: Matrix) {
            buffer.setFloat(offset, value.a)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.b)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, 0f)

            buffer.setFloat(offset + Float.SIZE_BYTES * 4, value.c)
            buffer.setFloat(offset + Float.SIZE_BYTES * 5, value.d)
            buffer.setFloat(offset + Float.SIZE_BYTES * 6, 0f)

            buffer.setFloat(offset + Float.SIZE_BYTES * 8, value.tx)
            buffer.setFloat(offset + Float.SIZE_BYTES * 9, value.ty)
            buffer.setFloat(offset + Float.SIZE_BYTES * 10, 1f)
        }

        override fun copyValue(value: Matrix): Matrix = value.copy()
    }

    object Mat4 : UniformType<Matrix4>(64, 16) {
        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Matrix4
        ) {
            buffer.setFloat(offset, value.m00)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.m01)
            buffer.setFloat(offset + Float.SIZE_BYTES * 2, value.m02)
            buffer.setFloat(offset + Float.SIZE_BYTES * 3, value.m03)
            buffer.setFloat(offset + Float.SIZE_BYTES * 4, value.m10)
            buffer.setFloat(offset + Float.SIZE_BYTES * 5, value.m11)
            buffer.setFloat(offset + Float.SIZE_BYTES * 6, value.m12)
            buffer.setFloat(offset + Float.SIZE_BYTES * 7, value.m13)
            buffer.setFloat(offset + Float.SIZE_BYTES * 8, value.m20)
            buffer.setFloat(offset + Float.SIZE_BYTES * 9, value.m21)
            buffer.setFloat(offset + Float.SIZE_BYTES * 10, value.m22)
            buffer.setFloat(offset + Float.SIZE_BYTES * 11, value.m23)
            buffer.setFloat(offset + Float.SIZE_BYTES * 12, value.m30)
            buffer.setFloat(offset + Float.SIZE_BYTES * 13, value.m31)
            buffer.setFloat(offset + Float.SIZE_BYTES * 14, value.m32)
            buffer.setFloat(offset + Float.SIZE_BYTES * 15, value.m33)
        }

        override fun copyValue(value: Matrix4): Matrix4 = value.copy()
    }

    class Array<T : Any>(
        val elementType: UniformType<T>,
        val size: Int,
    ) : UniformType<List<T>>((elementType.std140Size align 16) * size, 16) {
        val stride = elementType.std140Size align 16

        override fun copyValue(value: List<T>): List<T> = value.toList()

        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: List<T>
        ) {

            require(value.size == size) { "Expected list of size $size, got ${value.size}" }

            for (i in 0 until size) {
                elementType.writeValue(buffer, offset + stride * i, value[i])
            }
        }
    }
}
