// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.shaders.UniformGroup
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Vector4

class MaskingUniforms : UniformGroup("MaskingUniforms") {
    val masks = vec4Array("uMasks", 1024)
}

class MaskTable(
    val uniforms: MaskingUniforms = MaskingUniforms(),
) {
    private var lastIndex = 0u

    fun write(maskingInfo: MaskingInfo): UInt {
        val index = ++lastIndex
        check(index < 256u) { "Too many masks in one render group" }

        writeMaskingUniformsAt(offset = index.toInt() * 4, maskingInfo)

        return index
    }

    fun update(index: UInt, maskingInfo: MaskingInfo) {
        writeMaskingUniformsAt(index.toInt() * 4, maskingInfo)
    }

    private fun writeMaskingUniformsAt(
        offset: Int,
        maskingInfo: MaskingInfo
    ) {
        val (matrix, width, height, radius, borderWidth) = maskingInfo

        val masks = uniforms.masks

        val inverse = tmpMatrix.copyFrom(matrix).invert()

        masks[offset] = Vector4(inverse.a, inverse.b, inverse.c, inverse.d)
        masks[offset + 1] = Vector4(inverse.tx, inverse.ty, width / 2, height / 2)
        masks[offset + 2] = Vector4(radius, borderWidth, 0f, 0f)
    }

    fun reset() {
        lastIndex = 0u
    }

    private val tmpMatrix = Matrix()
}
