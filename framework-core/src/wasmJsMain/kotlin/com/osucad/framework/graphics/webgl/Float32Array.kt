package com.osucad.framework.graphics.webgl

import js.buffer.ArrayBuffer
import js.numbers.JsNumbers.toJsFloat
import js.typedarrays.Float32Array

fun float32ArrayOf(vararg values: Float): Float32Array<ArrayBuffer> {
    val array = Float32Array<ArrayBuffer>(values.size)
    for (i in values.indices) array[i] = values[i].toJsFloat()
    return array
}