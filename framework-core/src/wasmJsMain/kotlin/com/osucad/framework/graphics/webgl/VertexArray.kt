package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Buffer
import web.gl.BYTE
import web.gl.FLOAT
import web.gl.GLenum
import web.gl.INT
import web.gl.SHORT
import web.gl.UNSIGNED_BYTE
import web.gl.UNSIGNED_INT
import web.gl.UNSIGNED_SHORT
import web.gl.WebGL2RenderingContext
import web.gl.WebGLVertexArrayObject

class VertexAttribute(val location: Int, val size: Int, val type: GLenum, val normalized: Boolean = false) {
    val byteSize
        get() = size * when (type) {
            BYTE, UNSIGNED_BYTE -> 1
            SHORT, UNSIGNED_SHORT -> 2
            INT, UNSIGNED_INT, FLOAT -> 4
        }
}

class VertexLayout(vararg val attributes: VertexAttribute) {
    val stride: Int
        get() {
            var stride = 0

            for (attribute in attributes)
                stride += attribute.byteSize

            return stride
        }
}

class VertexArray private constructor(
    private val gl: WebGL2RenderingContext,
    private val vao: WebGLVertexArrayObject,
    val layout: VertexLayout,
) {
    companion object {
        operator fun invoke(
            gl: WebGL2RenderingContext,
            bufferSystem: GlBufferSystem,
            vertices: Buffer,
            layout: VertexLayout,
            indices: Buffer? = null,
        ): VertexArray {
            val vao = gl.createVertexArray()
            gl.bindVertexArray(vao)
            indices?.let {
                check(it.usage == Index)
                bufferSystem.bind(it)
            }

            check(vertices.usage == Vertex)
            bufferSystem.bind(vertices)

            val stride = layout.stride
            var offset = 0

            for (attribute in layout.attributes) {
                gl.enableVertexAttribArray(attribute.location.toJsNumber())
                gl.vertexAttribPointer(
                    index = attribute.location.toJsNumber(),
                    size = attribute.size,
                    type = attribute.type,
                    normalized = attribute.normalized,
                    stride = stride,
                    offset = offset,
                )

                offset += attribute.byteSize
            }

            gl.bindVertexArray(null)

            return VertexArray(gl, vao, layout)
        }
    }

    fun bind() {
        gl.bindVertexArray(vao)
    }
}