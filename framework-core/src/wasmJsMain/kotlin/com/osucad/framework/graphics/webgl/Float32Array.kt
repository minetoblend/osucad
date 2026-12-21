package com.osucad.framework.graphics.webgl

import com.osucad.framework.math.Matrix
import js.buffer.ArrayBuffer
import js.numbers.JsNumbers.toJsFloat
import js.typedarrays.Float32Array

fun float32ArrayOf(vararg values: Float): Float32Array<ArrayBuffer> {
    val array = Float32Array<ArrayBuffer>(values.size)
    for (i in values.indices) array[i] = values[i].toJsFloat()
    return array
}

fun Matrix.toFloat32Array(): Float32Array<ArrayBuffer> {
    return float32ArrayOf(
        a, b, 0f,
        c, d, 0f,
        tx, ty, 1f,
    )
}