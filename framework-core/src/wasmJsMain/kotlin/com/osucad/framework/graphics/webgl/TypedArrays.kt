// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

@file:OptIn(ExperimentalUnsignedTypes::class)

package com.osucad.framework.graphics.webgl

import com.osucad.framework.math.Matrix
import js.buffer.ArrayBuffer
import js.numbers.JsNumbers.toJsFloat
import js.numbers.JsNumbers.toJsInt
import js.typedarrays.Float32Array
import js.typedarrays.Uint16Array

fun float32ArrayOf(vararg values: Float): Float32Array<ArrayBuffer> {
    val array = Float32Array<ArrayBuffer>(values.size)
    for (i in values.indices) array[i] = values[i].toJsFloat()
    return array
}

fun uint16ArrayOf(vararg values: UShort): Uint16Array<ArrayBuffer> {
    val array = Uint16Array<ArrayBuffer>(values.size)
    for (i in values.indices) array[i] = values[i].toInt().toJsInt()
    return array
}

fun Matrix.toFloat32Array(): Float32Array<ArrayBuffer> {
    return float32ArrayOf(
        a, b, 0f,
        c, d, 0f,
        tx, ty, 1f,
    )
}
