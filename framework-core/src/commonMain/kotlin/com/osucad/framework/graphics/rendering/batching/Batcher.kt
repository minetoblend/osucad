// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.*
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Quad
import com.osucad.framework.math.Quad.Companion.transformQuad

class Batcher(
    private val renderer: Renderer,
    private val numTextures: Int,
    globalUniforms: GlobalUniforms,
    private val maxQuads: Int
) {
    init {
        require(maxQuads > 0) { "maxQuads must be > 0" }
        require(maxQuads <= 16384) { "maxQuads must be <= 16384" }
    }

    private val shader = BatchShader(globalUniforms, numTextures)

    private val vertexBuffer = Buffer(
        data = NativeBuffer(maxQuads * 24 * 4),
        usage = Vertex,
    )
    private val indexBuffer = Buffer(
        data = NativeBuffer(maxQuads * UShort.SIZE_BYTES * 6).apply {
            for (i in 0 until maxQuads) {
                val offset = i * 12
                val quadStart = (i * 4).toUShort()

                setUShort(offset + 0, (quadStart + 0u).toUShort())
                setUShort(offset + 2, (quadStart + 1u).toUShort())
                setUShort(offset + 4, (quadStart + 2u).toUShort())
                setUShort(offset + 6, (quadStart + 1u).toUShort())
                setUShort(offset + 8, (quadStart + 3u).toUShort())
                setUShort(offset + 10, (quadStart + 2u).toUShort())
            }
        },
        usage = Index,
        isStatic = true
    )

    private val geometry = Geometry(
        layouts = [
            VertexBufferLayout(
                buffer = vertexBuffer,
                attributes = [
                    // aPos
                    Attribute(
                        location = 0,
                        format = Float32x2,
                    ),
                    // aUV
                    Attribute(
                        location = 1,
                        format = Float32x2,
                    ),
                    // aColor
                    Attribute(
                        location = 2,
                        format = Unorm8x4,
                    ),
                    // aTextureIndex
                    Attribute(
                        location = 3,
                        format = Uint32,
                    ),
                ]
            )
        ],
        indexBuffer = IndexBufferLayout(
            buffer = indexBuffer,
            format = Uint16,
        ),
    )
    private var quadCount = 0
    private val textureSlots = LinkedHashMap<TextureSource, UInt>()

    fun begin() {
        quadCount = 0
        textureSlots.clear()
    }

    fun drawQuad(
        texture: Texture,
        matrix: Matrix,
        quad: Quad,
        color: Color4,
    ) {
        if (quadCount >= maxQuads)
            flush()

        val textureIndex = when {
            texture.source in textureSlots -> textureSlots[texture.source]!!
            else -> {
                if (textureSlots.size >= numTextures)
                    flush()

                textureSlots.size.toUInt().also { textureSlots[texture.source] = it }
            }
        }

        (
            val topLeft,
            val topRight,
            val bottomLeft,
            val bottomRight,
        ) = matrix.transformQuad(quad)

        val premultiplied = color.premultiplied()

        val offset = quadCount * 24 * 4

        val vertices = vertexBuffer.data

        vertices.writeVertex(
            offset,
            topLeft.x,
            topLeft.y,
            texture.uvRect.left,
            texture.uvRect.top,
            premultiplied,
            textureIndex,
        )

        vertices.writeVertex(
            offset + 24,
            topRight.x,
            topRight.y,
            texture.uvRect.right,
            texture.uvRect.top,
            premultiplied,
            textureIndex,
        )

        vertices.writeVertex(
            offset + 48,
            bottomLeft.x,
            bottomLeft.y,
            texture.uvRect.left,
            texture.uvRect.bottom,
            premultiplied,
            textureIndex,
        )

        vertices.writeVertex(
            offset + 72,
            bottomRight.x,
            bottomRight.y,
            texture.uvRect.right,
            texture.uvRect.bottom,
            premultiplied,
            textureIndex,
        )

        quadCount++
    }

    private fun NativeBuffer.writeVertex(
        offset: Int,
        x: Float,
        y: Float,
        u: Float,
        v: Float,
        color: Color4,
        textureIndex: UInt,
    ) {
        setFloat(offset, x)
        setFloat(offset + 4, y)
        setFloat(offset + 8, u)
        setFloat(offset + 12, v)
        setUInt(offset + 16, color.toAbgr())
        setUInt(offset + 20, textureIndex)
    }


    fun end() {
        flush()
    }

    private fun flush() {
        if (quadCount == 0)
            return

        for ([source, index] in textureSlots)
            shader.textures[index.toInt()].value = source

        vertexBuffer.invalidate()
        renderer.draw(geometry, shader, TriangleList, 0, quadCount * 6)

        textureSlots.clear()
        quadCount = 0
    }
}
