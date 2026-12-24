// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.BatchableSprite

class SpritePipe(
    private val renderer: Renderer
) : DrawablePipe<Sprite> {
    companion object : RenderPipeKey<SpritePipe>(::SpritePipe)

    override fun draw(drawable: Sprite, instructionSet: InstructionSet) {
        val texture = drawable.texture ?: return

        val batchableSprite = BatchableSprite(
            quad = drawable.screenSpaceDrawQuad,
            texture = texture,
            color = drawable.color,
        )

        renderer.pipes[BatchPipe].addToBatch(batchableSprite, instructionSet)
    }
}