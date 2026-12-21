@file:OptIn(ExperimentalUnsignedTypes::class)

package com.osucad.framework.graphics.webgl

import js.typedarrays.Uint16Array
import web.gl.*

class IndexBuffer private constructor(
    private val gl: WebGL2RenderingContext,
    private val buffer: WebGLBuffer
) {
    fun upload(indices: Uint16Array<*>, usage: GLenum = STATIC_DRAW) {
        gl.bindVertexArray(null)
        gl.bindBuffer(ELEMENT_ARRAY_BUFFER, buffer)
        gl.bufferData(ELEMENT_ARRAY_BUFFER, indices, usage)
    }

    fun upload(indices: UShortArray, usage: GLenum = STATIC_DRAW) = upload(uint16ArrayOf(*indices), usage)

    fun bind() {
        gl.bindBuffer(ELEMENT_ARRAY_BUFFER, buffer)
    }

    companion object {
        operator fun invoke(gl: WebGL2RenderingContext): IndexBuffer = IndexBuffer(gl, gl.createBuffer())
    }
}