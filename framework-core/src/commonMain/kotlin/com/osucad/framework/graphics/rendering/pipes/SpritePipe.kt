// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.BatchableSprite

class SpritePipe(
    private val renderer: Renderer
) : DrawablePipe<Sprite> {
    companion object : RenderPipeKey<SpritePipe>(::SpritePipe)

    private val batchableSprites = HashMap<Sprite, BatchableSprite>()

    override fun addRenderable(drawable: Sprite, instructionSet: InstructionSet) {
        val batchableSprite = getBatchableSprite(drawable)
        batchableSprite.sync(drawable)

        renderer.pipes[BatchPipe].addToBatch(batchableSprite, instructionSet)
    }

    override fun updateRenderable(drawable: Sprite) {
        val batchable = batchableSprites[drawable] ?: return
        batchable.sync(drawable)
        batchable.batcher.updateElement(batchable)
    }

    override fun validateRenderable(drawable: Sprite): Boolean {
        val batchable = batchableSprites[drawable] ?: return false

        val textureId = batchable.batch.textures.indexOf(drawable.texture.source)

        return textureId < 0
    }

    private fun getBatchableSprite(drawable: Sprite): BatchableSprite {
        return batchableSprites.getOrPut(drawable) {
            drawable.onDispose += ::destroyRenderable

            BatchableSprite(
                quad = drawable.groupSpaceDrawQuad,
                texture = drawable.texture,
                color = drawable.groupColorAlpha,
                blendMode = drawable.globalBlendMode,
            )
        }
    }

    private fun destroyRenderable(drawable: Drawable) {
        batchableSprites.remove(drawable)
    }
}
