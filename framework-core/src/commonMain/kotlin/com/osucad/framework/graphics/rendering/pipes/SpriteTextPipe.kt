// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.BatchableSprite
import com.osucad.framework.graphics.text.SpriteText

class SpriteTextPipe(private val renderer: Renderer) : DrawablePipe<SpriteText> {
    companion object Key : RenderPipeKey<SpriteTextPipe>(::SpriteTextPipe)

    private val batchableSprites = HashMap<SpriteText, MutableList<BatchableSprite>>()

    override fun addRenderable(
        drawable: SpriteText,
        instructionSet: InstructionSet
    ) {
        val batchPipe = renderer.pipes[BatchPipe]
        val sprites = getBatchableSprites(drawable)

        sprites.clear()
        sprites += drawable.layout.glyphs.map {
            val drawQuad = drawable.glyphDrawQuad(it)

            BatchableSprite(
                quad = drawQuad,
                texture = it.texture,
                color = drawable.groupColorAlpha * it.color,
                blendMode = drawable.globalBlendMode,
                isSdf = true,
            )
        }

        for (sprite in sprites)
            batchPipe.addToBatch(sprite, instructionSet)
    }

    override fun updateRenderable(drawable: SpriteText) {
        val sprites = getBatchableSprites(drawable)

        val glyphs = drawable.layout.glyphs
        for (i in glyphs.indices) {
            val glyph = glyphs[i]
            val sprite = sprites[i]
            sprite.apply {
                quad = drawable.glyphDrawQuad(glyph)
                texture = glyph.texture
                color = drawable.groupColorAlpha * glyph.color
                blendMode = drawable.globalBlendMode
            }

            sprite.batcher.updateElement(sprite)
        }
    }

    override fun validateRenderable(drawable: SpriteText): Boolean {
        val sprites = getBatchableSprites(drawable)
        val glyphs = drawable.layout.glyphs

        return glyphs.size != sprites.size ||
                glyphs.indices.any { glyphs[it].texture.source !in sprites[it].batch.textures }
    }

    private fun getBatchableSprites(drawable: SpriteText): MutableList<BatchableSprite> {
        return batchableSprites.getOrPut(drawable) {
            drawable.onDispose += ::destroyRenderable
            mutableListOf()
        }
    }

    private fun destroyRenderable(drawable: Drawable) {
        batchableSprites.remove(drawable)
    }
}
