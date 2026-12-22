// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.batching.Batcher
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.math.Matrix
import com.osucad.framework.platform.CanvasSurface
import com.osucad.framework.utils.Disposable
import js.numbers.plus
import web.gl.BLEND
import web.gl.COLOR_BUFFER_BIT
import web.gl.DEPTH_BUFFER_BIT
import web.gl.ID
import web.gl.ONE
import web.gl.ONE_MINUS_SRC_ALPHA
import web.gl.TRIANGLES
import web.gl.UNSIGNED_INT
import web.gl.UNSIGNED_SHORT
import web.gl.WebGL2RenderingContext

class GlRenderer(
    private val surface: CanvasSurface,
) : Renderer, Disposable {
    private val gl = surface.canvas.getContext(WebGL2RenderingContext.ID)
        ?: error("WebGL2 is not supported")

    val buffers = GlBufferSystem(gl)
    val geometry = GlGeometrySystem(gl, buffers)
    val textures = GlTextureSystem(gl)
    val shaders = GlShaderSystem(gl, buffers, textures)

    override val uniforms = GlobalUniforms()

    val batcher = Batcher(this, numTextures = 16, globalUniforms = uniforms, maxQuads = 1024)

    fun beginFrame() {
        uniforms.projection = Matrix.Identity
            .scale(2f / surface.size.x, -2f / surface.size.y)
            .translate(-1f, 1f)

        gl.viewport(0, 0, surface.size.x, surface.size.y)
        gl.clearColor(0f, 0f, 0f, 1f)
        gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)
        batcher.begin()

        gl.enable(BLEND)
        gl.blendFunc(ONE, ONE_MINUS_SRC_ALPHA)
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
        surface.dispose()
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