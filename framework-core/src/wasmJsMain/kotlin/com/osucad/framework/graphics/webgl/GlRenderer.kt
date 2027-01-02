// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.platform.CanvasSurface
import com.osucad.framework.utils.Disposable
import js.numbers.plus
import js.objects.unsafeJso
import web.gl.*

class GlRenderer(
    private val surface: CanvasSurface,
) : Renderer(), Disposable {
    private val gl = surface.canvas.getContext(
        WebGL2RenderingContext.ID,
        unsafeJso {
            antialias = false
            desynchronized = true
            alpha = false
        },
    ) ?: error("WebGL2 is not supported")

    val buffers = GlBufferSystem(gl)
    val geometry = GlGeometrySystem(gl, buffers)
    val textures = GlTextureSystem(gl)
    val shaders = GlShaderSystem(gl, buffers, textures)
    val renderTargets = GlRenderTargetSystem(gl, textures)

    private val rootRenderTarget = RenderTarget(1, 1)

    override fun beginFrameImplementation() {
        rootRenderTarget.resize(
            width = surface.width.coerceAtLeast(1),
            height = surface.height.coerceAtLeast(1),
        )

        bindRenderTarget(rootRenderTarget)

        clear(Black)

        gl.enable(BLEND)
        gl.blendFunc(ONE, ONE_MINUS_SRC_ALPHA)
    }

    override fun clear(color: Color4) {
        val [r, g, b, a] = color.premultiplied()
        gl.clearColor(r, g, b, a)
        gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)
    }

    override fun endFrameImplementation() {
        renderTargets.blitToCanvas(rootRenderTarget, surface.size.x, surface.size.y)
    }

    override fun bindRenderTarget(target: RenderTarget?) {
        renderTargets.bind(target)

        val size = target?.size ?: surface.size
        gl.viewport(0, 0, size.x, size.y)

        uniforms.projection = if (target == null)
            Matrix.Identity.scale(2f / size.x, -2f / size.y).translate(-1f, 1f)
        else
            Matrix.Identity.scale(2f / size.x, 2f / size.y).translate(-1f, -1f)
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
        uniforms.dispose()
        pipes.dispose()
        renderTargets.dispose()
        rootRenderTarget.dispose()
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
                count = count,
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
                },
            )
        }
    }
}
