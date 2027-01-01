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
import com.osucad.framework.graphics.shapes.Outline
import com.osucad.framework.graphics.shapes.Shape
import com.osucad.framework.math.Color4

/** Adds a border with a given [Shape] to a drawable. */
class Border(
    val shape: Shape,
    val width: Float,
    val color: Color4 = White,
) : Effect {
    override val pipe get() = BorderPipe
}

class BorderPipe(private val renderer: Renderer) : EffectPipe<Border> {
    companion object Key : RenderPipeKey<BorderPipe>(::BorderPipe)

    private val batchableSprites = HashMap<Drawable, BatchableSprite>()

    override fun push(
        effect: Border,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
    }

    private fun forgetDrawable(drawable: Drawable) {
        batchableSprites.remove(drawable)
    }

    override fun pop(
        effect: Border,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val drawSize = drawable.drawSize
        val outline = effect.shape.createOutline(drawSize)

        if (outline !is Outline.Rounded) error("Only rounded outlines are supported")

        val maskingInfo = MaskingInfo(
            matrix = drawable.groupTransform,
            width = drawSize.x,
            height = drawSize.y,
            radius = outline.radius,
            borderWidth = effect.width,
        )

        val batchable = batchableSprites.getOrPut(drawable) {
            BatchableSprite(
                quad = drawable.groupSpaceDrawQuad,
                texture = Texture.WHITE,
                color = drawable.groupColorAlpha * effect.color,
                blendMode = drawable.globalBlendMode,
                isSdf = false,
                isBorder = true,
            ).also {
                drawable.onDispose += ::forgetDrawable
            }
        }
        batchable.sync(drawable, effect)

        val batchPipe = renderer.pipes[BatchPipe]

        batchPipe.pushMask(maskingInfo, instructionSet)
        batchPipe.addToBatch(batchable, instructionSet)
        batchPipe.popMask(instructionSet)
    }

    override fun update(
        effect: Border,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val batchable = batchableSprites[drawable] ?: return
        batchable.sync(drawable, effect)
        batchable.batcher.updateElement(batchable)

        val index = batchable.maskIndex

        val drawSize = drawable.drawSize
        val outline = effect.shape.createOutline(drawSize)

        if (outline !is Outline.Rounded) error("Only rounded outlines are supported")

        val maskingInfo = MaskingInfo(
            matrix = drawable.groupTransform,
            width = drawSize.x,
            height = drawSize.y,
            radius = outline.radius,
            borderWidth = effect.width,
        )

        renderer.pipes[BatchPipe].updateMask(index, maskingInfo, instructionSet)
    }

    private fun BatchableSprite.sync(drawable: Drawable, effect: Border) {
        quad = drawable.groupSpaceDrawQuad
        texture = Texture.WHITE
        color = drawable.groupColorAlpha * effect.color
        blendMode = drawable.globalBlendMode
    }
}
