// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchableSprite
import com.osucad.framework.math.Matrix

class SpritePipe(
    private val renderer: Renderer
) : RenderPipe<Sprite> {
    companion object : RenderPipeKey<SpritePipe>(::SpritePipe)

    override fun draw(drawable: Sprite) {
        val texture = drawable.texture ?: return

        val batchableSprite = BatchableSprite(
            quad = drawable.screenSpaceDrawQuad,
            texture = texture,
            transform = Matrix.Identity,
            color = drawable.color,
        )

        renderer.batcher.drawQuad(
            texture = batchableSprite.texture,
            matrix = batchableSprite.transform,
            quad = batchableSprite.quad,
            color = batchableSprite.color,
        )
    }
}