// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import js.buffer.ArrayBuffer
import js.buffer.DataView
import js.typedarrays.Uint8Array
import kotlin.math.min

actual class NativeBuffer actual constructor(byteSize: Int) {
    actual val byteSize: Int get() = arrayBuffer.byteLength

    internal var arrayBuffer = ArrayBuffer(byteSize)
    private var view = DataView(arrayBuffer)

    actual fun getByte(offset: Int): Byte = view.getInt8(offset)

    actual fun setByte(offset: Int, value: Byte) {
        view.setInt8(offset, value)
    }

    actual fun getUByte(offset: Int): UByte = view.getUint8(offset).toUByte()

    actual fun setUByte(offset: Int, value: UByte) {
        view.setUint8(offset, value.toByte())
    }

    actual fun getShort(offset: Int): Short = view.getInt16(offset, littleEndian = true)

    actual fun setShort(offset: Int, value: Short) {
        view.setInt16(offset, value, littleEndian = true)
    }

    actual fun getUShort(offset: Int): UShort = view.getUint16(offset, littleEndian = true).toUShort()

    actual fun setUShort(offset: Int, value: UShort) {
        view.setUint16(offset, value.toShort(), littleEndian = true)
    }

    actual fun getInt(offset: Int): Int = view.getInt32(offset, littleEndian = true)

    actual fun setInt(offset: Int, value: Int) {
        view.setInt32(offset, value, littleEndian = true)
    }

    actual fun getUInt(offset: Int): UInt = view.getUint32(offset, littleEndian = true).toUInt()

    actual fun setUInt(offset: Int, value: UInt) {
        view.setUint32(offset, value.toInt(), littleEndian = true)
    }

    actual fun getFloat(offset: Int): Float = view.getFloat32(offset, littleEndian = true)

    actual fun setFloat(offset: Int, value: Float) {
        view.setFloat32(offset, value, littleEndian = true)
    }

    actual fun resize(size: Int) {
        val newBuffer = ArrayBuffer(size)
        Uint8Array(newBuffer).set(Uint8Array(arrayBuffer, 0, min(arrayBuffer.byteLength, size)))
        arrayBuffer = newBuffer
        view = DataView(newBuffer)
    }
}
