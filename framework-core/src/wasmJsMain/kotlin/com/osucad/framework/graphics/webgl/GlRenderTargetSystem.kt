// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope
import com.osucad.framework.utils.throwIfDisposed
import web.gl.*

/** Owns the framebuffers that are needed to draw into textures. */
class GlRenderTargetSystem(
    private val gl: WebGL2RenderingContext,
    private val textures: GlTextureSystem,
) : DisposableScope by disposableScope() {
    private val entries = HashMap<TextureSource.RenderTarget, WebGLFramebuffer>()

    fun bind(renderTarget: RenderTarget?) {
        throwIfDisposed()

        val fbo = when (renderTarget) {
            null -> null
            else -> {
                // forces texture recreation on resize
                textures.getGlTexture(renderTarget.source)

                getFrameBuffer(renderTarget.source)
            }
        }
        gl.bindFramebuffer(FRAMEBUFFER, fbo)
    }

    fun blitToCanvas(renderTarget: RenderTarget, width: Int, height: Int) {
        val fbo = getFrameBuffer(renderTarget.source)
        gl.bindFramebuffer(READ_FRAMEBUFFER, fbo)
        gl.bindFramebuffer(DRAW_FRAMEBUFFER, null)
        gl.blitFramebuffer(
            srcX0 = 0,
            srcY0 = 0,
            srcX1 = width,
            srcY1 = height,
            dstX0 = 0,
            dstY0 = height,
            dstX1 = width,
            dstY1 = 0,
            mask = COLOR_BUFFER_BIT,
            filter = NEAREST,
        )
    }

    private fun getFrameBuffer(source: TextureSource.RenderTarget): WebGLFramebuffer {
        return entries.getOrPut(source) {
            val fbo = gl.createFramebuffer()

            val texture = textures.getGlTexture(source)

            gl.bindFramebuffer(FRAMEBUFFER, fbo)
            gl.framebufferTexture2D(FRAMEBUFFER, COLOR_ATTACHMENT0, TEXTURE_2D, texture, 0)

            if (gl.checkFramebufferStatus(FRAMEBUFFER) != FRAMEBUFFER_COMPLETE)
                error("Framebuffer incomplete")

            source.onDispose += ::onSourceDisposed

            fbo
        }
    }

    private fun onSourceDisposed(source: TextureSource) {
        entries.remove(source)?.let { fbo ->
            gl.deleteFramebuffer(fbo)
        }
    }

    init {
        onDispose += {
            for ([source, fbo] in entries) {
                source.onDispose -= ::onSourceDisposed
                gl.deleteFramebuffer(fbo)
            }
            entries.clear()
        }
    }
}
