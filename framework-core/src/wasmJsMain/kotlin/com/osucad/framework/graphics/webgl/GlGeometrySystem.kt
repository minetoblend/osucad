package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.VertexFormat
import com.osucad.framework.utils.throwIfDisposed
import web.gl.*

class GlGeometrySystem(
    private val gl: WebGL2RenderingContext,
    private val bufferSystem: GlBufferSystem,
) {
    private val glGeometries = HashMap<Geometry, WebGLVertexArrayObject>()

    fun bind(geometry: Geometry) {
        geometry.throwIfDisposed()

        val vao = glGeometries.getOrPut(geometry) {
            val vao = gl.createVertexArray()

            gl.bindVertexArray(vao)
            geometry.indexBuffer?.let { bufferSystem.bind(it.buffer) }
            for (layout in geometry.layouts) {
                bufferSystem.bind(layout.buffer)

                for (i in layout.attributes.indices) {
                    val attribute = layout.attributes[i]

                    gl.enableVertexAttribArray(attribute.location.toJsNumber())

                    if (attribute.format.isInteger) {
                        gl.vertexAttribIPointer(
                            index = attribute.location.toJsNumber(),
                            size = attribute.format.componentCount,
                            type = attribute.format.glType,
                            stride = layout.stride,
                            offset = layout.offsets[i],
                        )
                    } else {
                        gl.vertexAttribPointer(
                            index = attribute.location.toJsNumber(),
                            size = attribute.format.componentCount,
                            type = attribute.format.glType,
                            normalized = attribute.format.normalized,
                            stride = layout.stride,
                            offset = layout.offsets[i],
                        )
                    }
                }
            }

            geometry.onDispose += ::onGeometryDispose

            vao
        }

        gl.bindVertexArray(vao)

        for (layout in geometry.layouts)
            bufferSystem.bind(layout.buffer)

        geometry.indexBuffer?.let { bufferSystem.bind(it.buffer) }
    }

    private fun onGeometryDispose(geometry: Geometry) {
        glGeometries.remove(geometry)?.let {
            gl.deleteVertexArray(it)
        }
    }

    private val VertexFormat.glType
        get() = when (this) {
            Float32 -> FLOAT
            Float32x2 -> FLOAT
            Float32x3 -> FLOAT
            Float32x4 -> FLOAT
            Unorm8x2 -> UNSIGNED_BYTE
            Unorm8x4 -> UNSIGNED_BYTE
            Uint32 -> UNSIGNED_INT
        }
}