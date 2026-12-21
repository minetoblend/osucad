package com.osucad.framework.graphics.webgl

import js.typedarrays.Float32Array
import web.gl.*

class VertexBuffer private constructor(
    private val gl: WebGL2RenderingContext,
    private val buffer: WebGLBuffer
) {
    fun upload(vertices: Float32Array<*>, usage: GLenum = STATIC_DRAW) {
        gl.bindBuffer(ARRAY_BUFFER, buffer)
        gl.bufferData(ARRAY_BUFFER, vertices, usage)
    }

    fun upload(vertices: FloatArray, usage: GLenum = STATIC_DRAW) = upload(float32ArrayOf(*vertices), usage)

    fun bind() {
        gl.bindBuffer(ARRAY_BUFFER, buffer)
    }

    companion object {
        operator fun invoke(gl: WebGL2RenderingContext): VertexBuffer = VertexBuffer(gl, gl.createBuffer())
    }
}