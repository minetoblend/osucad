// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.*
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope

class Batcher(
    private val renderer: Renderer,
    private val numTextures: Int,
    globalUniforms: GlobalUniforms,
    private var maxQuads: Int
) : DisposableScope by disposableScope() {
    init {
        require(maxQuads > 0) { "maxQuads must be > 0" }
        require(maxQuads <= 16384) { "maxQuads must be <= 16384" }
    }

    private val maskTable = MaskTable()

    private val shader = BatchShader(globalUniforms, maskTable.uniforms, numTextures)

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
        isStatic = true,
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
                ],
            ),
        ],
        indexBuffer = IndexBufferLayout(
            buffer = indexBuffer,
            format = Uint16,
        ),
    )

    fun begin() {
        quads.clear()
        quadCursor = 0
        maskTable.reset()
        maskingStack.clear()
    }

    private val quads = mutableListOf<BatchableSprite>()
    private var dirty = false
    private var quadCursor = 0


    fun add(batchable: BatchableSprite) {
        while (quadCursor >= maxQuads) {
            vertexBuffer.resize(vertexBuffer.byteSize * 2)
            indexBuffer.resize(indexBuffer.byteSize * 2)
            indexBuffer.data.apply {
                for (i in maxQuads until maxQuads * 2) {
                    val offset = i * 12
                    val quadStart = (i * 4).toUShort()

                    setUShort(offset + 0, (quadStart + 0u).toUShort())
                    setUShort(offset + 2, (quadStart + 1u).toUShort())
                    setUShort(offset + 4, (quadStart + 2u).toUShort())
                    setUShort(offset + 6, (quadStart + 1u).toUShort())
                    setUShort(offset + 8, (quadStart + 3u).toUShort())
                    setUShort(offset + 10, (quadStart + 2u).toUShort())
                }
            }

            maxQuads *= 2
            check(maxQuads <= 16384)
        }

        batchable.maskIndex = currentMaskIndex
        batchable.offset = quadCursor++
        quads += batchable
    }

    fun updateElement(batchable: BatchableSprite) {
        dirty = true
        batchable.textureId = batchable.batch.textures.indexOf(batchable.texture.source).toUInt()
        check(batchable.textureId < numTextures.toUInt())

        var textureId = when {
            batchable.isSdf -> batchable.textureId or (1u shl 8)
            else -> batchable.textureId
        }

        if (batchable.isBorder)
            textureId = textureId or (1u shl 9)

        textureId = textureId or (batchable.maskIndex shl 10)

        packQuadAttributes(vertexBuffer.data, batchable.offset * 96, batchable, textureId)
    }

    fun breakBatch(instructionSet: InstructionSet) {
        if (quads.isEmpty())
            return

        dirty = true
        val textureSlots = LinkedHashMap<TextureSource, UInt>()

        var batch = Batch(this)
        batch.start = quads.first().offset

        fun finishBatch() {
            if (batch.objects.isEmpty())
                return

            val end = batch.objects.last().offset

            instructionSet += batch
            batch = Batch(this)
            batch.start = end + 1
            textureSlots.clear()
        }

        for (i in quads.indices) {
            val batchable = quads[i]

            val texture = batchable.texture
            val source = texture.source

            var textureId = when {
                source in textureSlots -> textureSlots[source]!!
                else -> {
                    if (textureSlots.size >= numTextures)
                        finishBatch()

                    val textureId = batch.textures.size.toUInt()
                    batch.textures += source
                    textureSlots[source] = textureId
                    textureId
                }
            }

            if (batchable.isSdf)
                textureId = textureId or (1u shl 8)

            if (batchable.isBorder)
                textureId = textureId or (1u shl 9)

            textureId = textureId or (batchable.maskIndex shl 10)

            batchable.batcher = this
            batchable.batch = batch
            batchable.textureId = textureId
            batch.objects += batchable
            packQuadAttributes(vertexBuffer.data, batchable.offset * 96, batchable, textureId)
        }

        quads.clear()
        finishBatch()
    }

    private fun packQuadAttributes(
        buffer: NativeBuffer,
        offset: Int,
        batchable: BatchableSprite,
        textureId: UInt,
    ) {
        (val texture, val quad, val color, val blendMode) = batchable

        (val topLeft, val topRight, val bottomLeft, val bottomRight) = quad

        val premultiplied = when (blendMode) {
            Add -> Color4(
                r = color.r * color.a,
                g = color.g * color.a,
                b = color.b * color.a,
                a = 0f,
            )

            else -> color.premultiplied()
        }

        buffer.writeVertex(
            offset,
            topLeft.x,
            topLeft.y,
            texture.uvRect.left,
            texture.uvRect.top,
            premultiplied,
            textureId,
        )

        buffer.writeVertex(
            offset + 24,
            topRight.x,
            topRight.y,
            texture.uvRect.right,
            texture.uvRect.top,
            premultiplied,
            textureId,
        )

        buffer.writeVertex(
            offset + 48,
            bottomLeft.x,
            bottomLeft.y,
            texture.uvRect.left,
            texture.uvRect.bottom,
            premultiplied,
            textureId,
        )

        buffer.writeVertex(
            offset + 72,
            bottomRight.x,
            bottomRight.y,
            texture.uvRect.right,
            texture.uvRect.bottom,
            premultiplied,
            textureId,
        )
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

    private val maskingStack = mutableListOf<UInt>()
    private val currentMaskIndex: UInt get() = if (maskingStack.isEmpty()) 0u else maskingStack.last()

    fun pushMask(maskingInfo: MaskingInfo): UInt {
        val index = maskTable.write(maskingInfo)
        maskingStack += index
        return index
    }

    fun updateMask(maskIndex: UInt, maskingInfo: MaskingInfo) {
        maskTable.update(maskIndex, maskingInfo)
    }

    fun popMask() {
        maskingStack.removeLast()
    }

    fun executeBatch(batch: Batch) {
        if (dirty) {
            vertexBuffer.invalidate()
            dirty = false
        }

        for (i in shader.textures.indices)
            shader.textures[i].value = batch.textures.getOrNull(i)

        renderer.draw(geometry, shader, TriangleList, batch.start * 6, batch.size * 6)
    }

    fun setLocalUniforms(transform: Matrix, color: Color4) {
        shader.locals.transform = transform
        shader.locals.color = color
    }

    init {
        onDispose += {
            geometry.dispose()
            shader.locals.dispose()
            maskTable.uniforms.dispose()
        }
    }
}
