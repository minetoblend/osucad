package com.osucad.framework.graphics.webgl

import com.osucad.framework.utils.Disposable
import js.numbers.plus
import web.gl.COLOR_BUFFER_BIT
import web.gl.DEPTH_BUFFER_BIT
import web.gl.WebGL2RenderingContext

class GlRenderer(
    private val gl: WebGL2RenderingContext
) : Disposable {
    val buffers = GlBufferSystem(gl)
    val geometry = GlGeometrySystem(gl, buffers)
    val textures = GlTextureSystem(gl)
    val shaders = GlShaderSystem(gl, buffers, textures)

    fun beginFrame(width: Int, height: Int) {
        gl.viewport(0, 0, width, height)
        gl.clearColor(0f, 0f, 0f, 1f)
        gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)
    }

    fun endFrame() {
        // webgpu is gonna need this one to build & queue render passes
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
}