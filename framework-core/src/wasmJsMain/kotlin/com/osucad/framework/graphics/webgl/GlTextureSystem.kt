// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.textures.AddressMode
import com.osucad.framework.graphics.rendering.textures.TextureFilter
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.graphics.rendering.textures.TextureStyle
import com.osucad.framework.math.RectangleI
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import js.typedarrays.Uint8Array
import web.gl.*
import kotlin.contracts.contract


class GlTextureSystem(
    private val gl: WebGL2RenderingContext
) : Disposable {
    private class TextureEntry(
        val glTexture: WebGLTexture,
        var version: Int,
    )

    private val entries = HashMap<TextureSource, TextureEntry>()
    private val samplers = HashMap<TextureStyle, WebGLSampler>()

    fun bind(source: TextureSource?, unit: Int = 0) {
        throwIfDisposed()
        source?.throwIfDisposed()
        gl.activeTexture(textureUnit(unit))
        if (source == null) {
            gl.bindTexture(TEXTURE_2D, null)
            return
        }


        val entry = getEntry(source)
        val sampler = getSampler(source.style)

        gl.bindTexture(TEXTURE_2D, entry.glTexture)
        gl.bindSampler(unit.toJsNumber(), sampler)
    }

    internal fun getGlTexture(source: TextureSource): WebGLTexture {
        return getEntry(source).glTexture
    }

    private fun getEntry(source: TextureSource): TextureEntry {
        return entries.getOrPut(source) {
            TextureEntry(
                glTexture = gl.createTexture(),
                version = -1,
            ).also {
                source.onDispose += ::onSourceDisposed
            }
        }.also {
            if (it.version != source.version)
                uploadTexture(it, source)
        }
    }

    private fun uploadTexture(entry: TextureEntry, source: TextureSource) {
        gl.bindTexture(TEXTURE_2D, entry.glTexture)
        when (source) {
            is TextureSource.Bitmap -> {
                gl.texImage2D(TEXTURE_2D, 0, RGBA8, RGBA, UNSIGNED_BYTE, source.bitmap.image)
            }

            is TextureSource.Buffer -> {
                val rect = source.invalidatedRect
                if (rect == null || entry.version < source.invalidatedSince) {
                    gl.texImage2D(
                        target = TEXTURE_2D,
                        level = 0,
                        internalformat = RGBA8,
                        width = source.width,
                        height = source.height,
                        border = 0,
                        format = RGBA,
                        type = UNSIGNED_BYTE,
                        pixels = Uint8Array(source.data.arrayBuffer),
                    )
                } else {
                    gl.pixelStorei(UNPACK_ROW_LENGTH, source.width)
                    gl.pixelStorei(UNPACK_SKIP_PIXELS, rect.x)
                    gl.pixelStorei(UNPACK_SKIP_ROWS, rect.y)
                    gl.texSubImage2D(
                        target = TEXTURE_2D,
                        level = 0,
                        xoffset = rect.x,
                        yoffset = rect.y,
                        width = rect.width,
                        height = rect.height,
                        format = RGBA,
                        type = UNSIGNED_BYTE,
                        pixels = Uint8Array(source.data.arrayBuffer),
                    )
                    gl.pixelStorei(UNPACK_ROW_LENGTH, 0)
                    gl.pixelStorei(UNPACK_SKIP_PIXELS, 0)
                    gl.pixelStorei(UNPACK_SKIP_ROWS, 0)
                }

                source.invalidatedRect = null
            }

            is TextureSource.RenderTarget -> {
                gl.texImage2D(
                    target = TEXTURE_2D,
                    level = 0,
                    internalformat = RGBA8,
                    width = source.width,
                    height = source.height,
                    border = 0,
                    format = RGBA,
                    type = UNSIGNED_BYTE,
                    pixels = null,
                )
            }
        }
        entry.version = source.version
    }

    private fun onSourceDisposed(source: TextureSource) {
        entries.remove(source)?.let {
            gl.deleteTexture(it.glTexture)
        }
    }

    private fun getSampler(style: TextureStyle): WebGLSampler {
        return samplers.getOrPut(style) {
            val sampler = gl.createSampler()

            gl.samplerParameteri(sampler, TEXTURE_MAG_FILTER, style.magFilter.glEnum.toInt())
            gl.samplerParameteri(sampler, TEXTURE_MIN_FILTER, style.minFilter.glEnum.toInt())
            gl.samplerParameteri(sampler, TEXTURE_WRAP_S, style.addressModeU.glEnum.toInt())
            gl.samplerParameteri(sampler, TEXTURE_WRAP_T, style.addressModeV.glEnum.toInt())

            sampler
        }
    }

    private val TextureFilter.glEnum
        get() = when (this) {
            Linear -> LINEAR
            Nearest -> NEAREST
        }

    private val AddressMode.glEnum
        get() = when (this) {
            ClampToEdge -> CLAMP_TO_EDGE
            Repeat -> REPEAT
            MirrorRepeat -> MIRRORED_REPEAT
        }

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true

        for ([source, entry] in entries) {
            source.onDispose -= ::onSourceDisposed
            gl.deleteTexture(entry.glTexture)
        }
        entries.clear()

        for ([_, sampler] in samplers)
            gl.deleteSampler(sampler)
        samplers.clear()
    }
}
