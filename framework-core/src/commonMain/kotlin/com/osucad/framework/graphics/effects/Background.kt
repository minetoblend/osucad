// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.BatchableSprite
import com.osucad.framework.graphics.rendering.batching.MaskingInfo
import com.osucad.framework.graphics.rendering.pipes.EffectPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.shapes.Shape
import com.osucad.framework.graphics.shapes.SquareShape
import com.osucad.framework.math.Color4

/** Adds a background with a given [Shape] to a drawable. */
class Background(
    val color: Color4 = White,
    val shape: Shape = SquareShape,
) : Effect {
    override val pipe get() = BackgroundPipe
}

class BackgroundPipe(private val renderer: Renderer) : EffectPipe<Background> {
    companion object Key : RenderPipeKey<BackgroundPipe>(::BackgroundPipe)

    private val batchableSprites = HashMap<Drawable, BatchableSprite>()

    override fun push(
        effect: Background,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val drawSize = drawable.drawSize
        val maskingInfo = when (val outline = effect.shape.createOutline(drawSize)) {
            is Square -> null
            is Rounded -> MaskingInfo(
                matrix = drawable.groupTransform,
                width = drawSize.x,
                height = drawSize.y,
                radius = outline.radius,
                borderWidth = 0f,
            )
        }

        val batchable = batchableSprites.getOrPut(drawable) {
            BatchableSprite(
                quad = drawable.groupSpaceDrawQuad,
                texture = Texture.WHITE,
                color = drawable.groupColorAlpha * effect.color,
                blendMode = drawable.globalBlendMode,
                isSdf = false,
                isBorder = false,
            ).also {
                drawable.onDispose += ::forgetDrawable
            }
        }
        batchable.sync(drawable, effect)

        val batchPipe = renderer.pipes[BatchPipe]

        if (maskingInfo != null) {
            batchPipe.pushMask(maskingInfo, instructionSet)
            batchPipe.addToBatch(batchable, instructionSet)
            batchPipe.popMask(instructionSet)
        } else {
            batchPipe.addToBatch(batchable, instructionSet)
        }
    }

    private fun forgetDrawable(drawable: Drawable) {
        batchableSprites.remove(drawable)
    }

    override fun pop(
        effect: Background,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
    }

    override fun update(
        effect: Background,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val batchable = batchableSprites[drawable] ?: return
        batchable.sync(drawable, effect)
        batchable.batcher.updateElement(batchable)

        val drawSize = drawable.drawSize
        val outline = effect.shape.createOutline(drawSize)

        when (outline) {
            is Square -> return
            is Rounded -> {
                val maskingInfo = MaskingInfo(
                    matrix = drawable.groupTransform,
                    width = drawSize.x,
                    height = drawSize.y,
                    radius = outline.radius,
                    borderWidth = 0f,
                )

                renderer.pipes[BatchPipe].updateMask(batchable.maskIndex, maskingInfo, instructionSet)
            }
        }
    }

    private fun BatchableSprite.sync(drawable: Drawable, effect: Background) {
        quad = drawable.groupSpaceDrawQuad
        texture = Texture.WHITE
        color = drawable.groupColorAlpha * effect.color
        blendMode = drawable.globalBlendMode
    }
}
