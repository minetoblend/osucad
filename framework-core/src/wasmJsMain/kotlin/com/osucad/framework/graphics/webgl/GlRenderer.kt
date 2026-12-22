package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.batching.Batcher
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.utils.Disposable
import js.numbers.plus
import web.gl.COLOR_BUFFER_BIT
import web.gl.DEPTH_BUFFER_BIT
import web.gl.TRIANGLES
import web.gl.UNSIGNED_INT
import web.gl.UNSIGNED_SHORT
import web.gl.WebGL2RenderingContext

class GlRenderer(
    private val gl: WebGL2RenderingContext
) : Renderer, Disposable {
    val buffers = GlBufferSystem(gl)
    val geometry = GlGeometrySystem(gl, buffers)
    val textures = GlTextureSystem(gl)
    val shaders = GlShaderSystem(gl, buffers, textures)

    override val uniforms = GlobalUniforms()

    val batcher = Batcher(this, numTextures = 16, globalUniforms = uniforms, maxQuads = 1024)

    fun beginFrame(width: Int, height: Int) {
        gl.viewport(0, 0, width, height)
        gl.clearColor(0f, 0f, 0f, 1f)
        gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)
        batcher.begin()
    }

    fun endFrame() {
        batcher.end()
    }

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        geometry.dispose()
        buffers.dispose()
        textures.dispose()
        shaders.dispose()
    }

    override fun draw(
        geometry: Geometry,
        shader: Shader,
        topology: Topology,
        start: Int,
        count: Int
    ) {
        this.shaders.bind(shader)
        this.geometry.bind(geometry)

        when (geometry.indexBuffer) {
            null -> gl.drawArrays(
                mode = when (topology) {
                    TriangleList -> TRIANGLES
                },
                first = start,
                count = count
            )

            else -> gl.drawElements(
                mode = when (topology) {
                    TriangleList -> TRIANGLES
                },
                count = count,
                type = when (geometry.indexBuffer.format) {
                    Uint16 -> UNSIGNED_SHORT
                    Uint32 -> UNSIGNED_INT
                },
                offset = when (geometry.indexBuffer.format) {
                    Uint16 -> start * 2
                    Uint32 -> start * 4
                }
            )
        }
    }
}