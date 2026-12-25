// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

expect class NativeBuffer(
    byteSize: Int
) {
    val byteSize: Int

    fun getByte(offset: Int): Byte
    fun setByte(offset: Int, value: Byte)

    fun getUByte(offset: Int): UByte
    fun setUByte(offset: Int, value: UByte)

    fun getShort(offset: Int): Short
    fun setShort(offset: Int, value: Short)

    fun getUShort(offset: Int): UShort
    fun setUShort(offset: Int, value: UShort)

    fun getInt(offset: Int): Int
    fun setInt(offset: Int, value: Int)

    fun getUInt(offset: Int): UInt
    fun setUInt(offset: Int, value: UInt)

    fun getFloat(offset: Int): Float
    fun setFloat(offset: Int, value: Float)

    fun resize(size: Int)
}
