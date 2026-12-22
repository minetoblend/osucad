// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import java.nio.ByteBuffer
import java.nio.ByteOrder

actual class NativeBuffer actual constructor(actual val byteSize: Int) {
    private val buffer = ByteBuffer.allocateDirect(byteSize).order(ByteOrder.nativeOrder())

    actual fun getByte(offset: Int): Byte = buffer.get(offset)

    actual fun setByte(offset: Int, value: Byte) {
        buffer.put(offset, value)
    }

    actual fun getUByte(offset: Int): UByte = buffer.get(offset).toUByte()

    actual fun setUByte(offset: Int, value: UByte) {
        buffer.put(offset, value.toByte())
    }

    actual fun getShort(offset: Int): Short = buffer.getShort(offset)

    actual fun setShort(offset: Int, value: Short) {
        buffer.putShort(offset, value)
    }

    actual fun getUShort(offset: Int): UShort = buffer.getShort(offset).toUShort()

    actual fun setUShort(offset: Int, value: UShort) {
        buffer.putShort(offset, value.toShort())
    }

    actual fun getInt(offset: Int): Int = buffer.getInt(offset)

    actual fun setInt(offset: Int, value: Int) {
        buffer.putInt(offset, value)
    }

    actual fun getUInt(offset: Int): UInt = buffer.getInt(offset).toUInt()

    actual fun setUInt(offset: Int, value: UInt) {
        buffer.putInt(offset, value.toInt())
    }

    actual fun getFloat(offset: Int): Float = buffer.getFloat(offset)

    actual fun setFloat(offset: Int, value: Float) {
        buffer.putFloat(offset, value)
    }
}
