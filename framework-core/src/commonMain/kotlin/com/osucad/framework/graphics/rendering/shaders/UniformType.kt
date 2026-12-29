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
    abstract fun readValue(buffer: NativeBuffer, offset: Int): T

    abstract fun writeValue(buffer: NativeBuffer, offset: Int, value: T)

    open fun copyValue(value: T): T = value

    object F32 : UniformType<Float>(4, 4) {
        override fun readValue(buffer: NativeBuffer, offset: Int): Float = buffer.getFloat(offset)

        override fun writeValue(buffer: NativeBuffer, offset: Int, value: Float) {
            buffer.setFloat(offset, value)
        }
    }

    object Vec2 : UniformType<Vector2>(8, 8) {
        override fun readValue(buffer: NativeBuffer, offset: Int): Vector2 = Vector2(
            buffer.getFloat(offset),
            buffer.getFloat(offset + Float.SIZE_BYTES),
        )

        override fun writeValue(buffer: NativeBuffer, offset: Int, value: Vector2) {
            buffer.setFloat(offset, value.x)
            buffer.setFloat(offset + Float.SIZE_BYTES, value.y)
        }
    }

    object Vec3 : UniformType<Vector3>(12, 16) {
        override fun readValue(
            buffer: NativeBuffer,
            offset: Int
        ): Vector3 {
            return Vector3(
                buffer.getFloat(offset),
                buffer.getFloat(offset + Float.SIZE_BYTES),
                buffer.getFloat(offset + Float.SIZE_BYTES * 2)
            )
        }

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
        override fun readValue(
            buffer: NativeBuffer,
            offset: Int,
        ): Vector4 {
            return Vector4(
                buffer.getFloat(offset),
                buffer.getFloat(offset + Float.SIZE_BYTES),
                buffer.getFloat(offset + Float.SIZE_BYTES * 2),
                buffer.getFloat(offset + Float.SIZE_BYTES * 3),
            )
        }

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
        override fun readValue(
            buffer: NativeBuffer,
            offset: Int,
        ): Color4 {
            return Color4(
                buffer.getFloat(offset),
                buffer.getFloat(offset + Float.SIZE_BYTES),
                buffer.getFloat(offset + Float.SIZE_BYTES * 2),
                buffer.getFloat(offset + Float.SIZE_BYTES * 3),
            )
        }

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
        override fun readValue(
            buffer: NativeBuffer,
            offset: Int,
        ): Color4 {
            val a = buffer.getFloat(offset + Float.SIZE_BYTES * 3)

            if (a == 0f)
                return Color4.Transparent

            return Color4(
                buffer.getFloat(offset) / a,
                buffer.getFloat(offset + Float.SIZE_BYTES) / a,
                buffer.getFloat(offset + Float.SIZE_BYTES * 2) / a,
                a,
            )
        }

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
        override fun readValue(buffer: NativeBuffer, offset: Int): Int = buffer.getInt(offset)

        override fun writeValue(
            buffer: NativeBuffer,
            offset: Int,
            value: Int
        ) {
            buffer.setInt(offset, value)
        }
    }

    object Mat3 : UniformType<Matrix>(48, 16) {
        override fun readValue(buffer: NativeBuffer, offset: Int): Matrix = Matrix(
            a = buffer.getFloat(offset),
            b = buffer.getFloat(offset + Float.SIZE_BYTES),
            c = buffer.getFloat(offset + Float.SIZE_BYTES * 4),
            d = buffer.getFloat(offset + Float.SIZE_BYTES * 5),
            tx = buffer.getFloat(offset + Float.SIZE_BYTES * 8),
            ty = buffer.getFloat(offset + Float.SIZE_BYTES * 9),
        )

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
        override fun readValue(
            buffer: NativeBuffer,
            offset: Int
        ): Matrix4 {
            return Matrix4(
                buffer.getFloat(offset),
                buffer.getFloat(offset + Float.SIZE_BYTES),
                buffer.getFloat(offset + Float.SIZE_BYTES * 2),
                buffer.getFloat(offset + Float.SIZE_BYTES * 3),
                buffer.getFloat(offset + Float.SIZE_BYTES * 4),
                buffer.getFloat(offset + Float.SIZE_BYTES * 5),
                buffer.getFloat(offset + Float.SIZE_BYTES * 6),
                buffer.getFloat(offset + Float.SIZE_BYTES * 7),
                buffer.getFloat(offset + Float.SIZE_BYTES * 8),
                buffer.getFloat(offset + Float.SIZE_BYTES * 9),
                buffer.getFloat(offset + Float.SIZE_BYTES * 10),
                buffer.getFloat(offset + Float.SIZE_BYTES * 11),
                buffer.getFloat(offset + Float.SIZE_BYTES * 12),
                buffer.getFloat(offset + Float.SIZE_BYTES * 13),
                buffer.getFloat(offset + Float.SIZE_BYTES * 14),
                buffer.getFloat(offset + Float.SIZE_BYTES * 15),
            )
        }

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
}

